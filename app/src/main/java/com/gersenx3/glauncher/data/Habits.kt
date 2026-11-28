package com.gersenx3.glauncher.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Un hábito que se marca una vez al día.
 * @param doneDays días cumplidos en formato ISO (yyyy-MM-dd)
 */
data class Habit(
    val id: Long,
    val name: String,
    val doneDays: Set<String> = emptySet(),
) {
    fun isDoneOn(day: LocalDate): Boolean = day.toString() in doneDays

    /**
     * Racha actual: días seguidos cumplidos hasta hoy.
     * Si hoy todavía no se marca, la racha cuenta desde ayer (no se "rompe" hasta mañana).
     */
    fun streak(today: LocalDate = LocalDate.now()): Int {
        var day = if (isDoneOn(today)) today else today.minusDays(1)
        var count = 0
        while (isDoneOn(day)) {
            count++
            day = day.minusDays(1)
        }
        return count
    }
}

/** Convierte la lista de hábitos a JSON y de regreso para guardarla en Prefs. */
object HabitStore {

    /** Solo guardamos los últimos 400 días de historial para que el JSON no crezca sin fin. */
    private const val KEEP_DAYS = 400L

    fun load(json: String): List<Habit> = try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val days = o.optJSONArray("done") ?: JSONArray()
            Habit(
                id = o.getLong("id"),
                name = o.getString("name"),
                doneDays = (0 until days.length()).map { days.getString(it) }.toSet(),
            )
        }
    } catch (_: Exception) {
        emptyList() // JSON dañado: empezamos de cero en lugar de cerrar la app
    }

    fun save(habits: List<Habit>): String {
        val cutoff = LocalDate.now().minusDays(KEEP_DAYS).toString()
        val arr = JSONArray()
        habits.forEach { h ->
            arr.put(
                JSONObject()
                    .put("id", h.id)
                    .put("name", h.name)
                    // Las fechas ISO se pueden comparar como texto
                    .put("done", JSONArray(h.doneDays.filter { it >= cutoff }.sorted())),
            )
        }
        return arr.toString()
    }
}
