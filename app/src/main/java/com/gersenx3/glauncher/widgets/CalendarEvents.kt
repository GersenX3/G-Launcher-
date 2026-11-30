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

/**
 * Un evento de hoy o mañana. Los textos "HOY"/"MAÑANA"/"TODO EL DÍA" los pone la
 * pantalla según el idioma elegido.
 * @param title título; null si el evento no tiene
 * @param time hora ya formateada ("12:00"); null = evento de todo el día
 */
data class CalEvent(
    val title: String?,
    val isTomorrow: Boolean,
    val time: String?,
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
                    val title = c.getString(0)?.takeIf { it.isNotBlank() }
                    val begin = c.getLong(1)
                    val end = c.getLong(2)
                    val allDay = c.getInt(3) == 1
                    if (end <= now) continue // ya terminó

                    // Los eventos de todo el día se guardan en hora UTC, no local
                    val day = Instant.ofEpochMilli(begin).atZone(if (allDay) ZoneOffset.UTC else zone).toLocalDate()
                    val isTomorrow = when {
                        day.isBefore(today) -> if (allDay) continue else false // empezó ayer y sigue
                        day == today -> false
                        day == today.plusDays(1) -> true
                        else -> continue
                    }
                    val time = if (allDay) null
                    else Instant.ofEpochMilli(begin).atZone(zone).format(timeFmt)
                    result += CalEvent(title, isTomorrow, time)
                }
            }
        } catch (_: SecurityException) {
            // Quitaron el permiso mientras leíamos
        }
        return result
    }
}
