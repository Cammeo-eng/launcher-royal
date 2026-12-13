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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    editing: Boolean = false,
    onRemove: (() -> Unit)? = null,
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

    val shortcuts = remember(menu) { if (menu) state.shortcutsFor(app) else emptyList() }

    Column(
        modifier = modifier
            .width(size + 34.dp)
            .combinedClickable(
                enabled = !editing,
                interactionSource = interaction,
                indication = null,
                onClick = {
                    val r = bounds?.let {
                        android.graphics.Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt())
                    }
                    state.launch(app, r)
                },
                onLongClick = {
                    state.lastIconLongPress = System.currentTimeMillis()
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
                .onGloballyPositioned { bounds = it.boundsInWindow() }
            .wiggle(editing, app.pkg.hashCode()),
        ) {
            Image(app.icon, contentDescription = app.label, modifier = Modifier.size(size))
            if (hasBadge) {
                WaxSeal(
                    accent,
                    13.dp,
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp),
                )
            }
            if (editing && onRemove != null) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-6).dp, y = (-6).dp)
                        .size(24.dp)
                        .background(Royal.Ivory, CircleShape)
                        .border(1.dp, accent, CircleShape)
                        .clickable { onRemove() }
                        .semantics { contentDescription = "Remover ${app.label}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.width(10.dp).height(2.dp).background(Royal.Navy))
                }
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                shortcuts.forEach { sc ->
                    DropdownMenuItem(
                        text = { Text(sc.shortLabel?.toString() ?: "", style = Royal.body.copy(fontSize = 14.sp)) },
                        leadingIcon = {
                            val ic = remember(sc.id) { state.shortcutIcon(sc) }
                            if (ic != null) Image(ic, null, Modifier.size(22.dp))
                        },
                        onClick = {
                            menu = false
                            state.startShortcut(sc)
                        },
                    )
                }
                if (shortcuts.isNotEmpty()) {
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth().height(1.dp).background(accent.copy(alpha = 0.25f)))
                }
                state.folders.values.firstOrNull { app.pkg in it.apps }?.let { f ->
                    MenuItem("Tirar da pasta") {
                        menu = false
                        state.removeFromFolder(f.id, app.pkg)
                    }
                }
                MenuItem("Editar tela inicial") {
                    menu = false
                    state.editing = true
                }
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
