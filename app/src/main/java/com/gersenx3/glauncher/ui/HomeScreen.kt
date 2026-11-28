package com.gersenx3.glauncher.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gersenx3.glauncher.LauncherViewModel
import com.gersenx3.glauncher.Screen
import com.gersenx3.glauncher.data.AppRepository
import com.gersenx3.glauncher.data.Widget
import com.gersenx3.glauncher.widgets.ScreenTime
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Distancia (en px) que hay que deslizar para que cuente como gesto. */
private const val SWIPE_THRESHOLD = 120f

/**
 * Pantalla principal:
 *   reloj y fecha  ->  recuadro de widgets  ->  apps favoritas  ->  botones de abajo
 * Gestos: deslizar hacia arriba abre las apps; hacia abajo, las notificaciones.
 */
@Composable
fun HomeScreen(vm: LauncherViewModel) {
    val p = LocalPalette.current
    val context = LocalContext.current

    // ----- Reloj: se actualiza justo al cambiar cada minuto -----
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            if (vm.isForeground) vm.refreshWidgets()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    // ----- Permisos que se piden con el diálogo normal de Android -----
    val calendarPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { vm.refreshWidgets() }
    val activityPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { vm.steps.start(); vm.refreshWidgets() }

    Column(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        when {
                            total < -SWIPE_THRESHOLD -> vm.screen = Screen.APPS
                            total > SWIPE_THRESHOLD -> AppRepository.expandNotifications(context)
                            else -> Unit // gesto muy corto: lo ignoramos
                        }
                    },
                ) { _, dragAmount -> total += dragAmount }
            }
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        // ---------- Reloj y fecha ----------
        val timeFmt = if (vm.use24h) "HH:mm" else "h:mm"
        PText(
            now.format(DateTimeFormatter.ofPattern(timeFmt)),
            Modifier
                .padding(top = 24.dp)
                .clickable { AppRepository.safeStart(context, Intent(AlarmClock.ACTION_SHOW_ALARMS)) },
            size = 64.sp,
            font = DisplayFont,
            color = p.accent,
        )
        PText(
            // "sáb. 28 nov." -> "SÁB 28 NOV"
            now.format(DateTimeFormatter.ofPattern("EEE d MMM")).replace(".", "").uppercase(),
            size = 26.sp,
            color = p.dim,
        )

        Spacer(Modifier.height(24.dp))

        // ---------- Recuadro de widgets ----------
        val widgets = vm.enabledWidgets
        if (widgets.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(2.dp, p.dim)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (Widget.SCREEN_TIME in widgets) {
                    WidgetRow(
                        "PANTALLA",
                        if (vm.hasUsageAccess) ScreenTime.format(vm.screenTimeMillis) else "permitir >",
                    ) {
                        if (!vm.hasUsageAccess) AppRepository.safeStart(context, ScreenTime.settingsIntent())
                    }
                }
                if (Widget.STEPS in widgets) {
                    val value = when {
                        !vm.steps.available -> "sin sensor"
                        !vm.hasStepsPermission -> "permitir >"
                        else -> "%,d".format(vm.steps.steps)
                    }
                    WidgetRow("PASOS", value) {
                        if (vm.steps.available && !vm.hasStepsPermission &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                        ) {
                            activityPermission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        }
                    }
                }
                if (Widget.HABITS in widgets) {
                    val today = LocalDate.now()
                    val total = vm.habits.size
                    val done = vm.habits.count { it.isDoneOn(today) }
                    // La fila de título abre la pantalla de hábitos (historial, rachas, añadir/borrar)
                    WidgetRow("HÁBITOS", if (total == 0) "añadir >" else "$done/$total") {
                        vm.screen = Screen.HABITS
                    }
                    // Cada hábito se marca/desmarca para HOY con un toque, sin salir del inicio
                    vm.habits.forEach { habit ->
                        val isDone = habit.isDoneOn(today)
                        PText(
                            (if (isDone) "[x] " else "[ ] ") + habit.name,
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.toggleHabit(habit.id, today) }
                                .padding(start = 8.dp, top = 3.dp, bottom = 3.dp),
                            size = 22.sp,
                            // Hecho = color de acento; pendiente = color normal
                            color = if (isDone) p.accent else p.fg,
                            maxLines = 1,
                        )
                    }
                }
                if (Widget.CALENDAR in widgets) {
                    if (!vm.hasCalendarPermission) {
                        WidgetRow("AGENDA", "permitir >") {
                            calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                        }
                    } else if (vm.events.isEmpty()) {
                        WidgetRow("AGENDA", "libre") {}
                    } else {
                        vm.events.forEach { e ->
                            PText(
                                "${e.dayLabel} ${e.timeLabel}  ${e.title}",
                                Modifier.padding(vertical = 3.dp),
                                size = 22.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ---------- Apps favoritas ----------
        val favs = vm.favoriteApps
        if (favs.isEmpty()) {
            PText(
                "Mantén presionada una app en la lista para ponerla aquí.",
                Modifier.padding(vertical = 8.dp),
                size = 20.sp,
                color = p.dim,
            )
        }
        favs.forEach { app ->
            PText(
                app.label,
                Modifier
                    .fillMaxWidth()
                    .clickable { AppRepository.launch(context, app) }
                    .padding(vertical = 9.dp),
                size = 30.sp,
                maxLines = 1,
            )
        }

        // Empuja los botones hasta abajo
        Spacer(Modifier.weight(1f))

        // ---------- Botones de abajo ----------
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RetroButton("APPS") { vm.screen = Screen.APPS }
            RetroButton("AJUSTES") { vm.screen = Screen.SETTINGS }
        }
    }
}

/** Una fila del recuadro: etiqueta a la izquierda (tenue) y valor a la derecha. */
@Composable
private fun WidgetRow(label: String, value: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        PText(label, size = 22.sp, color = p.dim)
        PText(value, size = 22.sp)
    }
}

/** Avisa que el inicio ya está lleno (lo usa el cajón de apps). */
fun toastFull(context: android.content.Context) =
    Toast.makeText(context, "El inicio ya tiene el máximo de apps", Toast.LENGTH_SHORT).show()
