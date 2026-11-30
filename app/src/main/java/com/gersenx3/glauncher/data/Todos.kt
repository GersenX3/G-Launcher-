package com.gersenx3.glauncher.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Un pendiente de la lista de tareas.
 * @param id momento de creación en milisegundos (sirve también para ordenar)
 * @param doneAt cuándo se marcó como hecho; null = sigue pendiente
 */
data class Todo(
    val id: Long,
    val text: String,
    val doneAt: Long? = null,
) {
    val isDone: Boolean get() = doneAt != null
}

/** Convierte la lista de pendientes a JSON y de regreso para guardarla en Prefs. */
object TodoStore {

    /** Los hechos se borran solos después de 7 días para que la lista no crezca sin fin. */
    private const val KEEP_DONE_MS = 7L * 24 * 60 * 60 * 1000

    fun load(json: String, now: Long = System.currentTimeMillis()): List<Todo> = try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Todo(
                id = o.getLong("id"),
                text = o.getString("text"),
                doneAt = if (o.has("doneAt")) o.getLong("doneAt") else null,
            )
        }.filter { it.doneAt == null || now - it.doneAt < KEEP_DONE_MS }
    } catch (_: Exception) {
        emptyList() // JSON dañado: empezamos de cero en lugar de cerrar la app
    }

    fun save(todos: List<Todo>): String {
        val arr = JSONArray()
        todos.forEach { t ->
            val o = JSONObject().put("id", t.id).put("text", t.text)
            t.doneAt?.let { o.put("doneAt", it) }
            arr.put(o)
        }
        return arr.toString()
    }

    /** Orden para mostrar: primero pendientes (más viejos arriba), luego hechos (más recientes arriba). */
    fun sorted(todos: List<Todo>): List<Todo> =
        todos.filter { !it.isDone }.sortedBy { it.id } +
            todos.filter { it.isDone }.sortedByDescending { it.doneAt }
}
