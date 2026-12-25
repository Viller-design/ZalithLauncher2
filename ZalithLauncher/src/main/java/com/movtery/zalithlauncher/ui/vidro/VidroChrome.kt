/*
 * Vidro Launcher - versão modificada não oficial do Zalith Launcher 2
 * GPL-3.0
 */
package com.movtery.zalithlauncher.ui.vidro

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.movtery.zalithlauncher.setting.VidroSettings

/**
 * Tema escuro do Vidro Launcher para o app inteiro: fundos azul-grafite neutros
 * e a cor de destaque apenas nos detalhes, para a tela não ficar toda tingida.
 */
fun vidroColorScheme(accent: Color): ColorScheme =
    dynamicColorScheme(primary = accent, isDark = true, style = PaletteStyle.TonalSpot).copy(
        primary = accent,
        onPrimary = Color(0xFF07090D),
        secondaryContainer = Color(0xFF232B3D),
        onSecondaryContainer = Color.White,
        background = Color(0xFF0A0C12),
        onBackground = Color(0xFFE8ECF5),
        surface = Color(0xFF0E1119),
        onSurface = Color(0xFFE8ECF5),
        surfaceVariant = Color(0xFF1D2230),
        onSurfaceVariant = Color(0xFFB9C0D0),
        surfaceContainerLowest = Color(0xFF07090D),
        surfaceContainerLow = Color(0xFF0E1119),
        surfaceContainer = Color(0xFF0C0F16),
        surfaceContainerHigh = Color(0xFF151A26),
        surfaceContainerHighest = Color(0xFF1D2331),
        surfaceBright = Color(0xFF171C29),
        surfaceDim = Color(0xFF090B10),
        outline = Color(0xFF4A5266),
        outlineVariant = Color(0xFF2A3040)
    )

/** Borda dos cartões de todas as telas */
@Composable
fun vidroCardBorder(): BorderStroke = BorderStroke(
    1.dp,
    Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (VidroSettings.liquidGlass.state) 0.45f else 0.10f),
            Color.White.copy(alpha = 0.03f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
        )
    )
)

/** Item dos menus laterais das Configurações, Downloads e Versão: ícone e nome na mesma linha */
@Composable
fun VidroRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .width(164.dp)
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceBright.copy(alpha = 0.55f)
            )
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.08f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { icon() }
        Box(Modifier.weight(1f)) { label() }
    }
}

/** Item da barra lateral principal */
@Composable
fun SideBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(16.dp)
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .width(64.dp)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon()
        label()
    }
}
