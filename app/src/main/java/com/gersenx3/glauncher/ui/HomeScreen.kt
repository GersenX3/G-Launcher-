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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gersenx3.glauncher.HomeLayout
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

/**
 * Tamaño del texto y cuántos elementos (hábitos, pendientes, eventos) caben en un panel.
 * Con más paneles a la vez, cada uno muestra menos para que el inicio no se desborde.
 * @param narrow true si el panel mide media pantalla de ancho
 */
private data class PanelStyle(val size: TextUnit, val maxItems: Int, val narrow: Boolean)

private fun styleFor(layout: HomeLayout) = when (layout) {
    HomeLayout.TABS -> PanelStyle(22.sp, 5, narrow = false)
    HomeLayout.STACK_2, HomeLayout.LIST -> PanelStyle(22.sp, 3, narrow = false)
    HomeLayout.SIDE_BY_SIDE_2 -> PanelStyle(20.sp, 4, narrow = true)
    HomeLayout.GRID_4 -> PanelStyle(19.sp, 3, narrow = true)
}

/**
 * Pantalla principal:
 *   reloj y fecha  ->  recuadro de funciones (HOY, HÁBITOS, PENDIENTES, AGENDA)  ->  apps favoritas  ->  botones
 * Las apps favoritas usan el espacio que sobra; si son muchas, esa lista tiene scroll.
 * El recuadro se acomoda según Ajustes: pestañas, 2 paneles, cuadrícula o lista.
 * Gestos:
 *   - deslizar hacia arriba abre las apps; hacia abajo, las notificaciones;
 *   - deslizar a los lados dentro del recuadro (o de un panel) cambia lo que muestra.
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

    // Si la lista de apps tiene scroll, el gesto de "deslizar hacia arriba" lo recibe la lista.
    // Este conector recibe lo que la lista ya no pudo desplazar (estaba hasta abajo):
    // si sobra suficiente movimiento hacia arriba, abrimos el cajón igual que siempre.
    val overscrollToDrawer = remember {
        object : NestedScrollConnection {
            var leftover = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) leftover += available.y
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                // El dedo se levantó: termina el gesto
                if (leftover < -SWIPE_THRESHOLD) vm.screen = Screen.APPS
                leftover = 0f
                return Velocity.Zero
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .nestedScroll(overscrollToDrawer)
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

        // ---------- Recuadro de funciones (pestañas o paneles) ----------
        FeatureBox(vm, s)

        Spacer(Modifier.height(20.dp))

        // ---------- Apps favoritas ----------
        // Ocupan todo el espacio que sobra entre el recuadro y los botones de abajo.
        // Si no caben, la lista se desplaza (scroll) en vez de salirse de la pantalla.
        val favs = vm.favoriteApps
        val listState = rememberLazyListState()
        // Solo activamos el scroll cuando de verdad hace falta: así, con pocas apps,
        // deslizar hacia arriba sobre ellas sigue abriendo el cajón.
        val overflows = listState.canScrollForward || listState.canScrollBackward
        LazyColumn(
            state = listState,
            userScrollEnabled = overflows,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (favs.isEmpty()) {
                item {
                    PText(
                        s.favoritesHint,
                        Modifier.padding(vertical = 8.dp),
                        size = 20.sp,
                        color = p.dim,
                    )
                }
            }
            items(favs, key = { it.key }) { app ->
                // Toque = abrir; mantener presionado = menú de opciones (AppMenu.kt)
                AppLabel(vm, app, size = 30.sp, verticalPadding = 9.dp)
            }
        }
        // Aviso tenue de que hay más apps abajo
        if (listState.canScrollForward) {
            PText("v", Modifier.fillMaxWidth(), size = 20.sp, color = p.dim, align = TextAlign.Center)
        }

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
// Recuadro de funciones: elige el acomodo según Ajustes
// =====================================================================

@Composable
private fun FeatureBox(vm: LauncherViewModel, s: Strings) {
    val tabs = vm.homeTabs
    if (tabs.isEmpty()) return
    val layout = vm.homeLayout
    val style = styleFor(layout)
    // Nunca más paneles que funciones encendidas (con 2 funciones, la cuadrícula muestra 2)
    val count = minOf(layout.panels, tabs.size)

    when (layout) {
        HomeLayout.TABS -> {
            val tab = vm.tabForSlot(0) ?: return
            TabBar(vm, tab, s)
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(2.dp, LocalPalette.current.dim)
                    .swipeToShift { vm.shiftSlotTab(0, it, wrap = false) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                TabContent(vm, tab, s, style)
            }
        }

        HomeLayout.STACK_2 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(count) { slot -> Panel(vm, slot, s, style, Modifier.fillMaxWidth()) }
        }

        HomeLayout.SIDE_BY_SIDE_2 -> PanelRow(vm, slots = 0 until count, s, style)

        HomeLayout.GRID_4 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Fila de arriba: paneles 0 y 1. Fila de abajo: 2 y 3 (si hay suficientes funciones).
            PanelRow(vm, slots = 0 until minOf(count, 2), s, style)
            if (count > 2) PanelRow(vm, slots = 2 until count, s, style)
        }

        HomeLayout.LIST -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Todas las funciones a la vista; aquí no se elige, cada una tiene su lugar fijo.
            tabs.forEach { tab -> FixedPanel(vm, tab, s, style) }
        }
    }
}

/** Fila de paneles lado a lado, todos con la misma altura (la del más alto). */
@Composable
private fun PanelRow(vm: LauncherViewModel, slots: IntRange, s: Strings, style: PanelStyle) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        slots.forEach { slot ->
            Panel(vm, slot, s, style, Modifier.weight(1f).fillMaxHeight())
        }
        // Si solo hay un panel en la fila (p. ej. 3 funciones en cuadrícula), el hueco queda vacío
        if (slots.count() == 1 && style.narrow) Spacer(Modifier.weight(1f))
    }
}

