package com.gersenx3.glauncher.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.gersenx3.glauncher.HomeLayout
import com.gersenx3.glauncher.data.Widget
import java.util.Locale

/*
 * Textos de la app en cada idioma.
 *
 * ¿Por qué no usamos strings.xml? Porque el idioma se elige DENTRO del launcher
 * (no depende del idioma del teléfono) y cambiarlo debe ser instantáneo, sin reiniciar.
 * Con estas clases, cambiar de idioma es solo cambiar el objeto activo.
 *
 * Para agregar un idioma nuevo:
 *   1. Agrégalo a [Lang].
 *   2. Crea un `object XxStrings : Strings()` con todas las traducciones.
 *   3. Agrégalo al `when` de [stringsFor].
 */

/** Idiomas disponibles. [nativeName] se muestra tal cual en el selector. */
enum class Lang(val code: String, val nativeName: String) {
    ES("es", "Español"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): Lang? = entries.firstOrNull { it.code == code }
    }
}

fun stringsFor(lang: Lang): Strings = when (lang) {
    Lang.ES -> EsStrings
    Lang.EN -> EnStrings
}

/** Todos los textos visibles. Cada idioma los implementa. */
abstract class Strings {
    /** Locale para formatear fechas (nombres de días y meses). */
    abstract val locale: Locale

    // ---------- General ----------
    abstract val home: String
    abstract val apps: String
    abstract val settings: String
    abstract val ok: String
    abstract val no: String
    abstract val delete: String
    abstract val couldNotOpen: String
    abstract val noPermissionToOpen: String

    // ---------- Inicio y pestañas ----------
    abstract val tabToday: String
    abstract val tabHabits: String
    abstract val tabTodos: String
    abstract val tabAgenda: String
    abstract val screenTime: String
    abstract val steps: String
    abstract val allow: String
    abstract val noSensor: String
    abstract val free: String
    abstract val homeFull: String
    abstract val favoritesHint: String
    abstract val habitsWidgetEmpty: String
    abstract fun habitsProgress(done: Int, total: Int): String
    abstract val seeAll: String
    abstract fun moreItems(n: Int): String

    // ---------- Agenda ----------
    abstract val today: String
    abstract val tomorrow: String
    abstract val allDay: String
    abstract val untitled: String

    // ---------- Hábitos ----------
    abstract val habitsTitle: String
    abstract val newHabitHint: String
    abstract val habitsEmpty: String
    abstract val noStreak: String
    abstract fun streak(days: Int): String
    abstract fun deleteQuestion(name: String): String
    abstract val habitDeleteBody: String

    // ---------- Pendientes ----------
    abstract val todosTitle: String
    abstract val newTodoHint: String
    abstract val todosEmpty: String
    abstract val todosAllDone: String
    abstract val clearDone: String
    abstract fun todosPending(n: Int): String
    abstract val todoDeleteBody: String

    // ---------- Cajón de apps ----------
    abstract fun appsCount(n: Int): String
    abstract val searchHint: String
    abstract val noAppsMatch: String
    abstract val addToHome: String
    abstract val removeFromHome: String
    abstract val hide: String
    abstract val appInfo: String
    abstract val uninstall: String
    abstract val moveUp: String
    abstract val moveDown: String
    abstract val rename: String
    abstract fun renameTitle(name: String): String
    abstract val renameHint: String
    abstract val originalName: String
    abstract val save: String
    abstract val cancel: String
    abstract val searchIn: String

    // ---------- Ajustes ----------
    abstract val sectionLanguage: String
    abstract val sectionTheme: String
    abstract val sectionDisplay: String
    abstract val clock24h: String
    abstract val hideStatusBar: String
    abstract val sectionTextSize: String
    abstract val textPreview: String
    abstract val reset: String
    abstract val sectionSearch: String
    abstract val searchSettingsHint: String
    abstract val sectionHomeBox: String
    abstract val sectionLayout: String
    abstract val layoutHint: String
    abstract fun layoutName(l: HomeLayout): String
    abstract fun sectionHomeApps(n: Int, max: Int): String
    abstract val noFavorites: String
    abstract val sectionHiddenApps: String
    abstract val none: String
    abstract val show: String
    abstract val sectionPermissions: String
    abstract val usageAccess: String
    abstract val calendarAndActivity: String
    abstract val activate: String
    abstract val sectionSystem: String
    abstract val chooseHomeApp: String
    abstract fun about(version: String): String

