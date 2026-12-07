package com.gersenx3.glauncher

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.gersenx3.glauncher.ui.AppDrawer
import com.gersenx3.glauncher.ui.HabitsScreen
import com.gersenx3.glauncher.i18n.LocalStrings
import com.gersenx3.glauncher.ui.HomeScreen
import com.gersenx3.glauncher.ui.LanguageScreen
import com.gersenx3.glauncher.ui.LocalPalette
import com.gersenx3.glauncher.ui.Palette
import com.gersenx3.glauncher.ui.SettingsScreen
import com.gersenx3.glauncher.ui.TodoScreen

/**
 * Única actividad de la app. Android la abre al presionar el botón de inicio
 * (si G-Launcher es la app de inicio predeterminada).
 */
class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge() // dibujamos detrás de las barras del sistema
        super.onCreate(savedInstanceState)
        setContent { LauncherRoot(vm) }
    }

    override fun onResume() {
        super.onResume()
        vm.isForeground = true
        // Al volver al inicio refrescamos todo: pudo instalarse una app o cambiar un permiso
        vm.refreshApps()
        vm.refreshWidgets()
        vm.steps.start()
    }

    override fun onPause() {
        vm.isForeground = false
        vm.steps.stop()
        super.onPause()
    }

    /** Presionar "Inicio" estando ya en el launcher regresa a la pantalla principal. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) vm.goHome()
    }
}

/** Raíz de la UI: aplica el tema, maneja el botón atrás y elige la pantalla. */
@Composable
private fun LauncherRoot(vm: LauncherViewModel) {
    val palette = vm.palette

    // El botón atrás siempre regresa al inicio; en el inicio no hace nada (un launcher no se "cierra").
    BackHandler { vm.goHome() }
    SystemBars(palette, vm.hideStatusBar)

    // Material3 solo se usa en menús/diálogos; le pasamos nuestra paleta para que combinen.
    val scheme = if (palette.isLight) {
        lightColorScheme(
            surface = palette.bg, surfaceContainer = palette.bg, onSurface = palette.fg,
            primary = palette.accent, background = palette.bg, onBackground = palette.fg,
        )
    } else {
        darkColorScheme(
            surface = palette.bg, surfaceContainer = palette.bg, onSurface = palette.fg,
            primary = palette.accent, background = palette.bg, onBackground = palette.fg,
        )
    }

    MaterialTheme(colorScheme = scheme) {
        // Tamaño del texto: multiplicamos la escala de fuente del sistema por la elegida en Ajustes.
        // Como todos los textos usan "sp", esto agranda/achica TODO el launcher de una vez.
        val density = LocalDensity.current
        val scaledDensity = Density(density.density, density.fontScale * vm.textScale)

        CompositionLocalProvider(
            LocalPalette provides palette,
            LocalStrings provides vm.strings,
            LocalDensity provides scaledDensity,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(palette.bg)
                    .safeDrawingPadding() // respeta barras del sistema, recortes y teclado
            ) {
                // Primera vez que se abre: lo único que se ve es el selector de idioma.
                if (vm.language == null) {
                    LanguageScreen(vm)
                } else when (vm.screen) {
                    Screen.HOME -> HomeScreen(vm)
                    Screen.APPS -> AppDrawer(vm)
                    Screen.HABITS -> HabitsScreen(vm)
                    Screen.TODOS -> TodoScreen(vm)
                    Screen.SETTINGS -> SettingsScreen(vm)
                }
            }
        }
    }
}

/** Oculta/muestra la barra de estado y ajusta el color de sus íconos según el tema. */
@Composable
private fun SystemBars(palette: Palette, hideStatusBar: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as Activity).window
        window.decorView.setBackgroundColor(palette.bg.toArgb())
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = palette.isLight
        controller.isAppearanceLightNavigationBars = palette.isLight
        if (hideStatusBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
            // Deslizar desde arriba la muestra un momento
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }
}
