package com.gersenx3.glauncher

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gersenx3.glauncher.data.AppEntry
import com.gersenx3.glauncher.data.AppRepository
import com.gersenx3.glauncher.data.Habit
import com.gersenx3.glauncher.data.HabitStore
import com.gersenx3.glauncher.data.Prefs
import com.gersenx3.glauncher.data.Widget
import com.gersenx3.glauncher.ui.Palette
import com.gersenx3.glauncher.ui.paletteById
import com.gersenx3.glauncher.widgets.CalEvent
import com.gersenx3.glauncher.widgets.CalendarEvents
import com.gersenx3.glauncher.widgets.NotificationCounterService
import com.gersenx3.glauncher.widgets.ScreenTime
import com.gersenx3.glauncher.widgets.StepTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Pantallas del launcher. Navegamos cambiando este valor (sin librería de navegación). */
enum class Screen { HOME, APPS, HABITS, SETTINGS }

/** Máximo de apps en el inicio, para que quepan sin hacer scroll. */
const val MAX_FAVORITES = 8

/**
 * Cerebro del launcher: guarda el estado que ven las pantallas y las acciones
 * que lo cambian. Cada `var ... by mutableStateOf` hace que Compose redibuje
 * automáticamente lo que dependa de él.
 */
class LauncherViewModel(app: Application) : AndroidViewModel(app) {

    private val context get() = getApplication<Application>()
    private val prefs = Prefs(app)

    // ---------------- Navegación ----------------

    var screen by mutableStateOf(Screen.HOME)

    fun goHome() {
        screen = Screen.HOME
    }

    /** true mientras el launcher está en pantalla (lo pone MainActivity en onResume/onPause). */
    var isForeground = false

    // ---------------- Apariencia ----------------

    var palette: Palette by mutableStateOf(paletteById(prefs.paletteId))
        private set
    var use24h by mutableStateOf(prefs.use24h)
        private set
    var hideStatusBar by mutableStateOf(prefs.hideStatusBar)
        private set

    // Se llama applyPalette para no chocar con el setter que Kotlin genera para "palette".
    fun applyPalette(p: Palette) { palette = p; prefs.paletteId = p.id }
    fun toggle24h() { use24h = !use24h; prefs.use24h = use24h }
    fun toggleStatusBar() { hideStatusBar = !hideStatusBar; prefs.hideStatusBar = hideStatusBar }

    // ---------------- Apps ----------------

    var apps by mutableStateOf<List<AppEntry>>(emptyList())
        private set
    var favorites by mutableStateOf(prefs.favorites)
        private set
    var hidden by mutableStateOf(prefs.hidden)
        private set

    /** Favoritas ya convertidas a AppEntry (se saltan las que se desinstalaron). */
    val favoriteApps: List<AppEntry>
        get() {
            val byKey = apps.associateBy { it.key }
            return favorites.mapNotNull { byKey[it] }
        }

    /** Recarga la lista de apps instaladas (en segundo plano: puede tardar con muchas apps). */
    fun refreshApps() {
        viewModelScope.launch {
            apps = withContext(Dispatchers.IO) { AppRepository.load(context) }
        }
    }

    fun isFavorite(app: AppEntry) = app.key in favorites

    /** Agrega o quita una app del inicio. Regresa false si ya no hay espacio. */
    fun toggleFavorite(app: AppEntry): Boolean {
        val list = favorites.toMutableList()
        if (app.key in list) list.remove(app.key)
        else if (list.size >= MAX_FAVORITES) return false
        else list.add(app.key)
        favorites = list
        prefs.favorites = list
        return true
    }

    /** Mueve una favorita hacia arriba (-1) o abajo (+1). */
    fun moveFavorite(key: String, delta: Int) {
        val list = favorites.toMutableList()
        val from = list.indexOf(key)
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        favorites = list
        prefs.favorites = list
    }

    fun hideApp(app: AppEntry) {
        hidden = hidden + app.key
        prefs.hidden = hidden
        // Una app oculta no tiene sentido en el inicio
        if (app.key in favorites) toggleFavorite(app)
    }

    fun unhideApp(key: String) {
        hidden = hidden - key
        prefs.hidden = hidden
    }

    // ---------------- Widgets ----------------

    /** Qué widgets están encendidos en el recuadro del inicio. */
    var enabledWidgets by mutableStateOf(Widget.entries.filter { prefs.widgetEnabled(it) }.toSet())
        private set

    fun toggleWidget(w: Widget) {
        val on = w !in enabledWidgets
        enabledWidgets = if (on) enabledWidgets + w else enabledWidgets - w
        prefs.setWidgetEnabled(w, on)
    }

    val steps = StepTracker(app, prefs)
    val notificationCount = NotificationCounterService.count

    // Estado de permisos (se revisa en cada refresh porque el usuario puede cambiarlos en Ajustes)
    var hasUsageAccess by mutableStateOf(false)
        private set
    var hasNotificationAccess by mutableStateOf(false)
        private set
    var hasCalendarPermission by mutableStateOf(false)
        private set
    var hasStepsPermission by mutableStateOf(false)
        private set

    var screenTimeMillis by mutableStateOf(0L)
        private set
    var events by mutableStateOf<List<CalEvent>>(emptyList())
        private set

    /** Vuelve a leer permisos, tiempo de pantalla y calendario. Lo llaman onResume y el reloj. */
    fun refreshWidgets() {
        viewModelScope.launch {
            hasNotificationAccess = NotificationCounterService.hasAccess(context)
            hasStepsPermission = steps.hasPermission()
            hasUsageAccess = ScreenTime.hasAccess(context)
            hasCalendarPermission = CalendarEvents.hasPermission(context)

            val wantTime = hasUsageAccess && Widget.SCREEN_TIME in enabledWidgets
            val wantCal = hasCalendarPermission && Widget.CALENDAR in enabledWidgets
            val h24 = use24h
            // Las consultas al sistema van fuera del hilo principal para no trabar la UI
            val (time, cal) = withContext(Dispatchers.IO) {
                (if (wantTime) ScreenTime.todayMillis(context) else 0L) to
                    (if (wantCal) CalendarEvents.upcoming(context, 3, h24) else emptyList())
            }
            screenTimeMillis = time
            events = cal
        }
    }

    // ---------------- Hábitos ----------------

    var habits by mutableStateOf(HabitStore.load(prefs.habitsJson))
        private set

    private fun saveHabits(list: List<Habit>) {
        habits = list
        prefs.habitsJson = HabitStore.save(list)
    }

    fun addHabit(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        saveHabits(habits + Habit(id = System.currentTimeMillis(), name = clean))
    }

    fun deleteHabit(id: Long) = saveHabits(habits.filterNot { it.id == id })

    /** Marca o desmarca un hábito en un día (por defecto hoy). */
    fun toggleHabit(id: Long, day: LocalDate = LocalDate.now()) {
        val key = day.toString()
        saveHabits(habits.map { h ->
            if (h.id != id) h
            else h.copy(doneDays = if (key in h.doneDays) h.doneDays - key else h.doneDays + key)
        })
    }
}
