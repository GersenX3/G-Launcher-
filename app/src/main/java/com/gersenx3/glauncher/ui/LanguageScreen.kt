package com.gersenx3.glauncher.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gersenx3.glauncher.LauncherViewModel
import com.gersenx3.glauncher.i18n.Lang
import java.util.Locale

/**
 * Pantalla de bienvenida que aparece SOLO la primera vez que se abre el launcher.
 * Los textos van en todos los idiomas a la vez porque todavía no sabemos cuál lees.
 * Después se puede cambiar en Ajustes > IDIOMA.
 */
@Composable
fun LanguageScreen(vm: LauncherViewModel) {
    val p = LocalPalette.current
    // El idioma del teléfono va primero en la lista y marcado con ">".
    val phoneLang = Lang.fromCode(Locale.getDefault().language) ?: Lang.EN
    val options = listOf(phoneLang) + Lang.entries.filter { it != phoneLang }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        PText("G-LAUNCHER", size = 32.sp, font = DisplayFont, color = p.accent)
        Spacer(Modifier.height(24.dp))
        PText("Elige tu idioma", size = 26.sp)
        PText("Choose your language", size = 26.sp, color = p.dim)
        Spacer(Modifier.height(24.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .border(2.dp, p.dim)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            options.forEach { lang ->
                PText(
                    (if (lang == phoneLang) "> " else "  ") + lang.nativeName,
                    Modifier
                        .fillMaxWidth()
                        .clickable { vm.chooseLanguage(lang) }
                        .padding(vertical = 12.dp),
                    size = 32.sp,
                    color = if (lang == phoneLang) p.accent else p.fg,
                )
            }
        }
    }
}
