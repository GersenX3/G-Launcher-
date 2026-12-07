package com.gersenx3.glauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gersenx3.glauncher.HomeLayout
import com.gersenx3.glauncher.LauncherViewModel
import com.gersenx3.glauncher.MAX_FAVORITES
import com.gersenx3.glauncher.TEXT_SCALE_MAX
import com.gersenx3.glauncher.TEXT_SCALE_MIN
import com.gersenx3.glauncher.data.AppRepository
import com.gersenx3.glauncher.data.Widget
import com.gersenx3.glauncher.i18n.Lang
import com.gersenx3.glauncher.i18n.LocalStrings
import com.gersenx3.glauncher.widgets.ScreenTime
import kotlin.math.roundToInt

/**
 * Ajustes en una sola lista larga, dividida en secciones:
 * idioma, tema, pantalla, tamaño del texto, diseño, widgets, apps del inicio,
 * apps ocultas, buscadores, permisos y sistema.
 */
@Composable
fun SettingsScreen(vm: LauncherViewModel) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val context = LocalContext.current
    // Versión instalada (la pone GitHub Actions en cada compilación)
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "?"
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        ScreenHeader(s.settings) { vm.goHome() }

        LazyColumn(Modifier.fillMaxSize()) {

            // ---------- Idioma ----------
            item { SectionTitle(s.sectionLanguage) }
            Lang.entries.forEach { lang ->
                item(key = "lang_${lang.code}") {
                    val active = lang == vm.language
                    PText(
                        (if (active) "> " else "  ") + lang.nativeName,
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.chooseLanguage(lang) }
                            .padding(vertical = 8.dp),
                        color = if (active) p.accent else p.fg,
                    )
                }
            }

            // ---------- Tema ----------
            item { SectionTitle(s.sectionTheme) }
            Palettes.forEach { palette ->
                item(key = "pal_${palette.id}") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.applyPalette(palette) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Muestrita del tema: cuadro con su fondo y su color de texto
                        Box(
                            Modifier
                                .size(28.dp)
                                .background(palette.bg)
                                .border(3.dp, palette.fg)
                        )
                        PText(
                            (if (palette.id == p.id) "  > " else "    ") + s.paletteName(palette.id),
                            color = if (palette.id == p.id) p.accent else p.fg,
                        )
                    }
                }
            }

            // ---------- Pantalla ----------
            item { SectionTitle(s.sectionDisplay) }
            item { CheckRow(s.clock24h, vm.use24h) { vm.toggle24h() } }
            item { CheckRow(s.hideStatusBar, vm.hideStatusBar) { vm.toggleStatusBar() } }

            // ---------- Tamaño del texto ----------
            item { SectionTitle(s.sectionTextSize) }
            item { TextSizeSlider(vm) }

            // ---------- Diseño del recuadro ----------
            item { SectionTitle(s.sectionLayout) }
            HomeLayout.entries.forEach { layout ->
                item(key = "layout_${layout.name}") {
                    val active = layout == vm.homeLayout
                    PText(
                        (if (active) "> " else "  ") + s.layoutName(layout),
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.chooseHomeLayout(layout) }
                            .padding(vertical = 8.dp),
                        color = if (active) p.accent else p.fg,
                    )
                }
            }
            item { PText(s.layoutHint, size = 18.sp, color = p.dim) }

            // ---------- Widgets ----------
            item { SectionTitle(s.sectionHomeBox) }
            Widget.entries.forEach { w ->
                item(key = "w_${w.name}") {
                    CheckRow(s.widgetName(w), w in vm.enabledWidgets) { vm.toggleWidget(w) }
                }
            }

            // ---------- Apps del inicio ----------
            item { SectionTitle(s.sectionHomeApps(vm.favorites.size, MAX_FAVORITES)) }
            val favs = vm.favoriteApps
            if (favs.isEmpty()) {
                item { PText(s.noFavorites, size = 20.sp, color = p.dim) }
            }
            favs.forEachIndexed { index, app ->
                item(key = "fav_${app.key}") {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PText(app.label, Modifier.weight(1f), maxLines = 1)
                        // Flechas para reordenar y una X para quitar
                        PText(
                            "^",
                            Modifier.clickable(enabled = index > 0) { vm.moveFavorite(app.key, -1) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            color = if (index > 0) p.fg else p.dim,
                        )
                        PText(
                            "v",
                            Modifier.clickable(enabled = index < favs.lastIndex) { vm.moveFavorite(app.key, +1) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            color = if (index < favs.lastIndex) p.fg else p.dim,
                        )
                        PText(
                            "x",
                            Modifier.clickable { vm.toggleFavorite(app) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            color = p.accent,
                        )
                    }
                }
            }

            // ---------- Apps ocultas ----------
            item { SectionTitle(s.sectionHiddenApps) }
            val hiddenApps = vm.apps.filter { it.key in vm.hidden }
            if (hiddenApps.isEmpty()) {
                item { PText(s.none, size = 20.sp, color = p.dim) }
            }
            hiddenApps.forEach { app ->
                item(key = "hid_${app.key}") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.unhideApp(app.key) }
                            .padding(vertical = 8.dp),
                    ) {
                        PText(app.label, Modifier.weight(1f), maxLines = 1)
                        PText(s.show, color = p.accent)
                    }
                }
            }

            // ---------- Buscadores del cajón ----------
            item { SectionTitle(s.sectionSearch) }
            item { PText(s.searchSettingsHint, Modifier.padding(bottom = 4.dp), size = 18.sp, color = p.dim) }
            vm.searchProviders.forEach { provider ->
                item(key = "search_${provider.id}") {
                    CheckRow(provider.label, provider.id !in vm.disabledSearch) {
                        vm.toggleSearchProvider(provider.id)
                    }
                }
            }

            // ---------- Permisos ----------
            item { SectionTitle(s.sectionPermissions) }
            item {
                PermissionRow(s.usageAccess, vm.hasUsageAccess) {
                    AppRepository.safeStart(context, ScreenTime.settingsIntent())
                }
            }
            item {
                PermissionRow(s.calendarAndActivity, vm.hasCalendarPermission && vm.hasStepsPermission) {
                    AppRepository.openAppInfo(context, context.packageName)
                }
            }

            // ---------- Sistema ----------
            item { SectionTitle(s.sectionSystem) }
            item { RetroButton(s.chooseHomeApp) { AppRepository.openHomeSettings(context) } }
            item {
                PText(
                    s.about(version),
                    Modifier.padding(top = 24.dp, bottom = 32.dp),
                    size = 18.sp,
                    color = p.dim,
                )
            }
        }
    }
}