    abstract fun widgetName(w: Widget): String
    abstract fun paletteName(id: String): String
}

object EsStrings : Strings() {
    override val locale: Locale = Locale("es", "MX")

    override val home = "INICIO"
    override val apps = "APPS"
    override val settings = "AJUSTES"
    override val ok = "OK"
    override val no = "NO"
    override val delete = "BORRAR"
    override val couldNotOpen = "No se pudo abrir"
    override val noPermissionToOpen = "Sin permiso para abrir"

    override val tabToday = "HOY"
    override val tabHabits = "HÁBITOS"
    override val tabTodos = "PENDIENTES"
    override val tabAgenda = "AGENDA"
    override val screenTime = "PANTALLA"
    override val steps = "PASOS"
    override val allow = "permitir >"
    override val noSensor = "sin sensor"
    override val free = "libre"
    override val homeFull = "El inicio ya tiene el máximo de apps"
    override val favoritesHint = "Mantén presionada una app en la lista para ponerla aquí."
    override val habitsWidgetEmpty = "Sin hábitos todavía. añadir >"
    override fun habitsProgress(done: Int, total: Int) = "$done/$total hoy"
    override val seeAll = "ver todo >"
    override fun moreItems(n: Int) = "+$n más >"

    override val today = "HOY"
    override val tomorrow = "MAÑANA"
    override val allDay = "TODO EL DÍA"
    override val untitled = "(sin título)"

    override val habitsTitle = "HÁBITOS"
    override val newHabitHint = "nuevo hábito..."
    override val habitsEmpty = "Agrega algo que quieras hacer cada día: leer, caminar, tomar agua..."
    override val noStreak = "sin racha"
    override fun streak(days: Int) = "racha: $days ${if (days == 1) "día" else "días"}"
    override fun deleteQuestion(name: String) = "¿Borrar \"$name\"?"
    override val habitDeleteBody = "Se pierde su historial."

    override val todosTitle = "PENDIENTES"
    override val newTodoHint = "nuevo pendiente..."
    override val todosEmpty = "Nada pendiente. Escribe arriba lo que tengas que hacer."
    override val todosAllDone = "todo listo :)"
    override val clearDone = "BORRAR HECHOS"
    override fun todosPending(n: Int) = if (n == 1) "1 pendiente" else "$n pendientes"
    override val todoDeleteBody = "No se puede deshacer."

    override fun appsCount(n: Int) = "APPS $n"
    override val searchHint = "buscar..."
    override val noAppsMatch = "No hay apps con ese nombre"
    override val addToHome = "Poner en inicio"
    override val removeFromHome = "Quitar del inicio"
    override val hide = "Ocultar"
    override val appInfo = "Info de la app"
    override val uninstall = "Desinstalar"
    override val moveUp = "Mover arriba"
    override val moveDown = "Mover abajo"
    override val rename = "Renombrar"
    override fun renameTitle(name: String) = "Renombrar \"$name\""
    override val renameHint = "nuevo nombre..."
    override val originalName = "NOMBRE ORIGINAL"
    override val save = "GUARDAR"
    override val cancel = "CANCELAR"
    override val searchIn = "buscar en:"

