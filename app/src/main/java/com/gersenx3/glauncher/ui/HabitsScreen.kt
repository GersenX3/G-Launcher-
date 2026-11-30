package com.gersenx3.glauncher.ui

import com.gersenx3.glauncher.i18n.LocalStrings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gersenx3.glauncher.LauncherViewModel
import com.gersenx3.glauncher.data.Habit
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Rastreador de hábitos:
 * - Cada hábito muestra los últimos 7 días; toca un día para marcarlo o desmarcarlo.
 * - Tocar el nombre marca HOY.
 * - Mantener presionado el nombre pregunta si lo quieres borrar.
 */
@Composable
fun HabitsScreen(vm: LauncherViewModel) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var newName by remember { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<Habit?>(null) }
    val today = LocalDate.now()
    // Últimos 7 días, de más antiguo a hoy
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        ScreenHeader(s.habitsTitle) { vm.goHome() }

        // ---------- Agregar ----------
        Row(
            Modifier
                .fillMaxWidth()
                .border(2.dp, p.dim)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PText("+ ", color = p.accent)
            BasicTextField(
                value = newName,
                onValueChange = { newName = it.take(40) },
                singleLine = true,
                textStyle = TextStyle(color = p.fg, fontSize = 24.sp, fontFamily = BodyFont),
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { vm.addHabit(newName); newName = "" }),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (newName.isEmpty()) PText(s.newHabitHint, size = 24.sp, color = p.dim)
                        inner()
                    }
                },
            )
            if (newName.isNotBlank()) {
                PText(
                    "OK",
                    Modifier.clickable { vm.addHabit(newName); newName = "" }.padding(start = 8.dp),
                    color = p.accent,
                )
            }
        }

        if (vm.habits.isEmpty()) {
            PText(
                s.habitsEmpty,
                Modifier.padding(top = 20.dp),
                size = 22.sp,
                color = p.dim,
            )
        } else {
            // Encabezado con la inicial de cada día (L M M J V S D según el idioma del teléfono)
            val dayFmt = DateTimeFormatter.ofPattern("EEEEE", s.locale)
            Row(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Box(Modifier.weight(1f))
                week.forEach { d ->
                    PText(
                        d.format(dayFmt).uppercase(s.locale),
                        Modifier.width(DAY_CELL),
                        size = 18.sp,
                        color = if (d == today) p.accent else p.dim,
                        align = TextAlign.Center,
                    )
                }
            }
        }

        LazyColumn(Modifier.fillMaxSize()) {
            items(vm.habits, key = { it.id }) { habit ->
                HabitRow(vm, habit, week, today) { toDelete = habit }
            }
        }
    }

    // ---------- Confirmar borrado ----------
    toDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { PText(s.deleteQuestion(habit.name), size = 24.sp) },
            text = { PText(s.habitDeleteBody, size = 20.sp, color = p.dim) },
            confirmButton = {
                RetroButton(s.delete) { vm.deleteHabit(habit.id); toDelete = null }
            },
            dismissButton = { RetroButton(s.no) { toDelete = null } },
            containerColor = p.bg,
        )
    }
}

/** Ancho de cada casilla de día. */
private val DAY_CELL = 30.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitRow(
    vm: LauncherViewModel,
    habit: Habit,
    week: List<LocalDate>,
    today: LocalDate,
    onAskDelete: () -> Unit,
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val doneToday = habit.isDoneOn(today)
    val streak = habit.streak(today)

    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier
                .weight(1f)
                .combinedClickable(
                    onClick = { vm.toggleHabit(habit.id, today) },
                    onLongClick = onAskDelete,
                ),
        ) {
            PText(habit.name, size = 26.sp, color = if (doneToday) p.accent else p.fg, maxLines = 1)
            PText(
                if (streak > 0) s.streak(streak) else s.noStreak,
                size = 18.sp,
                color = p.dim,
            )
        }
        // Casillas de la semana: "#" cumplido, "." pendiente
        week.forEach { d ->
            val done = habit.isDoneOn(d)
            PText(
                if (done) "#" else ".",
                Modifier
                    .width(DAY_CELL)
                    .clickable { vm.toggleHabit(habit.id, d) }
                    .padding(vertical = 6.dp),
                size = 26.sp,
                color = if (done) p.accent else p.dim,
                align = TextAlign.Center,
            )
        }
    }
}