/** Muestra si un permiso está activo; tocarlo abre la pantalla del sistema para cambiarlo. */
@Composable
private fun PermissionRow(label: String, granted: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        PText(label, Modifier.weight(1f), size = 22.sp)
        PText(if (granted) s.ok else s.activate, size = 22.sp, color = if (granted) p.dim else p.accent)
    }
}

/**
 * Barra para el tamaño del texto (70 % a 150 %, de 5 en 5).
 * Mientras se arrastra, todo el launcher cambia en vivo; al soltar se guarda.
 * Tocar el porcentaje lo regresa a 100 %.
 */
@Composable
private fun TextSizeSlider(vm: LauncherViewModel) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val percent = (vm.textScale * 100).roundToInt()

    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PText(s.textPreview, Modifier.weight(1f), maxLines = 1)
            PText(
                "$percent%",
                Modifier
                    .clickable { vm.changeTextScale(1f, save = true) }
                    .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                color = if (percent == 100) p.dim else p.accent,
            )
        }
        Slider(
            value = vm.textScale,
            onValueChange = { vm.changeTextScale(it, save = false) },
            onValueChangeFinished = { vm.changeTextScale(vm.textScale, save = true) },
            valueRange = TEXT_SCALE_MIN..TEXT_SCALE_MAX,
            // (150 - 70) / 5 = 16 saltos -> 15 pasos intermedios
            steps = ((TEXT_SCALE_MAX - TEXT_SCALE_MIN) * 100 / 5).roundToInt() - 1,
            colors = SliderDefaults.colors(
                thumbColor = p.accent,
                activeTrackColor = p.fg,
                inactiveTrackColor = p.dim,
                activeTickColor = p.bg,
                inactiveTickColor = p.bg,
            ),
        )
    }
}
