package com.gersenx3.glauncher.ui

import com.gersenx3.glauncher.i18n.LocalStrings
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import com.gersenx3.glauncher.data.AppRepository
import com.gersenx3.glauncher.data.SearchProviders
import com.gersenx3.glauncher.data.normalize

/**
 * Lista A-Z de todas las apps con un buscador arriba.
 * - Tocar una app la abre.
 * - Mantenerla presionada abre su menú de opciones (ver AppMenu.kt).
 * - En el teclado, "Ir" abre la primera coincidencia; si no hay ninguna, busca en
 *   el primer buscador encendido (normalmente Google).
 * - Al escribir aparecen botones para buscar ese texto en otros lugares.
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
                    val first = visible.firstOrNull()
                    if (first != null) AppRepository.launch(context, first)
                    else vm.enabledSearchProviders.firstOrNull()?.let { SearchProviders.search(context, it, query) }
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

        // Botones para buscar el texto en Google, Play Store y otras apps
        if (query.isNotBlank()) SearchElsewhere(vm, query)

        if (visible.isEmpty()) {
            PText(s.noAppsMatch, Modifier.padding(top = 16.dp), color = p.dim)
        }

        // ---------- Lista ----------
        LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
            items(visible, key = { it.key }) { app ->
                // Una estrellita de texto marca las que ya están en el inicio
                AppLabel(
                    vm, app,
                    text = (if (vm.isFavorite(app)) "* " else "") + app.label,
                    size = 28.sp,
                    verticalPadding = 10.dp,
                )
            }
        }
    }
}

/**
 * Fila "buscar en: [GOOGLE] [PLAY STORE] [YOUTUBE] ..." que aparece al escribir.
 * Se desliza de lado si no caben. Cuáles aparecen se elige en Ajustes > BUSCAR EN.
 */
@Composable
private fun SearchElsewhere(vm: LauncherViewModel, query: String) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val context = LocalContext.current
    val providers = vm.enabledSearchProviders
    if (providers.isEmpty()) return

    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PText(s.searchIn, size = 20.sp, color = p.dim, maxLines = 1)
        providers.forEach { provider ->
            PText(
                "[${provider.label}]",
                Modifier
                    .clickable { SearchProviders.search(context, provider, query) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                size = 22.sp,
                color = p.accent,
                maxLines = 1,
            )
        }
    }
}