/**
 * Un panel con encabezado "<  HÁBITOS  >". Las flechas (o deslizar de lado)
 * cambian lo que muestra este panel; la elección se guarda.
 */
@Composable
private fun Panel(vm: LauncherViewModel, slot: Int, s: Strings, style: PanelStyle, modifier: Modifier) {
    val p = LocalPalette.current
    val tab = vm.tabForSlot(slot) ?: return
    val canShift = vm.homeTabs.size > 1

    Column(
        modifier
            .border(2.dp, p.dim)
            .swipeToShift { if (canShift) vm.shiftSlotTab(slot, it, wrap = true) }
            .padding(horizontal = if (style.narrow) 8.dp else 14.dp, vertical = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (canShift) PanelArrow("<") { vm.shiftSlotTab(slot, -1, wrap = true) }
            PText(
                tabTitle(tab, s),
                Modifier.weight(1f),
                size = style.size,
                color = p.accent,
                align = TextAlign.Center,
                maxLines = 1,
            )
            if (canShift) PanelArrow(">") { vm.shiftSlotTab(slot, +1, wrap = true) }
        }
        TabContent(vm, tab, s, style)
    }
}

/** Panel sin flechas (modo lista): solo título y contenido. */
@Composable
private fun FixedPanel(vm: LauncherViewModel, tab: HomeTab, s: Strings, style: PanelStyle) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .border(2.dp, p.dim)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        PText("-- ${tabTitle(tab, s)} --", size = 18.sp, font = DisplayFont, color = p.dim)
        TabContent(vm, tab, s, style)
    }
}

@Composable
private fun PanelArrow(symbol: String, onClick: () -> Unit) {
    PText(
        symbol,
        Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .width(14.dp),
        size = 22.sp,
        color = LocalPalette.current.dim,
        align = TextAlign.Center,
    )
}

/**
 * Detecta un deslizamiento horizontal y llama [onShift] con +1 (hacia la izquierda =
 * siguiente) o -1 (hacia la derecha = anterior).
 */
private fun Modifier.swipeToShift(onShift: (Int) -> Unit): Modifier = pointerInput(Unit) {
    var total = 0f
    detectHorizontalDragGestures(
        onDragStart = { total = 0f },
        onDragEnd = {
            when {
                total < -SWIPE_THRESHOLD -> onShift(+1)
                total > SWIPE_THRESHOLD -> onShift(-1)
            }
        },
    ) { _, dragAmount -> total += dragAmount }
}

// =====================================================================
// Barra de pestañas (solo en el modo "una a la vez")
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
                    .clickable { vm.setSlotTab(0, tab) }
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

@Composable
private fun TabContent(vm: LauncherViewModel, tab: HomeTab, s: Strings, style: PanelStyle) {
    when (tab) {
        HomeTab.TODAY -> TodayTab(vm, s, style)
        HomeTab.HABITS -> HabitsTab(vm, s, style)
        HomeTab.TODOS -> TodosTab(vm, s, style)
        HomeTab.AGENDA -> AgendaTab(vm, s, style)
    }
}

/** En paneles angostos "ver todo >" no cabe: usamos solo ">". */
private fun seeAll(s: Strings, style: PanelStyle) = if (style.narrow) ">" else s.seeAll

/** Fila "+N más >" que abre la pantalla completa. */
@Composable
private fun MoreRow(hidden: Int, s: Strings, style: PanelStyle, onClick: () -> Unit) {
    if (hidden <= 0) return
    PText(
        s.moreItems(hidden),
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        size = style.size,
        color = LocalPalette.current.dim,
        maxLines = 1,
    )
}

