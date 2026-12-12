package com.tostes.royal.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import com.tostes.royal.AppEntry
import com.tostes.royal.LauncherState
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal

/** Ícone original do app, com nome opcional, bolinha de notificação e menu ao segurar. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIcon(
    app: AppEntry,
    state: LauncherState,
    size: Dp,
    showLabel: Boolean,
    hasBadge: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var bounds by remember { mutableStateOf<Rect?>(null) }
    var menu by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "press",
    )
    val accent = LocalAccent.current

    Column(
        modifier = modifier
            .width(size + 34.dp)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    val r = bounds?.let {
                        android.graphics.Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt())
                    }
                    state.launch(app, r)
                },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    menu = true
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(size)
                .scale(scale)
                .onGloballyPositioned { bounds = it.boundsInWindow() },
        ) {
            Image(app.icon, contentDescription = app.label, modifier = Modifier.size(size))
            if (hasBadge) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(12.dp)
                        .background(accent, CircleShape)
                        .border(2.dp, Royal.Navy, CircleShape),
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                MenuItem(if (state.isInDock(app)) "Tirar da barra" else "Fixar na barra") {
                    menu = false
                    state.toggleDock(app)
                }
                MenuItem(if (state.isOnHome(app)) "Tirar da tela inicial" else "Pôr na tela inicial") {
                    menu = false
                    state.toggleHome(app)
                }
                MenuItem("Informações do app") {
                    menu = false
                    state.appInfo(app)
                }
                MenuItem("Desinstalar") {
                    menu = false
                    state.uninstall(app)
                }
            }
        }
        if (showLabel) {
            Text(
                app.label,
                style = Royal.body.copy(fontSize = 12.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = Royal.body.copy(fontSize = 14.sp)) },
        onClick = onClick,
    )
}
