package com.gersenx3.glauncher.ui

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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gersenx3.glauncher.LauncherViewModel
import com.gersenx3.glauncher.data.Todo
import com.gersenx3.glauncher.i18n.LocalStrings

/**
 * Lista completa de pendientes:
 * - Escribe arriba y presiona "OK" (o Enter) para agregar.
 * - Toca un pendiente para marcarlo como hecho (o regresarlo).
 * - Mantén presionado para borrarlo.
 * - Los hechos se borran solos a los 7 días, o todos de una vez con "BORRAR HECHOS".
 */
@Composable
fun TodoScreen(vm: LauncherViewModel) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var toDelete by remember { mutableStateOf<Todo?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        ScreenHeader(s.todosTitle) { vm.goHome() }

        TodoInput(onAdd = vm::addTodo)

        val pending = vm.todos.count { !it.isDone }
        PText(
            if (vm.todos.isEmpty()) s.todosEmpty
            else if (pending == 0) s.todosAllDone
            else s.todosPending(pending),
            Modifier.padding(top = 12.dp, bottom = 4.dp),
            size = 20.sp,
            color = p.dim,
        )

        LazyColumn(Modifier.weight(1f)) {
            items(vm.todos, key = { it.id }) { todo ->
                TodoRow(
                    todo = todo,
                    onToggle = { vm.toggleTodo(todo.id) },
                    onLongPress = { toDelete = todo },
                )
            }
        }

        if (vm.todos.any { it.isDone }) {
            RetroButton(s.clearDone) { vm.clearDoneTodos() }
        }
    }

    // ---------- Confirmar borrado ----------
    toDelete?.let { todo ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { PText(s.deleteQuestion(todo.text), size = 24.sp) },
            text = { PText(s.todoDeleteBody, size = 20.sp, color = p.dim) },
            confirmButton = { RetroButton(s.delete) { vm.deleteTodo(todo.id); toDelete = null } },
            dismissButton = { RetroButton(s.no) { toDelete = null } },
            containerColor = p.bg,
        )
    }
}

/**
 * Campo "+ nuevo pendiente..." con borde. Se usa aquí y en la pestaña del inicio.
 * @param onAdd recibe el texto escrito; el campo se limpia solo.
 */
@Composable
fun TodoInput(onAdd: (String) -> Unit, modifier: Modifier = Modifier, textSize: TextUnit = 24.sp) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var text by remember { mutableStateOf("") }
    val submit = {
        onAdd(text)
        text = ""
    }

    Row(
        modifier
            .fillMaxWidth()
            .border(2.dp, p.dim)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PText("+ ", size = textSize, color = p.accent)
        BasicTextField(
            value = text,
            onValueChange = { text = it.take(80) },
            singleLine = true,
            textStyle = TextStyle(color = p.fg, fontSize = textSize, fontFamily = BodyFont),
            cursorBrush = SolidColor(p.accent),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) PText(s.newTodoHint, size = textSize, color = p.dim)
                    inner()
                }
            },
        )
        if (text.isNotBlank()) {
            PText(
                s.ok,
                Modifier.clickable { submit() }.padding(start = 8.dp),
                size = textSize,
                color = p.accent,
            )
        }
    }
}

/** Una fila "[ ] texto" / "[x] texto". Los hechos se ven tenues. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodoRow(
    todo: Todo,
    onToggle: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    textSize: TextUnit = 26.sp,
    maxLines: Int = 2,
) {
    val p = LocalPalette.current
    PText(
        (if (todo.isDone) "[x] " else "[ ] ") + todo.text,
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onToggle, onLongClick = onLongPress)
            .padding(vertical = 6.dp),
        size = textSize,
        color = if (todo.isDone) p.dim else p.fg,
        maxLines = maxLines,
    )
}
