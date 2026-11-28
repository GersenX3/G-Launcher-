package com.gersenx3.glauncher.widgets

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId

/**
 * Tiempo de pantalla de hoy, calculado con los eventos de uso del sistema.
 * Requiere el acceso especial "Acceso a datos de uso" (no es un permiso normal).
 */
object ScreenTime {

    // Códigos de evento como números para funcionar igual en Android 8 y en 14.
    private const val RESUMED = 1          // ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
    private const val PAUSED = 2           // ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
    private const val SCREEN_OFF = 16      // SCREEN_NON_INTERACTIVE (Android 9+)

    /** ¿El usuario ya activó el acceso a datos de uso para esta app? */
    fun hasAccess(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Intent para mandar al usuario a activar el acceso. */
    fun settingsIntent(): Intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    /**
     * Milisegundos que el usuario ha pasado hoy dentro de otras apps.
     * No cuenta el tiempo en este launcher (estar en el inicio no es "usar el teléfono").
     *
     * Recorremos los eventos en orden: cuando una app pasa al frente empezamos a contar,
     * y paramos cuando se va al fondo o se apaga la pantalla.
     */
    fun todayMillis(context: Context): Long {
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return 0L
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val end = System.currentTimeMillis()

        val events = usm.queryEvents(start, end)
        val event = UsageEvents.Event()
        var total = 0L
        var currentPkg: String? = null
        var currentStart = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                RESUMED -> {
                    // Si había otra app al frente, cerramos su tramo antes de abrir uno nuevo
                    if (currentPkg != null) total += event.timeStamp - currentStart
                    currentPkg = event.packageName.takeIf { it != context.packageName }
                    currentStart = event.timeStamp
                }
                PAUSED -> if (event.packageName == currentPkg) {
                    total += event.timeStamp - currentStart
                    currentPkg = null
                }
                SCREEN_OFF -> if (currentPkg != null) {
                    total += event.timeStamp - currentStart
                    currentPkg = null
                }
            }
        }
        // App que sigue abierta en este momento
        if (currentPkg != null) total += end - currentStart
        return total
    }

    /** 8100000 ms -> "2h 15m". */
    fun format(millis: Long): String {
        val minutes = millis / 60_000
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
}
