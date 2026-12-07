package com.gersenx3.glauncher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gersenx3.glauncher.LauncherViewModel
import com.gersenx3.glauncher.data.AppEntry
import com.gersenx3.glauncher.data.AppRepository
import com.gersenx3.glauncher.i18n.LocalStrings

/**
 * El nombre de una app, listo para tocar:
 *  - toque corto: abre la app;
 *  - mantener presionado: vibra y abre el menú de opciones (ver [AppMenu]).
 *
 * Lo usan el inicio y el cajón, así las dos listas se comportan igual.
 *
 * @param text lo que se muestra (p. ej. "* WhatsApp" en el cajón para marcar favoritas)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppLabel(
    vm: LauncherViewModel,
    app: AppEntry,
    text: String = app.label,
    size: TextUnit,
    verticalPadding: Dp,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }

    // El Box hace que el menú aparezca pegado a esta app
    Box {
        PText(
            text,
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { AppRepository.launch(context, app) },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                )
                .padding(vertical = verticalPadding),
            size = size,
            maxLines = 1,
        )
        AppMenu(vm, app, expanded = menuOpen, onDismiss = { menuOpen = false })
    }
}

/**
 * Menú de opciones de una app:
 *   poner/quitar del inicio · mover arriba/abajo (si está en el inicio) ·
 *   renombrar · ocultar · info · desinstalar
 * "Renombrar" abre un diálogo propio, por eso este composable también lo maneja.
 */
@Composable
fun AppMenu(vm: LauncherViewModel, app: AppEntry, expanded: Boolean, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val context = LocalContext.current
    var renaming by remember { mutableStateOf(false) }

    val isFav = vm.isFavorite(app)
    val favIndex = vm.favorites.indexOf(app.key)

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.border(2.dp, p.dim),
    ) {
        // Título tenue con el nombre, para saber de qué app es el menú
        PText(app.label, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), size = 18.sp, color = p.dim, maxLines = 1)

        MenuItem(if (isFav) s.removeFromHome else s.addToHome) {
            if (!vm.toggleFavorite(app)) toastFull(context)
            onDismiss()
        }
        // Reordenar solo tiene sentido si ya está en el inicio. El menú se queda abierto
        // para poder moverla varios lugares seguidos.
        if (isFav && favIndex > 0) MenuItem("^ ${s.moveUp}") { vm.moveFavorite(app.key, -1) }
        if (isFav && favIndex < vm.favorites.lastIndex) MenuItem("v ${s.moveDown}") { vm.moveFavorite(app.key, +1) }

        MenuItem(s.rename) { renaming = true; onDismiss() }
        MenuItem(s.hide) { vm.hideApp(app); onDismiss() }
        MenuItem(s.appInfo) { AppRepository.openAppInfo(context, app.packageName); onDismiss() }
        MenuItem(s.uninstall) { AppRepository.uninstall(context, app.packageName); onDismiss() }
    }

    if (renaming) {
        RenameDialog(
            app = app,
            onSave = { vm.renameApp(app, it); renaming = false },
            onDismiss = { renaming = false },
        )
    }
}

@Composable
private fun MenuItem(label: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { PText(label, size = 22.sp) }, onClick = onClick)
}

/**
 * Diálogo para ponerle otro nombre a una app.
 * Guardar vacío (o tocar "nombre original") regresa al nombre real.
 */
@Composable
private fun RenameDialog(app: AppEntry, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    // Empieza con el nombre actual ya seleccionado, para reemplazarlo de un jalón
    var value by remember { mutableStateOf(TextFieldValue(app.label, TextRange(0, app.label.length))) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try { focus.requestFocus() } catch (_: IllegalStateException) { }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { PText(s.renameTitle(app.originalLabel), size = 24.sp) },
        text = {
            Column {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it.copy(text = it.text.take(40)) },
                    singleLine = true,
                    textStyle = TextStyle(color = p.fg, fontSize = 24.sp, fontFamily = BodyFont),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSave(value.text) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, p.dim)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .focusRequester(focus),
                    decorationBox = { inner ->
                        Box {
                            if (value.text.isEmpty()) PText(s.renameHint, size = 24.sp, color = p.dim)
                            inner()
                        }
                    },
                )
                // Atajo para quitar el nombre personalizado
                if (app.isRenamed) {
                    PText(
                        "< ${s.originalName}",
                        Modifier
                            .clickable { onSave("") }
                            .padding(top = 12.dp, bottom = 4.dp),
                        size = 20.sp,
                        color = p.accent,
                    )
                }
            }
        },
        confirmButton = { RetroButton(s.save) { onSave(value.text) } },
        dismissButton = { RetroButton(s.cancel) { onDismiss() } },
        containerColor = p.bg,
    )
}
