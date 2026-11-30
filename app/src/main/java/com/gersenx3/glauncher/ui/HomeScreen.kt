package com.gersenx3.glauncher.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import com.gersenx3.glauncher.HomeTab
import com.gersenx3.glauncher.LauncherViewModel
import com.gersenx3.glauncher.Screen
import com.gersenx3.glauncher.data.AppRepository
import com.gersenx3.glauncher.data.Widget
import com.gersenx3.glauncher.i18n.I18n
import com.gersenx3.glauncher.i18n.LocalStrings
import com.gersenx3.glauncher.i18n.Strings
import com.gersenx3.glauncher.widgets.ScreenTime
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Distancia (en px) que hay que deslizar para que cuente como gesto. */
private const val SWIPE_THRESHOLD = 120f

/** Cuántos pendientes caben en la pestaña del inicio antes de mostrar "+N más". */
private const val HOME_TODOS_MAX = 5

/**
 * Pantalla principal:
 *   reloj y fecha  ->  pestañas (HOY, HÁBITOS, PENDIENTES, AGENDA)  ->  apps favoritas  ->  botones
 * Gestos:
 *   - deslizar hacia arriba abre las apps; hacia abajo, las notificaciones;
 *   - deslizar a los lados dentro del recuadro cambia de pestaña.
 */
@Composable
fun HomeScreen(vm: LauncherViewModel) {
    val p = LocalPalette.current
    val s = LocalStrings.current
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
            // "sáb. 28 nov." -> "SÁB 28 NOV" / "Sat 28 Nov" -> "SAT 28 NOV"
            now.format(DateTimeFormatter.ofPattern("EEE d MMM", s.locale)).replace(".", "").uppercase(s.locale),
            size = 26.sp,
            color = p.dim,
        )

        Spacer(Modifier.height(24.dp))

        // ---------- Pestañas ----------
        val tab = vm.homeTab
        if (tab != null) {
            TabBar(vm, tab, s)
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(2.dp, p.dim)
                    // Deslizar a la izquierda = pestaña siguiente; a la derecha = anterior
                    .pointerInput(Unit) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                when {
                                    total < -SWIPE_THRESHOLD -> vm.shiftHomeTab(+1)
                                    total > SWIPE_THRESHOLD -> vm.shiftHomeTab(-1)
                                }
                            },
                        ) { _, dragAmount -> total += dragAmount }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                when (tab) {
                    HomeTab.TODAY -> TodayTab(vm, s)
                    HomeTab.HABITS -> HabitsTab(vm, s)
                    HomeTab.TODOS -> TodosTab(vm, s)
                    HomeTab.AGENDA -> AgendaTab(vm, s)
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ---------- Apps favoritas ----------
        val favs = vm.favoriteApps
        if (favs.isEmpty()) {
            PText(
                s.favoritesHint,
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
            RetroButton(s.apps) { vm.screen = Screen.APPS }
            RetroButton(s.settings) { vm.screen = Screen.SETTINGS }
        }
    }
}

// =====================================================================
// Barra de pestañas
// =====================================================================

/**
 * Fila de pestañas estilo terminal: la activa va entre corchetes y con el color de acento,
 * las demás tenues. Si no caben, se desliza de lado.
 */
@Composable
private fun TabBar(vm: LauncherViewModel, selected: HomeTab, s: Strings) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 4.dp),
    ) {
        vm.homeTabs.forEach { tab ->
            val active = tab == selected
            PText(
                if (active) "[${tabTitle(tab, s)}]" else " ${tabTitle(tab, s)} ",
                Modifier
                    .clickable { vm.selectHomeTab(tab) }
                    .padding(end = 6.dp, top = 4.dp, bottom = 4.dp),
                size = 22.sp,
                color = if (active) p.accent else p.dim,
                maxLines = 1,
            )
        }
    }
}

private fun tabTitle(tab: HomeTab, s: Strings) = when (tab) {
    HomeTab.TODAY -> s.tabToday
    HomeTab.HABITS -> s.tabHabits
    HomeTab.TODOS -> s.tabTodos
    HomeTab.AGENDA -> s.tabAgenda
}