    override val sectionLanguage = "IDIOMA"
    override val sectionTheme = "TEMA"
    override val sectionDisplay = "PANTALLA"
    override val clock24h = "Reloj de 24 horas"
    override val hideStatusBar = "Ocultar barra de estado"
    override val sectionTextSize = "TAMAÑO DEL TEXTO"
    override val textPreview = "Así se ve el texto"
    override val reset = "100%"
    override val sectionSearch = "BUSCAR EN"
    override val searchSettingsHint = "Aparecen en la lista de apps cuando escribes algo. Tócalos para buscar ahí."
    override val sectionHomeBox = "PESTAÑAS DEL INICIO"
    override val sectionLayout = "DISEÑO DEL RECUADRO"
    override val layoutHint = "En los paneles, toca < > o desliza de lado para elegir qué muestra cada uno."
    override fun layoutName(l: HomeLayout) = when (l) {
        HomeLayout.TABS -> "Pestañas (una a la vez)"
        HomeLayout.STACK_2 -> "2 paneles: arriba y abajo"
        HomeLayout.SIDE_BY_SIDE_2 -> "2 paneles: lado a lado"
        HomeLayout.GRID_4 -> "4 paneles: cuadrícula"
        HomeLayout.LIST -> "Todas en lista"
    }
    override fun sectionHomeApps(n: Int, max: Int) = "APPS EN INICIO $n/$max"
    override val noFavorites = "Ninguna. Agrégalas desde la lista de apps."
    override val sectionHiddenApps = "APPS OCULTAS"
    override val none = "Ninguna."
    override val show = "mostrar"
    override val sectionPermissions = "PERMISOS"
    override val usageAccess = "Datos de uso (tiempo de pantalla)"
    override val calendarAndActivity = "Calendario y actividad física"
    override val activate = "activar >"
    override val sectionSystem = "SISTEMA"
    override val chooseHomeApp = "ELEGIR APP DE INICIO"
    override fun about(version: String) = "G-Launcher $version · fuentes Silkscreen y VT323 (OFL)"

    override fun widgetName(w: Widget) = when (w) {
        Widget.SCREEN_TIME -> "Tiempo de pantalla"
        Widget.STEPS -> "Pasos"
        Widget.HABITS -> "Hábitos"
        Widget.TODOS -> "Pendientes"
        Widget.CALENDAR -> "Agenda (calendario)"
    }

    override fun paletteName(id: String) = when (id) {
        "keypad" -> "Teclado naranja"
        "monitor" -> "Monitor verde"
        "watch" -> "Reloj nocturno"
        "amber" -> "Terminal ámbar"
        "paper" -> "Papel"
        "mono" -> "Blanco y negro"
        else -> id
    }
}

object EnStrings : Strings() {
    override val locale: Locale = Locale.US

    override val home = "HOME"
    override val apps = "APPS"
    override val settings = "SETTINGS"
    override val ok = "OK"
    override val no = "NO"
    override val delete = "DELETE"
    override val couldNotOpen = "Couldn't open it"
    override val noPermissionToOpen = "No permission to open it"

    override val tabToday = "TODAY"
    override val tabHabits = "HABITS"
    override val tabTodos = "TO-DO"
    override val tabAgenda = "AGENDA"
    override val screenTime = "SCREEN"
    override val steps = "STEPS"
    override val allow = "allow >"
    override val noSensor = "no sensor"
    override val free = "free"
    override val homeFull = "Home already has the maximum number of apps"
    override val favoritesHint = "Long-press an app in the list to pin it here."
    override val habitsWidgetEmpty = "No habits yet. add >"
    override fun habitsProgress(done: Int, total: Int) = "$done/$total today"
    override val seeAll = "see all >"
    override fun moreItems(n: Int) = "+$n more >"

    override val today = "TODAY"
    override val tomorrow = "TOMORROW"
    override val allDay = "ALL DAY"
    override val untitled = "(untitled)"

    override val habitsTitle = "HABITS"
    override val newHabitHint = "new habit..."
    override val habitsEmpty = "Add something you want to do every day: read, walk, drink water..."
    override val noStreak = "no streak"
    override fun streak(days: Int) = "streak: $days ${if (days == 1) "day" else "days"}"
    override fun deleteQuestion(name: String) = "Delete \"$name\"?"
    override val habitDeleteBody = "Its history will be lost."

