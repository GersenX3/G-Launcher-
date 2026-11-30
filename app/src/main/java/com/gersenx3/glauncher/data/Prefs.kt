package com.gersenx3.glauncher.data

import android.content.Context
import androidx.core.content.edit

/**
 * Todas las preferencias del launcher, guardadas en SharedPreferences.
 * Es un envoltorio simple: cada propiedad lee/escribe directo al disco.
 */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("glauncher", Context.MODE_PRIVATE)

    // ---------- Idioma ----------

    /** Código del idioma elegido ("es", "en"). Vacío = todavía no se elige (primera vez). */
    var languageCode: String
        get() = sp.getString("language", "") ?: ""
        set(v) = sp.edit { putString("language", v) }

    // ---------- Apariencia ----------

    var paletteId: String
        get() = sp.getString("palette", "keypad") ?: "keypad"
        set(v) = sp.edit { putString("palette", v) }

    var use24h: Boolean
        get() = sp.getBoolean("use24h", true)
        set(v) = sp.edit { putBoolean("use24h", v) }

    var hideStatusBar: Boolean
        get() = sp.getBoolean("hideStatusBar", false)
        set(v) = sp.edit { putBoolean("hideStatusBar", v) }

    // ---------- Apps ----------

    /**
     * Apps favoritas en el inicio, EN ORDEN. Se guardan como texto separado por saltos
     * de línea porque un StringSet de SharedPreferences no conserva el orden.
     * Cada elemento es la "llave" de la app (ComponentName aplanado).
     */
    var favorites: List<String>
        get() = sp.getString("favorites", "")!!.split("\n").filter { it.isNotBlank() }
        set(v) = sp.edit { putString("favorites", v.joinToString("\n")) }

    /** Apps ocultas del cajón. */
    var hidden: Set<String>
        get() = sp.getStringSet("hidden", emptySet())!!.toSet()
        set(v) = sp.edit { putStringSet("hidden", v) }

    // ---------- Widgets (qué se muestra en el recuadro del inicio) ----------

    fun widgetEnabled(w: Widget): Boolean = sp.getBoolean("widget_${w.name}", true)
    fun setWidgetEnabled(w: Widget, enabled: Boolean) = sp.edit { putBoolean("widget_${w.name}", enabled) }

    /** Acomodo del recuadro del inicio (nombre de HomeLayout). */
    var homeLayout: String
        get() = sp.getString("homeLayout", "") ?: ""
        set(v) = sp.edit { putString("homeLayout", v) }

    /** Pestaña de cada panel, separadas por comas (nombres de HomeTab; vacío = automática). */
    var homeSlots: String
        get() = sp.getString("homeSlots", "") ?: ""
        set(v) = sp.edit { putString("homeSlots", v) }

    /** Pestaña que estaba abierta en el inicio (versión anterior; se migra a homeSlots). */
    var homeTab: String
        get() = sp.getString("homeTab", "") ?: ""
        set(v) = sp.edit { putString("homeTab", v) }

    // ---------- Pendientes (JSON, ver TodoStore) ----------

    var todosJson: String
        get() = sp.getString("todos", "[]") ?: "[]"
        set(v) = sp.edit { putString("todos", v) }

    // ---------- Hábitos (JSON, ver HabitStore) ----------

    var habitsJson: String
        get() = sp.getString("habits", "[]") ?: "[]"
        set(v) = sp.edit { putString("habits", v) }

    // ---------- Contador de pasos (ver StepTracker) ----------

    /** Día (yyyy-MM-dd) al que corresponde la base guardada. */
    var stepsDay: String
        get() = sp.getString("stepsDay", "") ?: ""
        set(v) = sp.edit { putString("stepsDay", v) }

    /** Valor del sensor al empezar el día. Pasos de hoy = lectura actual - base. */
    var stepsBase: Float
        get() = sp.getFloat("stepsBase", 0f)
        set(v) = sp.edit { putFloat("stepsBase", v) }

    /** Última lectura cruda del sensor; sirve para detectar reinicios del teléfono. */
    var stepsLastRaw: Float
        get() = sp.getFloat("stepsLastRaw", 0f)
        set(v) = sp.edit { putFloat("stepsLastRaw", v) }
}

/**
 * Funciones que pueden aparecer en las pestañas del inicio.
 * El nombre visible de cada una está en i18n/Strings.kt (widgetName).
 */
enum class Widget {
    SCREEN_TIME,
    STEPS,
    HABITS,
    TODOS,
    CALENDAR,
}
