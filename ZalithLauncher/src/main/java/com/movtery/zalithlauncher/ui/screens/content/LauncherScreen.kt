/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.cardgrid.state.rememberCardGridState
import com.movtery.petlib.PetAnimation
import com.movtery.petlib.PetTapReaction
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.account.wardrobe.cape.AccountCapeStore
import com.movtery.zalithlauncher.game.account.wardrobe.skin.AccountSkinStore
import com.movtery.zalithlauncher.game.account.wardrobe.skin.ResolvedAccountSkin
import com.movtery.zalithlauncher.game.account.wardrobe.skin.toArmModel
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.setting.VidroSettings
import com.movtery.zalithlauncher.setting.enums.ActionMenuSide
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.components.PetModelView
import com.movtery.zalithlauncher.ui.components.animated
import com.movtery.zalithlauncher.ui.components.rememberAnimatedContext
import com.movtery.zalithlauncher.ui.guide.GuideKeys
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.screens.content.home.HomeGrid
import com.movtery.zalithlauncher.ui.screens.content.home.server.LocalServerCardQuickPlay
import com.movtery.zalithlauncher.ui.screens.content.home.version.LocalHomeCardLauncher
import com.movtery.zalithlauncher.ui.screens.content.home.version.LocalHomeCardVersionSettings
import com.movtery.zalithlauncher.ui.screens.content.navigateToDownload
import com.movtery.zalithlauncher.ui.vidro.*
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val TAG = "LauncherScreen"

private enum class VidroSide { NONE, MUSIC, CUSTOMIZE }

