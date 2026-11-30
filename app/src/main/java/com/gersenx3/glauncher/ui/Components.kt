package com.gersenx3.glauncher.ui

import com.gersenx3.glauncher.i18n.LocalStrings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Piezas visuales reutilizables. No usamos los componentes de Material a propósito:
 * el look retro sale de puro texto, fuentes pixel y la paleta activa.
 */

/** Texto con la fuente y color del tema. Base de casi todo lo que se ve en pantalla. */
@Composable
fun PText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 24.sp,
    color: Color = LocalPalette.current.fg,
    font: FontFamily = BodyFont,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(color = color, fontSize = size, fontFamily = font, textAlign = align),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Botón estilo terminal: "[ TEXTO ]". */
@Composable
fun RetroButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    PText(
        text = "[ $label ]",
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        size = 24.sp,
    )
}

/** Barra superior de las pantallas secundarias: "< INICIO" a la izquierda y el título a la derecha. */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PText(
            "< ${LocalStrings.current.home}",
            Modifier
                .clickable(onClick = onBack)
                .padding(vertical = 8.dp, horizontal = 2.dp),
            size = 22.sp,
            color = p.dim,
        )
        PText(title, size = 18.sp, font = DisplayFont, color = p.accent)
    }
}

/** Título de sección dentro de una lista, p. ej. "-- TEMA --". */
@Composable
fun SectionTitle(text: String) {
    PText(
        "-- $text --",
        Modifier.padding(top = 20.dp, bottom = 6.dp),
        size = 16.sp,
        font = DisplayFont,
        color = LocalPalette.current.dim,
    )
}

/** Fila con casilla de texto: "[x] Etiqueta" o "[ ] Etiqueta". */
@Composable
fun CheckRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    val p = LocalPalette.current
    PText(
        text = (if (checked) "[x] " else "[ ] ") + label,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp),
        color = if (checked) p.fg else p.dim,
    )
}
