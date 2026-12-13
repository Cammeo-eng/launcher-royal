package com.tostes.royal.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.tostes.royal.CurtainEasing
import com.tostes.royal.LauncherState
import com.tostes.royal.LocalAccent
import com.tostes.royal.NotificationService
import com.tostes.royal.Royal
import com.tostes.royal.rememberBattery
import com.tostes.royal.rememberNow
import kotlinx.coroutines.delay
import java.util.Calendar

private fun <T> curtain(ms: Int) = tween<T>(ms, easing = CurtainEasing)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherRoot(state: LauncherState) {
    val accent = Color(state.accent)
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val base = if (state.blackBackground) Royal.Black else Royal.Navy
    val haptics = LocalHapticFeedback.current
    val notifications by NotificationService.items.collectAsState()
    val badges = notifications.map { it.packageName }.toSet()
    val now by rememberNow()
    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val phase = phaseFor(hour)
    val (_, charging) = rememberBattery()

    // Relógio de salão: na tomada, na tela inicial e sem toques por 1 minuto.
    LaunchedEffect(charging) {
        while (charging) {
            delay(5_000L)
            val idle = System.currentTimeMillis() - state.lastTouch
            val busy = state.drawerOpen || state.notificationsOpen || state.dayPanelOpen || state.editOpen ||
                state.editing || state.spotlightOpen || state.edgeOpen
            if (idle > 60_000L && !busy && !state.salonOpen) state.enterSalon()
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            surface = Royal.NavyTile,
            surfaceContainer = Royal.NavyTile,
            onSurface = Royal.Ivory,
            background = base,
        ),
    ) {
        CompositionLocalProvider(LocalAccent provides accent) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(base)
                    // Qualquer toque conta como "em uso" (só observa, não interfere).
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                state.lastTouch = System.currentTimeMillis()
                            }
                        }
                    },
            ) {
                RoyalBackground(base, accent, landscape, phase)

                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .launcherGestures(
                            enabled = { !state.editing },
                            onSwipeUp = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                state.openDrawer()
                            },
                            onSwipeDown = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                state.notificationsOpen = true
                            },
                            onEdgeRight = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                state.dayPanelOpen = true
                            },
                            onEdgeLeft = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                state.edgeOpen = true
                            },
                            onPinch = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                state.editing = true
                            },
                            onDoubleTap = { if (!state.editing) state.lockScreen() },
                            onLongPress = {
                                // Segurar o fundo (não um ícone) entra no modo edição
                                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                    if (System.currentTimeMillis() - state.lastIconLongPress > 700) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        state.editing = true
                                    }
                                }, 120)
                            },
                        ),
                ) {
                    // Ajusta a altura dos widgets ao espaço real da tela.
                    val widgetHeight = if (landscape) {
                        ((maxHeight - 500.dp) / 2).coerceIn(112.dp, 150.dp)
                    } else {
                        140.dp
                    }
                    val roomy = maxHeight >= 1250.dp
                    Crossfade(targetState = landscape, animationSpec = curtain(500), label = "orientation") { isLandscape ->
                        Box(Modifier.fillMaxSize()) {
                            // Páginas: tela inicial e painel de widgets (deslize para o lado)
                            val pager = rememberPagerState(initialPage = state.page) { 2 }
                            LaunchedEffect(pager.currentPage) { state.page = pager.currentPage }
                            LaunchedEffect(state.pageRequest) {
                                if (state.pageRequest >= 0) {
                                    pager.animateScrollToPage(state.pageRequest, animationSpec = curtain(520))
                                    state.pageRequest = -1
                                }
                            }
                            HorizontalPager(
                                state = pager,
                                modifier = Modifier.fillMaxSize(),
                                beyondViewportPageCount = 1,
                                key = { it },
                            ) { page ->
                                if (page == 0) {
                                    if (isLandscape) {
                                        HomeLandscape(state, badges, widgetHeight)
                                    } else {
                                        HomePortrait(state, badges, widgetHeight, roomy)
                                    }
                                } else {
                                    WidgetBoard(state, isLandscape)
                                }
                            }
                            PageDots(
                                current = pager.currentPage,
                                count = 2,
                                accent = accent,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = if (isLandscape) 136.dp else 124.dp),
                            ) { state.pageRequest = it }
                            Dock(
                                state,
                                isLandscape,
                                badges,
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 22.dp),
                            )
                            AnimatedVisibility(
                                visible = state.editing,
                                enter = fadeIn(curtain(400)) + slideInVertically(curtain(400)) { -it },
                                exit = fadeOut(curtain(300)) + slideOutVertically(curtain(300)) { -it },
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = if (isLandscape) 44.dp else 20.dp),
                            ) {
                                EditBar(state)
                            }
                        }
                    }
                }

                // Boletim do dia
                AnimatedVisibility(
                    visible = state.briefingOpen && !state.drawerOpen && !state.notificationsOpen && !state.editOpen,
                    enter = fadeIn(curtain(700)) + scaleIn(curtain(700), initialScale = 0.96f),
                    exit = fadeOut(curtain(450)) + scaleOut(curtain(450), targetScale = 0.98f),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    BriefingCard(state)
                }

                // Todos os apps
                AnimatedVisibility(
                    visible = state.drawerOpen,
                    enter = slideInVertically(curtain(520)) { it / 6 } + fadeIn(curtain(420)),
                    exit = slideOutVertically(curtain(380)) { it / 6 } + fadeOut(curtain(300)),
                ) {
                    if (landscape) {
                        Library(state, badges)
                    } else {
                        Box(Modifier.fillMaxSize()) {
                            RoyalBackground(base, accent, landscape, phase)
                            AppDrawer(state, landscape, badges)
                        }
                    }
                }

                // Notificações
                AnimatedVisibility(
                    visible = state.notificationsOpen,
                    enter = slideInVertically(curtain(520)) { -it / 6 } + fadeIn(curtain(420)),
                    exit = slideOutVertically(curtain(380)) { -it / 6 } + fadeOut(curtain(300)),
                ) {
                    Box(Modifier.fillMaxSize().background(Royal.NavyDeep.copy(alpha = 0.97f))) {
                        NotificationCenter(state, landscape)
                    }
                }

                // Painel do dia
                AnimatedVisibility(
                    visible = state.dayPanelOpen,
                    enter = fadeIn(curtain(400)),
                    exit = fadeOut(curtain(300)),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color(0x66000000))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                state.closeAll()
                            },
                    )
                }
                AnimatedVisibility(
                    visible = state.dayPanelOpen,
                    enter = slideInHorizontally(curtain(520)) { -it },
                    exit = slideOutHorizontally(curtain(380)) { -it },
                ) {
                    DayPanel(state)
                }

                // Menu Edge (borda direita)
                AnimatedVisibility(
                    visible = state.edgeOpen,
                    enter = fadeIn(curtain(300)),
                    exit = fadeOut(curtain(250)),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color(0x40000000))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { state.closeAll() },
                    )
                }
                AnimatedVisibility(
                    visible = state.edgeOpen,
                    enter = slideInHorizontally(curtain(480)) { it } + fadeIn(curtain(300)),
                    exit = slideOutHorizontally(curtain(320)) { it } + fadeOut(curtain(250)),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp),
                ) {
                    EdgePanel(state, Modifier.fillMaxHeight(0.86f))
                }

                // Pasta aberta
                AnimatedVisibility(
                    visible = state.openFolderId != null,
                    enter = fadeIn(curtain(280)) + scaleIn(curtain(420), initialScale = 0.9f),
                    exit = fadeOut(curtain(220)) + scaleOut(curtain(260), targetScale = 0.94f),
                ) {
                    FolderOverlay(state, badges)
                }

                // Escolher widget
                AnimatedVisibility(
                    visible = state.widgetPickerOpen,
                    enter = fadeIn(curtain(300)) + slideInVertically(curtain(480)) { it / 8 },
                    exit = fadeOut(curtain(220)) + slideOutVertically(curtain(300)) { it / 8 },
                ) {
                    WidgetPicker(state)
                }

                // Spotlight (modo MacBook)
                AnimatedVisibility(
                    visible = state.spotlightOpen,
                    enter = fadeIn(curtain(260)) + scaleIn(curtain(320), initialScale = 0.97f),
                    exit = fadeOut(curtain(200)) + scaleOut(curtain(200), targetScale = 0.98f),
                ) {
                    Spotlight(state)
                }

                AnimatedVisibility(
                    visible = state.shortcutsHelpOpen,
                    enter = fadeIn(curtain(300)),
                    exit = fadeOut(curtain(200)),
                ) {
                    ShortcutsHelp(state)
                }

                if (state.editOpen) {
                    EditSheet(state, landscape)
                }

                // Indicador de volume / brilho
                AnimatedVisibility(
                    visible = state.hudKind != null,
                    enter = fadeIn(curtain(220)) + scaleIn(curtain(320), initialScale = 0.92f),
                    exit = fadeOut(curtain(380)) + scaleOut(curtain(380), targetScale = 0.96f),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 58.dp),
                ) {
                    LevelHud(state)
                }

                // Luz de velas, das 22h às 5h
                CandleLight(phase == DayPhase.Night && !state.salonOpen)

                // Relógio de salão
                AnimatedVisibility(
                    visible = state.salonOpen,
                    enter = fadeIn(tween(1400)),
                    exit = fadeOut(tween(500)),
                ) {
                    SalonScreen(state)
                }
            }
        }
    }
}

/** Pontinhos de página: o atual é um traço dourado, os outros, pontos marfim. */
@Composable
fun PageDots(current: Int, count: Int, accent: Color, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    androidx.compose.foundation.layout.Row(
        modifier,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            val w by androidx.compose.animation.core.animateDpAsState(if (i == current) 22.dp else 7.dp, curtain(420), label = "dot")
            Box(
                Modifier
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) }
                    .padding(4.dp)
                    .androidxSize(w)
                    .background(if (i == current) accent else Royal.Ivory.copy(alpha = 0.35f), androidx.compose.foundation.shape.RoundedCornerShape(4.dp)),
            )
        }
    }
}

private fun Modifier.androidxSize(w: androidx.compose.ui.unit.Dp) =
    this.then(Modifier.height(7.dp).width(w))