@Composable
fun LauncherScreen(
    backStackViewModel: ScreenBackStackViewModel,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    onOpenLink: (String) -> Unit,
    startGuideOnce: (GuideKeys.Keys) -> Unit,
) {
    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { isVisible ->
        LaunchedEffect(Unit) { VidroMusic.autoPlayOnce() }

        var side by remember { mutableStateOf(VidroSide.NONE) }
        var burst by remember { mutableIntStateOf(0) }
        var rootOrigin by remember { mutableStateOf(Offset.Zero) }
        var glassButtonCenter by remember { mutableStateOf(Offset.Zero) }

        val accent = vidroAccent()
        val ctx = rememberAnimatedContext(isVisible = isVisible)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootOrigin = it.positionInRoot() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .animated(ctx),
                horizontalArrangement = Arrangement.spacedBy(VidroGap)
            ) {
                // Palco: skin ou cartões, ocupando a altura toda
                GlassPanel(modifier = Modifier.weight(1.35f).fillMaxHeight()) {
                    if (VidroSettings.showCards.state) {
                        CompositionLocalProvider(
                            LocalUriHandler provides object : UriHandler {
                                override fun openUri(uri: String) = onOpenLink(uri)
                            }
                        ) {
                            ContentMenu(
                                modifier = Modifier.fillMaxSize(),
                                isVisible = isVisible,
                                onLaunchGame = { onLaunchGame(it) },
                                onQuickPlayServer = onQuickPlayServer,
                                onOpenVersionSettings = navigateToVersions
                            )
                        }
                    } else {
                        if (VidroSettings.showSkin.state) {
                            PetModelContent(modifier = Modifier.fillMaxSize().padding(top = 56.dp))
                        }
                        if (VidroSettings.showClock.state) {
                            ClockCard(Modifier.align(Alignment.TopStart).padding(10.dp))
                        }
                    }
                }

                // Comandos ou painel aberto
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (side) {
                        VidroSide.MUSIC ->
                            MusicPanel(onClose = { side = VidroSide.NONE }, modifier = Modifier.fillMaxSize())
                        VidroSide.CUSTOMIZE ->
                            CustomizePanel(onClose = { side = VidroSide.NONE }, modifier = Modifier.fillMaxSize())
                        VidroSide.NONE -> Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(VidroGap)
                        ) {
                            GlassPanel(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    backStackViewModel.mainScreen.navigateTo(
                                        screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                                        useClassEquality = true
                                    )
                                }
                            ) {
                                AccountAvatarRow(avatarSize = 36.dp, placeholderSize = 32.dp)
                            }
                            PlayButton(
                                onClick = { onLaunchGame(null) },
                                onVersionClick = navigateToVersions
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockButton("Versões", R.drawable.ic_list_down) {
                                    backStackViewModel.mainScreen.removeAndNavigateTo(
                                        remove = NestedNavKey.VersionSettings::class,
                                        screenKey = NormalNavKey.VersionsManager
                                    )
                                }
                                DockButton("Música", R.drawable.ic_music_note) { side = VidroSide.MUSIC }
                                DockButton("Visual", R.drawable.ic_styler) { side = VidroSide.CUSTOMIZE }
                                DockButton(
                                    text = if (VidroSettings.liquidGlass.state) "Glass ON" else "Glass",
                                    icon = R.drawable.ic_blur_circular_filled,
                                    modifier = Modifier.onGloballyPositioned {
                                        glassButtonCenter = it.positionInRoot() +
                                                Offset(it.size.width / 2f, it.size.height / 2f)
                                    }
                                ) {
                                    VidroSettings.liquidGlass.save(!VidroSettings.liquidGlass.getValue())
                                    burst++
                                }
                            }
                            MiniPlayer(
                                onOpen = { side = VidroSide.MUSIC },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Versão modificada não oficial · baseada no Zalith Launcher 2 (GPL-3.0)",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            LiquidBurst(
                trigger = burst,
                origin = glassButtonCenter - rootOrigin,
                accent = accent,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun DockButton(
    text: String,
    icon: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassPanel(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = vidroAccent(), modifier = Modifier.size(22.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun ClockCard(modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L)
        }
    }
    GlassPanel(modifier = modifier) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(now),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Text(VidroSettings.greeting.state, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PlayButton(
    onClick: () -> Unit,
    onVersionClick: (Version) -> Unit
) {
    val version by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    val accent = vidroAccent()
    val shape = when (VidroSettings.playShape.state) {
        1 -> RoundedCornerShape(50)
        2 -> CutCornerShape(percent = 30)
        else -> CircleShape
    }
    val width = if (VidroSettings.playShape.state == 1) 160.dp else 68.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(68.dp)
                .clip(shape)
                .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.55f))))
                .border(2.dp, Color.White.copy(alpha = 0.7f), shape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_play_arrow_filled),
                contentDescription = stringResource(R.string.main_launch_game),
                tint = Color.Black,
                modifier = Modifier.size(40.dp)
            )
        }
        GlassPanel(onClick = { version?.let(onVersionClick) }) {
            Text(
                text = version?.getVersionName() ?: stringResource(R.string.versions_manage_no_versions),
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ContentMenu(
    isVisible: Boolean,
    onLaunchGame: (Version) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    onOpenVersionSettings: (Version) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = rememberAnimatedContext(isVisible = isVisible)
    val gridState = rememberCardGridState()

    CompositionLocalProvider(
        LocalHomeCardLauncher provides onLaunchGame,
        LocalHomeCardVersionSettings provides onOpenVersionSettings,
        LocalServerCardQuickPlay provides onQuickPlayServer
    ) {
        HomeGrid(
            state = gridState,
            isVisible = isVisible,
            modifier = modifier
                .fillMaxSize()
                .animated(ctx)
        )
    }
}

@Composable
private fun AccountAvatarRow(
    modifier: Modifier = Modifier,
    avatarSize: Dp = 48.dp,
    placeholderSize: Dp = 40.dp,
    textSpacer: Dp = 4.dp,
    refreshKey: Any? = null,
) {
    val account0 by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val account = account0

    Row(
        modifier = modifier.padding(all = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (account != null) {
            PlayerFace(
                modifier = Modifier.padding(horizontal = 4.dp),
                account = account,
                avatarSize = avatarSize,
                refreshKey = refreshKey
            )
        } else {
            Icon(
                modifier = Modifier
                    .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    .size(placeholderSize),
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null
            )
        }

        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(textSpacer)
        ) {
            Text(
                text = account?.username ?: stringResource(R.string.account_add_new_account),
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall
            )
            if (account != null) {
                Text(
                    text = getAccountTypeName(account),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun PetModelContent(
    modifier: Modifier = Modifier,
) {
    val dockedSide = ActionMenuSide.END
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val refreshWardrobe by AccountsManager.refreshWardrobe.collectAsStateWithLifecycle()
    val skinRevision by AccountSkinStore.revision.collectAsStateWithLifecycle()

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // 偏航角符号与停泊侧相反，让模型面向屏幕内容一侧
    val (yaw, lightAzimuth) = remember(dockedSide, isRtl) {
        fun sum(base: Float): Float {
            return ((if (dockedSide == ActionMenuSide.START) base else -base) * (if (isRtl) -1 else 1))
        }
        Math.toRadians(sum(35f).toDouble()).toFloat() to sum(20f)
    }

    var skin by remember { mutableStateOf<ResolvedAccountSkin?>(null) }
    LaunchedEffect(account, skinRevision) {
        skin = withContext(Dispatchers.IO) {
            runCatching { account?.let(AccountSkinStore::currentSkin) }
                .onFailure { Logger.error(TAG, "Failed to resolve the account skin", it) }
                .getOrNull()
        }
    }
    val armModel = skin?.model?.toArmModel()
    var capeBytes by remember { mutableStateOf<ByteArray?>(null) }
    LaunchedEffect(account, refreshWardrobe) {
        capeBytes = withContext(Dispatchers.IO) {
            account?.let {
                runCatching { AccountCapeStore.currentCape(it)?.bytes }
                    .onFailure { Logger.error(TAG, "Failed to resolve the account cape", it) }
                    .getOrNull()
            }
        }
    }

    PetModelView(
        modifier = modifier,
        skin = skin?.bytes,
        cape = capeBytes,
        arm = armModel,
        yaw = yaw,
        lightAzimuth = lightAzimuth,
        animation = PetAnimation.Idle,
        tapReaction = PetTapReaction.Interact,
        dragYaw = false
    )
}
