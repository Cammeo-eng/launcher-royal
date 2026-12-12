package com.tostes.royal.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.tostes.royal.LauncherState
import com.tostes.royal.LocalAccent
import com.tostes.royal.NotificationService
import com.tostes.royal.Royal

@Composable
fun LauncherRoot(state: LauncherState) {
    val accent = Color(state.accent)
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val base = if (state.blackBackground) Royal.Black else Royal.Navy
    val haptics = LocalHapticFeedback.current
    val notifications by NotificationService.items.collectAsState()
    val badges = notifications.map { it.packageName }.toSet()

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
            Box(Modifier.fillMaxSize().background(base)) {
                RoyalBackground(base, accent, landscape)

                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .launcherGestures(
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
                            onPinch = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                state.editOpen = true
                            },
                            onDoubleTap = { state.lockScreen() },
                        ),
                ) {
                    // Ajusta a altura dos widgets ao espaço real da tela.
                    val widgetHeight = if (landscape) {
                        ((maxHeight - 440.dp) / 2).coerceIn(120.dp, 160.dp)
                    } else {
                        150.dp
                    }
                    Crossfade(targetState = landscape, animationSpec = tween(350), label = "orientation") { isLandscape ->
                        Box(Modifier.fillMaxSize()) {
                            if (isLandscape) {
                                HomeLandscape(state, badges, widgetHeight)
                            } else {
                                HomePortrait(state, badges, widgetHeight)
                            }
                            Dock(
                                state,
                                isLandscape,
                                badges,
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 22.dp),
                            )
                        }
                    }
                }

                // Todos os apps
                AnimatedVisibility(
                    visible = state.drawerOpen,
                    enter = slideInVertically(tween(320)) { it / 5 } + fadeIn(tween(260)),
                    exit = slideOutVertically(tween(260)) { it / 5 } + fadeOut(tween(200)),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        RoyalBackground(base, accent, landscape)
                        AppDrawer(state, landscape, badges)
                    }
                }

                // Notificações
                AnimatedVisibility(
                    visible = state.notificationsOpen,
                    enter = slideInVertically(tween(320)) { -it / 5 } + fadeIn(tween(260)),
                    exit = slideOutVertically(tween(260)) { -it / 5 } + fadeOut(tween(200)),
                ) {
                    Box(Modifier.fillMaxSize().background(Royal.NavyDeep.copy(alpha = 0.97f))) {
                        NotificationCenter(state, landscape)
                    }
                }

                // Painel do dia
                AnimatedVisibility(
                    visible = state.dayPanelOpen,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(200)),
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
                    enter = slideInHorizontally(tween(320)) { -it },
                    exit = slideOutHorizontally(tween(260)) { -it },
                ) {
                    DayPanel(state)
                }

                if (state.editOpen) {
                    EditSheet(state, landscape)
                }
            }
        }
    }
}