// =====================================================================
// Contenido de cada pestaña
// =====================================================================

/** HOY: tiempo de pantalla y pasos. */
@Composable
private fun TodayTab(vm: LauncherViewModel, s: Strings) {
    val context = LocalContext.current
    val activityPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { vm.steps.start(); vm.refreshWidgets() }

    if (Widget.SCREEN_TIME in vm.enabledWidgets) {
        WidgetRow(
            s.screenTime,
            if (vm.hasUsageAccess) ScreenTime.format(vm.screenTimeMillis) else s.allow,
        ) {
            if (!vm.hasUsageAccess) AppRepository.safeStart(context, ScreenTime.settingsIntent())
        }
    }
    if (Widget.STEPS in vm.enabledWidgets) {
        val value = when {
            !vm.steps.available -> s.noSensor
            !vm.hasStepsPermission -> s.allow
            else -> "%,d".format(s.locale, vm.steps.steps)
        }
        WidgetRow(s.steps, value) {
            if (vm.steps.available && !vm.hasStepsPermission &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            ) {
                activityPermission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        }
    }
}

/** HÁBITOS: se marcan para hoy con un toque. La fila de arriba abre la pantalla completa. */
@Composable
private fun HabitsTab(vm: LauncherViewModel, s: Strings) {
    val p = LocalPalette.current
    val today = LocalDate.now()
    val total = vm.habits.size
    val done = vm.habits.count { it.isDoneOn(today) }

    if (total == 0) {
        WidgetRow(s.habitsWidgetEmpty, "") { vm.screen = Screen.HABITS }
        return
    }
    WidgetRow(s.habitsProgress(done, total), s.seeAll) { vm.screen = Screen.HABITS }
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

/** PENDIENTES: agregar y marcar sin salir del inicio. */
@Composable
private fun TodosTab(vm: LauncherViewModel, s: Strings) {
    val p = LocalPalette.current
    val pending = vm.todos.count { !it.isDone }

    WidgetRow(
        if (vm.todos.isEmpty() || pending == 0) s.todosAllDone else s.todosPending(pending),
        s.seeAll,
    ) { vm.screen = Screen.TODOS }

    TodoInput(onAdd = vm::addTodo, modifier = Modifier.padding(vertical = 4.dp), textSize = 22.sp)

    val shown = vm.todos.take(HOME_TODOS_MAX)
    shown.forEach { todo ->
        TodoRow(
            todo = todo,
            onToggle = { vm.toggleTodo(todo.id) },
            textSize = 22.sp,
            maxLines = 1,
        )
    }
    val hiddenCount = vm.todos.size - shown.size
    if (hiddenCount > 0) {
        PText(
            s.moreItems(hiddenCount),
            Modifier
                .fillMaxWidth()
                .clickable { vm.screen = Screen.TODOS }
                .padding(vertical = 3.dp),
            size = 20.sp,
            color = p.dim,
        )
    }
}

/** AGENDA: próximos eventos de hoy y mañana. */
@Composable
private fun AgendaTab(vm: LauncherViewModel, s: Strings) {
    val calendarPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { vm.refreshWidgets() }

    when {
        !vm.hasCalendarPermission -> WidgetRow(s.tabAgenda, s.allow) {
            calendarPermission.launch(Manifest.permission.READ_CALENDAR)
        }
        vm.events.isEmpty() -> WidgetRow(s.tabAgenda, s.free) {}
        else -> vm.events.forEach { e ->
            val day = if (e.isTomorrow) s.tomorrow else s.today
            PText(
                "$day ${e.time ?: s.allDay}  ${e.title ?: s.untitled}",
                Modifier.padding(vertical = 3.dp),
                size = 22.sp,
                maxLines = 1,
            )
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
fun toastFull(context: Context) =
    Toast.makeText(context, I18n.current.homeFull, Toast.LENGTH_SHORT).show()