    override val todosTitle = "TO-DO"
    override val newTodoHint = "new task..."
    override val todosEmpty = "Nothing to do. Type above what you need to get done."
    override val todosAllDone = "all done :)"
    override val clearDone = "CLEAR DONE"
    override fun todosPending(n: Int) = if (n == 1) "1 left" else "$n left"
    override val todoDeleteBody = "This can't be undone."

    override fun appsCount(n: Int) = "APPS $n"
    override val searchHint = "search..."
    override val noAppsMatch = "No apps with that name"
    override val addToHome = "Pin to home"
    override val removeFromHome = "Remove from home"
    override val hide = "Hide"
    override val appInfo = "App info"
    override val uninstall = "Uninstall"
    override val moveUp = "Move up"
    override val moveDown = "Move down"
    override val rename = "Rename"
    override fun renameTitle(name: String) = "Rename \"$name\""
    override val renameHint = "new name..."
    override val originalName = "ORIGINAL NAME"
    override val save = "SAVE"
    override val cancel = "CANCEL"
    override val searchIn = "search in:"

    override val sectionLanguage = "LANGUAGE"
    override val sectionTheme = "THEME"
    override val sectionDisplay = "DISPLAY"
    override val clock24h = "24-hour clock"
    override val hideStatusBar = "Hide status bar"
    override val sectionTextSize = "TEXT SIZE"
    override val textPreview = "This is how text looks"
    override val reset = "100%"
    override val sectionSearch = "SEARCH IN"
    override val searchSettingsHint = "They show up in the app list when you type something. Tap one to search there."
    override val sectionHomeBox = "HOME TABS"
    override val sectionLayout = "BOX LAYOUT"
    override val layoutHint = "In panels, tap < > or swipe sideways to pick what each one shows."
    override fun layoutName(l: HomeLayout) = when (l) {
        HomeLayout.TABS -> "Tabs (one at a time)"
        HomeLayout.STACK_2 -> "2 panels: top and bottom"
        HomeLayout.SIDE_BY_SIDE_2 -> "2 panels: side by side"
        HomeLayout.GRID_4 -> "4 panels: grid"
        HomeLayout.LIST -> "All in a list"
    }
    override fun sectionHomeApps(n: Int, max: Int) = "HOME APPS $n/$max"
    override val noFavorites = "None. Add them from the app list."
    override val sectionHiddenApps = "HIDDEN APPS"
    override val none = "None."
    override val show = "show"
    override val sectionPermissions = "PERMISSIONS"
    override val usageAccess = "Usage access (screen time)"
    override val calendarAndActivity = "Calendar and physical activity"
    override val activate = "enable >"
    override val sectionSystem = "SYSTEM"
    override val chooseHomeApp = "CHOOSE HOME APP"
    override fun about(version: String) = "G-Launcher $version · Silkscreen and VT323 fonts (OFL)"

    override fun widgetName(w: Widget) = when (w) {
        Widget.SCREEN_TIME -> "Screen time"
        Widget.STEPS -> "Steps"
        Widget.HABITS -> "Habits"
        Widget.TODOS -> "To-do"
        Widget.CALENDAR -> "Agenda (calendar)"
    }

    override fun paletteName(id: String) = when (id) {
        "keypad" -> "Orange keypad"
        "monitor" -> "Green monitor"
        "watch" -> "Night watch"
        "amber" -> "Amber terminal"
        "paper" -> "Paper"
        "mono" -> "Black and white"
        else -> id
    }
}

/** Textos activos dentro de Compose: `val s = LocalStrings.current`. */
val LocalStrings = staticCompositionLocalOf<Strings> { EsStrings }

/**
 * Textos activos fuera de Compose (Toasts, etc.).
 * Lo actualiza LauncherViewModel cada vez que cambia el idioma.
 */
object I18n {
    @Volatile
    var current: Strings = EsStrings
}
