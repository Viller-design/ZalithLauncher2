package com.movtery.zalithlauncher.ui.vidro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.TitledNavKey

/** Faixa de título das telas que não são o início */
@Composable
fun PageHeader(key: TitledNavKey?) {
    val title = when (key) {
        is NestedNavKey.Download -> "Baixar"
        is NestedNavKey.Settings -> "Ajustes"
        is NestedNavKey.AccountManager -> "Contas"
        is NestedNavKey.VersionSettings -> "Versão"
        is NormalNavKey.VersionsManager -> "Versões"
        is NormalNavKey.Multiplayer -> "Online"
        NormalNavKey.HazeMusic -> "Músicas"
        NormalNavKey.HazeLiveTab -> "Live"
        NormalNavKey.HazeSkins -> "Skins · NameMC"
        NormalNavKey.HazeWeb -> "Web"
        NormalNavKey.HazeExtra -> "Extra Haze"
        NormalNavKey.HazeAi -> "IA Haze"
        else -> "Haze"
    }
    val accent = vidroAccent()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 6.dp)
            .background(
                Brush.horizontalGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent)),
                CutCornerShape(topEnd = 18.dp, bottomStart = 18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(4.dp).height(18.dp).background(accent))
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic
        )
    }
}

/** Cartões com cantos cortados nas telas internas */
@Composable
fun HazeShapes(cut: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shapes = if (cut) Shapes(
        extraSmall = CutCornerShape(4.dp),
        small = CutCornerShape(6.dp),
        medium = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
        large = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp),
        extraLarge = CutCornerShape(topStart = 24.dp, bottomEnd = 24.dp)
    ) else MaterialTheme.shapes
    MaterialTheme(shapes = shapes) {
        Box(modifier) { content() }
    }
}
