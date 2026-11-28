package com.gersenx3.glauncher.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.gersenx3.glauncher.R

/**
 * Una paleta de colores retro. Todo el launcher se pinta con estos 4 colores,
 * así cambiar de tema es tan simple como cambiar la paleta activa.
 *
 * @param bg     fondo de la pantalla
 * @param fg     texto principal
 * @param dim    texto secundario, etiquetas y bordes
 * @param accent resaltados (reloj, elementos marcados)
 * @param isLight true si el fondo es claro (para poner íconos oscuros en la barra de estado)
 */
data class Palette(
    val id: String,
    val name: String,
    val bg: Color,
    val fg: Color,
    val dim: Color,
    val accent: Color,
    val isLight: Boolean = false,
)

/** Temas disponibles. El primero es el predeterminado. */
val Palettes = listOf(
    Palette("keypad", "Teclado naranja", Color(0xFF1A0E00), Color(0xFFFFA235), Color(0xFF8A5310), Color(0xFFFFD08A)),
    Palette("monitor", "Monitor verde", Color(0xFF020A02), Color(0xFF33FF66), Color(0xFF1C7A33), Color(0xFFB4FFC4)),
    Palette("watch", "Reloj nocturno", Color(0xFF001014), Color(0xFF3FE0D0), Color(0xFF1D6E68), Color(0xFFB0FFF6)),
    Palette("amber", "Terminal ámbar", Color(0xFF100800), Color(0xFFFFB000), Color(0xFF805800), Color(0xFFFFE08A)),
    Palette("paper", "Papel", Color(0xFFF2EFE6), Color(0xFF1A1A1A), Color(0xFF7A776E), Color(0xFF000000), isLight = true),
    Palette("mono", "Blanco y negro", Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFF777777), Color(0xFFFFFFFF)),
)

/** Busca una paleta por id; si no existe (p. ej. se borró), regresa la predeterminada. */
fun paletteById(id: String): Palette = Palettes.firstOrNull { it.id == id } ?: Palettes.first()

/** Paleta activa, disponible en cualquier composable con LocalPalette.current. */
val LocalPalette = staticCompositionLocalOf { Palettes.first() }

/** Fuente pixel gruesa para el reloj y los títulos (Silkscreen, licencia OFL). */
val DisplayFont = FontFamily(Font(R.font.silkscreen))

/** Fuente de terminal, más legible, para listas y texto normal (VT323, licencia OFL). */
val BodyFont = FontFamily(Font(R.font.vt323))
