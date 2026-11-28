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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gersenx3.glauncher.LauncherViewModel
import com.gersenx3.glauncher.MAX_FAVORITES
import com.gersenx3.glauncher.data.AppRepository
import com.gersenx3.glauncher.data.Widget
import com.gersenx3.glauncher.widgets.NotificationCounterService
import com.gersenx3.glauncher.widgets.ScreenTime

/**
 * Ajustes en una sola lista larga, dividida en secciones:
 * tema, reloj, widgets, apps del inicio, apps ocultas, permisos y sistema.
 */
@Composable
fun SettingsScreen(vm: LauncherViewModel) {
    val p = LocalPalette.current
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        ScreenHeader("AJUSTES") { vm.goHome() }

        LazyColumn(Modifier.fillMaxSize()) {

            // ---------- Tema ----------
            item { SectionTitle("TEMA") }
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
                            (if (palette.id == p.id) "  > " else "    ") + palette.name,
                            color = if (palette.id == p.id) p.accent else p.fg,
                        )
                    }
                }
            }

            // ---------- Pantalla ----------
            item { SectionTitle("PANTALLA") }
            item { CheckRow("Reloj de 24 horas", vm.use24h) { vm.toggle24h() } }
            item { CheckRow("Ocultar barra de estado", vm.hideStatusBar) { vm.toggleStatusBar() } }

            // ---------- Widgets ----------
            item { SectionTitle("RECUADRO DEL INICIO") }
            Widget.entries.forEach { w ->
                item(key = "w_${w.name}") {
                    CheckRow(w.label, w in vm.enabledWidgets) { vm.toggleWidget(w) }
                }
            }

            // ---------- Apps del inicio ----------
            item { SectionTitle("APPS EN INICIO ${vm.favorites.size}/$MAX_FAVORITES") }
            val favs = vm.favoriteApps
            if (favs.isEmpty()) {
                item { PText("Ninguna. Agrégalas desde la lista de apps.", size = 20.sp, color = p.dim) }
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
            item { SectionTitle("APPS OCULTAS") }
            val hiddenApps = vm.apps.filter { it.key in vm.hidden }
            if (hiddenApps.isEmpty()) {
                item { PText("Ninguna.", size = 20.sp, color = p.dim) }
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
                        PText("mostrar", color = p.accent)
                    }
                }
            }

            // ---------- Permisos ----------
            item { SectionTitle("PERMISOS") }
            item {
                PermissionRow("Datos de uso (tiempo de pantalla)", vm.hasUsageAccess) {
                    AppRepository.safeStart(context, ScreenTime.settingsIntent())
                }
            }
            item {
                PermissionRow("Acceso a notificaciones", vm.hasNotificationAccess) {
                    AppRepository.safeStart(context, NotificationCounterService.settingsIntent())
                }
            }
            item {
                PermissionRow("Calendario y actividad física", vm.hasCalendarPermission && vm.hasStepsPermission) {
                    AppRepository.openAppInfo(context, context.packageName)
                }
            }

            // ---------- Sistema ----------
            item { SectionTitle("SISTEMA") }
            item { RetroButton("ELEGIR APP DE INICIO") { AppRepository.openHomeSettings(context) } }
            item {
                PText(
                    "G-Launcher 0.1 · fuentes Silkscreen y VT323 (OFL)",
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
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        PText(label, Modifier.weight(1f), size = 22.sp)
        PText(if (granted) "OK" else "activar >", size = 22.sp, color = if (granted) p.dim else p.accent)
    }
}
