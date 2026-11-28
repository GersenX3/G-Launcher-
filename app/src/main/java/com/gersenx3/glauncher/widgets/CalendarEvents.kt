package com.gersenx3.glauncher.widgets

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Un evento ya listo para mostrarse, p. ej. "HOY 12:00 Dentista". */
data class CalEvent(
    val title: String,
    val dayLabel: String,   // "HOY" o "MAÑANA"
    val timeLabel: String,  // "12:00" o "TODO EL DÍA"
)

/** Lee los próximos eventos de hoy y mañana de todos los calendarios del teléfono. */
object CalendarEvents {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * @param max cuántos eventos regresar como máximo
     * @param use24h formato de hora
     */
    fun upcoming(context: Context, max: Int = 3, use24h: Boolean = true): List<CalEvent> {
        if (!hasPermission(context)) return emptyList()

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val now = System.currentTimeMillis()
        val rangeStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEnd = today.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()

        // La tabla "Instances" ya expande eventos repetidos (cumpleaños, juntas semanales...).
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, rangeStart)
            ContentUris.appendId(it, rangeEnd)
        }.build()

        // Nombres de columna como texto: las constantes viven en interfaces protegidas
        // de Java que Kotlin no deja usar directamente.
        val projection = arrayOf("title", "begin", "end", "allDay")
        val timeFmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a")
        val result = mutableListOf<CalEvent>()

        try {
            context.contentResolver.query(uri, projection, null, null, "begin ASC")?.use { c ->
                while (c.moveToNext() && result.size < max) {
                    val title = c.getString(0)?.takeIf { it.isNotBlank() } ?: "(sin título)"
                    val begin = c.getLong(1)
                    val end = c.getLong(2)
                    val allDay = c.getInt(3) == 1
                    if (end <= now) continue // ya terminó

                    // Los eventos de todo el día se guardan en hora UTC, no local
                    val day = Instant.ofEpochMilli(begin).atZone(if (allDay) ZoneOffset.UTC else zone).toLocalDate()
                    val dayLabel = when {
                        day.isBefore(today) -> if (allDay) continue else "HOY" // empezó ayer y sigue
                        day == today -> "HOY"
                        day == today.plusDays(1) -> "MAÑANA"
                        else -> continue
                    }
                    val timeLabel = if (allDay) "TODO EL DÍA"
                    else Instant.ofEpochMilli(begin).atZone(zone).format(timeFmt)
                    result += CalEvent(title, dayLabel, timeLabel)
                }
            }
        } catch (_: SecurityException) {
            // Quitaron el permiso mientras leíamos
        }
        return result
    }
}
