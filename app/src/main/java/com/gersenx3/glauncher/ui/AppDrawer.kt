package com.gersenx3.glauncher.ui

import com.gersenx3.glauncher.i18n.LocalStrings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gersenx3.glauncher.LauncherViewModel
import com.gersenx3.glauncher.data.AppEntry
import com.gersenx3.glauncher.data.AppRepository
import com.gersenx3.glauncher.data.normalize

/**
 * Lista A-Z de todas las apps con un buscador arriba.
 * - Tocar una app la abre.
 * - Mantenerla presionada abre un menú: inicio, ocultar, info, desinstalar.
 * - En el teclado, "Ir" abre la primera coincidencia.
 */
@Composable
fun AppDrawer(vm: LauncherViewModel) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }

    // Filtramos sin acentos: "camara" encuentra "Cámara"
    val visible = remember(vm.apps, vm.hidden, query) {
        val q = normalize(query.trim())
        vm.apps.filter { it.key !in vm.hidden && (q.isEmpty() || q in it.searchLabel) }
    }

    // Abrimos el teclado al entrar, para buscar directo
    LaunchedEffect(Unit) {
        try { focus.requestFocus() } catch (_: IllegalStateException) { }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        ScreenHeader(s.appsCount(visible.size)) { vm.goHome() }

        // ---------- Buscador ----------
        Row(
            Modifier
                .fillMaxWidth()
                .border(2.dp, p.dim)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PText("> ", color = p.accent)
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = p.fg, fontSize = 24.sp, fontFamily = BodyFont),
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    visible.firstOrNull()?.let { AppRepository.launch(context, it) }
                }),
                modifier = Modifier.weight(1f).focusRequester(focus),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) PText(s.searchHint, size = 24.sp, color = p.dim)
                        inner()
                    }
                },
            )
        }

        if (visible.isEmpty()) {
            PText(s.noAppsMatch, Modifier.padding(top = 16.dp), color = p.dim)
        }

        // ---------- Lista ----------
        LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
            items(visible, key = { it.key }) { app -> AppRow(vm, app) }
        }
    }
}

/** Una app de la lista, con su menú de mantener presionado. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(vm: LauncherViewModel, app: AppEntry) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    val isFav = vm.isFavorite(app)

    Box {
        PText(
            // Una estrellita de texto marca las que ya están en el inicio
            (if (isFav) "* " else "") + app.label,
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { AppRepository.launch(context, app) },
                    onLongClick = { menuOpen = true },
                )
                .padding(vertical = 10.dp),
            size = 28.sp,
            maxLines = 1,
        )

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            modifier = Modifier.border(2.dp, p.dim),
        ) {
            MenuItem(if (isFav) s.removeFromHome else s.addToHome) {
                if (!vm.toggleFavorite(app)) toastFull(context)
                menuOpen = false
            }
            MenuItem(s.hide) { vm.hideApp(app); menuOpen = false }
            MenuItem(s.appInfo) { AppRepository.openAppInfo(context, app.packageName); menuOpen = false }
            MenuItem(s.uninstall) { AppRepository.uninstall(context, app.packageName); menuOpen = false }
        }
    }
}

@Composable
private fun MenuItem(label: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { PText(label, size = 22.sp) }, onClick = onClick)
}