/** HOY: tiempo de pantalla y pasos. */
@Composable
private fun TodayTab(vm: LauncherViewModel, s: Strings, style: PanelStyle) {
    val context = LocalContext.current
    val activityPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { vm.steps.start(); vm.refreshWidgets() }

    if (Widget.SCREEN_TIME in vm.enabledWidgets) {
        WidgetRow(
            s.screenTime,
            if (vm.hasUsageAccess) ScreenTime.format(vm.screenTimeMillis) else s.allow,
            style.size,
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
        WidgetRow(s.steps, value, style.size) {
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
private fun HabitsTab(vm: LauncherViewModel, s: Strings, style: PanelStyle) {
    val p = LocalPalette.current
    val today = LocalDate.now()
    val total = vm.habits.size
    val done = vm.habits.count { it.isDoneOn(today) }

    if (total == 0) {
        WidgetRow(s.habitsWidgetEmpty, "", style.size) { vm.screen = Screen.HABITS }
        return
    }
    WidgetRow(s.habitsProgress(done, total), seeAll(s, style), style.size) { vm.screen = Screen.HABITS }
    // Con 5 o menos se ven todos (como antes); en paneles chicos se recorta.
    val limit = maxOf(style.maxItems, if (style.narrow) 0 else 5)
    val shown = vm.habits.take(limit)
    shown.forEach { habit ->
        val isDone = habit.isDoneOn(today)
        PText(
            (if (isDone) "[x] " else "[ ] ") + habit.name,
            Modifier
                .fillMaxWidth()
                .clickable { vm.toggleHabit(habit.id, today) }
                .padding(start = if (style.narrow) 0.dp else 8.dp, top = 3.dp, bottom = 3.dp),
            size = style.size,
            // Hecho = color de acento; pendiente = color normal
            color = if (isDone) p.accent else p.fg,
            maxLines = 1,
        )
    }
    MoreRow(vm.habits.size - shown.size, s, style) { vm.screen = Screen.HABITS }
}

/** PENDIENTES: agregar y marcar sin salir del inicio. */
@Composable
private fun TodosTab(vm: LauncherViewModel, s: Strings, style: PanelStyle) {
    val pending = vm.todos.count { !it.isDone }

    WidgetRow(
        if (pending == 0) s.todosAllDone else s.todosPending(pending),
        seeAll(s, style),
        style.size,
    ) { vm.screen = Screen.TODOS }

    TodoInput(onAdd = vm::addTodo, modifier = Modifier.padding(vertical = 4.dp), textSize = style.size)

    val shown = vm.todos.take(style.maxItems)
    shown.forEach { todo ->
        TodoRow(
            todo = todo,
            onToggle = { vm.toggleTodo(todo.id) },
            textSize = style.size,
            maxLines = 1,
        )
    }
    MoreRow(vm.todos.size - shown.size, s, style) { vm.screen = Screen.TODOS }
}

/** AGENDA: próximos eventos de hoy y mañana. */
@Composable
private fun AgendaTab(vm: LauncherViewModel, s: Strings, style: PanelStyle) {
    val calendarPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { vm.refreshWidgets() }

    when {
        !vm.hasCalendarPermission -> WidgetRow(s.tabAgenda, s.allow, style.size) {
            calendarPermission.launch(Manifest.permission.READ_CALENDAR)
        }
        vm.events.isEmpty() -> WidgetRow(s.tabAgenda, s.free, style.size) {}
        else -> vm.events.take(style.maxItems).forEach { e ->
            val day = if (e.isTomorrow) s.tomorrow else s.today
            // En paneles angostos el evento ocupa 2 renglones: día/hora y título
            if (style.narrow) {
                Column(Modifier.padding(vertical = 3.dp)) {
                    PText("$day ${e.time ?: s.allDay}", size = style.size, color = LocalPalette.current.dim, maxLines = 1)
                    PText(e.title ?: s.untitled, size = style.size, maxLines = 1)
                }
            } else {
                PText(
                    "$day ${e.time ?: s.allDay}  ${e.title ?: s.untitled}",
                    Modifier.padding(vertical = 3.dp),
                    size = style.size,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Una fila del recuadro: etiqueta a la izquierda (tenue) y valor a la derecha. */
@Composable
private fun WidgetRow(label: String, value: String, size: TextUnit, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        PText(label, Modifier.weight(1f, fill = false), size = size, color = p.dim, maxLines = 1)
        PText(value, Modifier.padding(start = 6.dp), size = size, maxLines = 1)
    }
}

/** Avisa que el inicio ya está lleno (lo usa el cajón de apps). */
fun toastFull(context: Context) =
    Toast.makeText(context, I18n.current.homeFull, Toast.LENGTH_SHORT).show()
