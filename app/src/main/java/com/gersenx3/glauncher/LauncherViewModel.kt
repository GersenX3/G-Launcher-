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
import com.gersenx3.glauncher.data.SearchProvider
import com.gersenx3.glauncher.data.SearchProviders
import com.gersenx3.glauncher.data.Todo
import com.gersenx3.glauncher.data.TodoStore
import com.gersenx3.glauncher.data.Widget
import com.gersenx3.glauncher.i18n.I18n
import com.gersenx3.glauncher.i18n.Lang
import com.gersenx3.glauncher.i18n.Strings
import com.gersenx3.glauncher.i18n.stringsFor
import com.gersenx3.glauncher.ui.Palette
import com.gersenx3.glauncher.ui.paletteById
import com.gersenx3.glauncher.widgets.CalEvent
import com.gersenx3.glauncher.widgets.CalendarEvents
import com.gersenx3.glauncher.widgets.ScreenTime
import com.gersenx3.glauncher.widgets.StepTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Pantallas del launcher. Navegamos cambiando este valor (sin librería de navegación). */
enum class Screen { HOME, APPS, HABITS, TODOS, SETTINGS }

/**
 * Pestañas del recuadro del inicio. Cada una aparece solo si alguno de sus
 * [widgets] está encendido en Ajustes.
 */
enum class HomeTab(val widgets: Set<Widget>) {
    TODAY(setOf(Widget.SCREEN_TIME, Widget.STEPS)),
    HABITS(setOf(Widget.HABITS)),
    TODOS(setOf(Widget.TODOS)),
    AGENDA(setOf(Widget.CALENDAR)),
}

/** Máximo de paneles a la vez en el recuadro del inicio (cuadrícula 2x2). */
const val MAX_PANELS = 4

/**
 * Acomodo del recuadro de funciones del inicio.
 * @param panels cuántos paneles se ven a la vez (0 = todas las pestañas, una debajo de otra)
 */
enum class HomeLayout(val panels: Int) {
    TABS(1),            // una pestaña a la vez, con barra de pestañas
    STACK_2(2),         // 2 paneles, uno arriba del otro
    SIDE_BY_SIDE_2(2),  // 2 paneles lado a lado
    GRID_4(4),          // cuadrícula de 2x2
    LIST(0),            // todas las pestañas visibles, una debajo de otra
}

/**
 * Máximo de apps en el inicio. Si no caben en la pantalla, la lista del inicio
 * se desplaza (scroll), así que el límite solo evita una lista interminable.
 */
const val MAX_FAVORITES = 20

/** Límites de la barra de tamaño de texto (Ajustes). */
const val TEXT_SCALE_MIN = 0.7f
const val TEXT_SCALE_MAX = 1.5f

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

    // ---------------- Idioma ----------------

    /** Idioma elegido; null = primera vez (se muestra el selector de idioma). */
    var language: Lang? by mutableStateOf(Lang.fromCode(prefs.languageCode))
        private set

    /** Textos del idioma activo (español mientras no se elige). */
    val strings: Strings get() = stringsFor(language ?: Lang.ES)

    init {
        I18n.current = strings
    }

    fun chooseLanguage(lang: Lang) {
        language = lang
        prefs.languageCode = lang.code
        I18n.current = stringsFor(lang)
    }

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

    /** Escala del texto (1.0 = 100 %). MainActivity la aplica a todo el launcher. */
    var textScale by mutableStateOf(prefs.textScale.coerceIn(TEXT_SCALE_MIN, TEXT_SCALE_MAX))
        private set

    /**
     * Cambia la escala mientras se arrastra la barra (se ve al instante).
     * @param save true al soltar la barra: ahí se guarda en disco (no en cada movimiento)
     */
    fun changeTextScale(scale: Float, save: Boolean) {
        textScale = scale.coerceIn(TEXT_SCALE_MIN, TEXT_SCALE_MAX)
        if (save) prefs.textScale = textScale
    }

    // ---------------- Apps ----------------

    /** Apps tal como las reporta Android (con su nombre original). */
    private var installedApps: List<AppEntry> = emptyList()

    /** Nombres personalizados: llave de la app -> nombre nuevo. */
    private var renames: Map<String, String> = prefs.renames

    /** Apps con los nombres personalizados ya aplicados, en A-Z. Es lo que ven las pantallas. */
    var apps by mutableStateOf<List<AppEntry>>(emptyList())
        private set

    /** Vuelve a armar [apps] aplicando los nombres personalizados y reordenando. */
    private fun applyRenames() {
        apps = installedApps
            .map { app -> renames[app.key]?.let { app.copy(label = it) } ?: app }
            .sortedBy { it.searchLabel }
    }

    /**
     * Le pone otro nombre a una app (solo en el launcher; la app no cambia).
     * Un nombre vacío o igual al original regresa al nombre real.
     */
    fun renameApp(app: AppEntry, newName: String) {
        val clean = newName.trim()
        renames = if (clean.isEmpty() || clean == app.originalLabel) renames - app.key
        else renames + (app.key to clean)
        prefs.renames = renames
        applyRenames()
    }

    // ---------------- Buscadores del cajón ----------------

    /** Todos los lugares donde se puede buscar (Google, Play Store y apps detectadas). */
    var searchProviders by mutableStateOf(SearchProviders.builtIn)
        private set

    /** Ids de los buscadores apagados en Ajustes. */
    var disabledSearch by mutableStateOf(prefs.disabledSearch)
        private set

    /** Los buscadores que aparecen en el cajón (los encendidos). */
    val enabledSearchProviders: List<SearchProvider>
        get() = searchProviders.filter { it.id !in disabledSearch }

    fun toggleSearchProvider(id: String) {
        disabledSearch = if (id in disabledSearch) disabledSearch - id else disabledSearch + id
        prefs.disabledSearch = disabledSearch
    }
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

    /**
     * Recarga la lista de apps instaladas y los buscadores disponibles
     * (en segundo plano: puede tardar con muchas apps).
     */
    fun refreshApps() {
        viewModelScope.launch {
            val (loaded, providers) = withContext(Dispatchers.IO) {
                AppRepository.load(context) to SearchProviders.load(context)
            }
            installedApps = loaded
            applyRenames()
            searchProviders = providers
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

    // ---------------- Pestañas / paneles del inicio ----------------

    /** Pestañas visibles según los widgets encendidos, en orden. */
    val homeTabs: List<HomeTab>
        get() = HomeTab.entries.filter { tab -> tab.widgets.any { it in enabledWidgets } }

    /** Cómo se acomodan las pestañas en el recuadro (ver [HomeLayout]). */
    var homeLayout by mutableStateOf(
        HomeLayout.entries.firstOrNull { it.name == prefs.homeLayout } ?: HomeLayout.TABS
    )
        private set

    fun chooseHomeLayout(layout: HomeLayout) {
        homeLayout = layout
        prefs.homeLayout = layout.name
    }

    /**
     * Qué pestaña muestra cada panel (hasta 4). null = sin elegir todavía.
     * El panel 0 es también la pestaña abierta en el modo "una a la vez".
     */
    private var slots by mutableStateOf(loadSlots())

    private fun loadSlots(): List<HomeTab?> {
        val saved = prefs.homeSlots.split(",").map { name -> HomeTab.entries.firstOrNull { it.name == name } }
        // Compatibilidad: la versión anterior solo guardaba una pestaña en "homeTab"
        val first = saved.getOrNull(0) ?: HomeTab.entries.firstOrNull { it.name == prefs.homeTab }
        return List(MAX_PANELS) { i -> if (i == 0) first else saved.getOrNull(i) }
    }

    /**
     * Pestaña que muestra el panel [slot]. Si no se ha elegido (o se apagó en Ajustes),
     * cada panel toma una distinta por defecto: el 0 la primera, el 1 la segunda, etc.
     */
    fun tabForSlot(slot: Int): HomeTab? {
        val tabs = homeTabs
        if (tabs.isEmpty()) return null
        return slots.getOrNull(slot)?.takeIf { it in tabs } ?: tabs[slot % tabs.size]
    }

    fun setSlotTab(slot: Int, tab: HomeTab) {
        slots = slots.toMutableList().also { it[slot] = tab }
        prefs.homeSlots = slots.joinToString(",") { it?.name ?: "" }
    }

    /**
     * Cambia la pestaña del panel [slot] a la de al lado.
     * @param wrap true = al llegar al final vuelve al principio (paneles con flechas)
     */
    fun shiftSlotTab(slot: Int, delta: Int, wrap: Boolean) {
        val tabs = homeTabs
        val current = tabs.indexOf(tabForSlot(slot))
        if (current < 0) return
        val next = if (wrap) Math.floorMod(current + delta, tabs.size) else current + delta
        if (next in tabs.indices) setSlotTab(slot, tabs[next])
    }

    // Estado de permisos (se revisa en cada refresh porque el usuario puede cambiarlos en Ajustes)
    var hasUsageAccess by mutableStateOf(false)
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
            hasStepsPermission = steps.hasPermission()
            hasUsageAccess = ScreenTime.hasAccess(context)
            hasCalendarPermission = CalendarEvents.hasPermission(context)

            val wantTime = hasUsageAccess && Widget.SCREEN_TIME in enabledWidgets
            val wantCal = hasCalendarPermission && Widget.CALENDAR in enabledWidgets
            val h24 = use24h
            // Las consultas al sistema van fuera del hilo principal para no trabar la UI
            val (time, cal) = withContext(Dispatchers.IO) {
                (if (wantTime) ScreenTime.todayMillis(context) else 0L) to
                    (if (wantCal) CalendarEvents.upcoming(context, 5, h24) else emptyList())
            }
            screenTimeMillis = time
            events = cal
        }
    }

    // ---------------- Pendientes ----------------

    /** Lista de pendientes ya ordenada (pendientes primero, luego hechos). */
    var todos by mutableStateOf(TodoStore.sorted(TodoStore.load(prefs.todosJson)))
        private set

    private fun saveTodos(list: List<Todo>) {
        todos = TodoStore.sorted(list)
        prefs.todosJson = TodoStore.save(list)
    }

    fun addTodo(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        saveTodos(todos + Todo(id = System.currentTimeMillis(), text = clean))
    }

    /** Marca como hecho o lo regresa a pendiente. */
    fun toggleTodo(id: Long) = saveTodos(todos.map { t ->
        if (t.id != id) t else t.copy(doneAt = if (t.isDone) null else System.currentTimeMillis())
    })

    fun deleteTodo(id: Long) = saveTodos(todos.filterNot { it.id == id })

    fun clearDoneTodos() = saveTodos(todos.filterNot { it.isDone })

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
