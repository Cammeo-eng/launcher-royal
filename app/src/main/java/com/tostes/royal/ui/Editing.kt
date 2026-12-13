package com.tostes.royal.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tostes.royal.LauncherState
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.glass

/** Guarda onde cada ícone está e qual está sendo arrastado. */
class DragState {
    val bounds = mutableStateMapOf<String, Rect>()
    var dragging by mutableStateOf<String?>(null)
    var pointer by mutableStateOf(Offset.Zero)
    var grab by mutableStateOf(Offset.Zero)

    /** Item sob o centro do ícone arrastado (soltar aqui cria/entra na pasta). */
    var mergeTarget by mutableStateOf<String?>(null)

    fun offsetFor(key: String): Offset {
        if (dragging != key) return Offset.Zero
        val b = bounds[key] ?: return Offset.Zero
        return pointer - b.center - grab
    }
}

/** Tremidinha do modo edição, como no iPad. Cada ícone com um ritmo levemente diferente. */
fun Modifier.wiggle(enabled: Boolean, seed: Int): Modifier = composed {
    if (!enabled) return@composed this
    val t = rememberInfiniteTransition(label = "wiggle")
    val angle by t.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(120 + (seed % 4) * 14), RepeatMode.Reverse),
        label = "angle",
    )
    this.graphicsLayer { rotationZ = angle }
}

/**
 * Torna um item arrastável no modo edição. Ao passar por cima de outro item,
 * chama onMove para trocar de lugar na hora (a grade se reorganiza sozinha).
 */
fun Modifier.reorderable(
    key: String,
    drag: DragState,
    enabled: Boolean,
    onDrop: ((from: String, to: String) -> Unit)? = null,
    onMove: (from: String, to: String) -> Unit,
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    var m = this.onGloballyPositioned { drag.bounds[key] = it.boundsInRoot() }
    if (enabled) {
        val offset = drag.offsetFor(key)
        val lifted = drag.dragging == key
        val hovered = drag.mergeTarget == key && !lifted
        m = m
            .zIndex(if (lifted) 10f else 0f)
            .graphicsLayer {
                translationX = offset.x
                translationY = offset.y
                scaleX = if (lifted) 1.12f else if (hovered) 1.18f else 1f
                scaleY = if (lifted) 1.12f else if (hovered) 1.18f else 1f
                alpha = if (lifted) 0.92f else 1f
            }
            .pointerInput(key) {
                detectDragGestures(
                    onDragStart = { start ->
                        val b = drag.bounds[key]
                        if (b != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            drag.dragging = key
                            drag.pointer = b.topLeft + start
                            drag.grab = drag.pointer - b.center
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        drag.pointer += amount
                        val hit = drag.bounds.entries.firstOrNull { (k, r) -> k != key && r.contains(drag.pointer) }
                        if (hit == null) {
                            drag.mergeTarget = null
                        } else {
                            val r = hit.value
                            val inner = Rect(
                                r.left + r.width * 0.28f,
                                r.top + r.height * 0.22f,
                                r.right - r.width * 0.28f,
                                r.bottom - r.height * 0.34f,
                            )
                            if (onDrop != null && inner.contains(drag.pointer)) {
                                // Centro do ícone: preparar para virar pasta
                                if (drag.mergeTarget != hit.key) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                drag.mergeTarget = hit.key
                            } else {
                                drag.mergeTarget = null
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMove(key, hit.key)
                            }
                        }
                    },
                    onDragEnd = {
                        val t = drag.mergeTarget
                        drag.mergeTarget = null
                        drag.dragging = null
                        if (t != null && onDrop != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDrop(key, t)
                        }
                    },
                    onDragCancel = {
                        drag.mergeTarget = null
                        drag.dragging = null
                    },
                )
            }
    }
    m
}

/** Barra flutuante do modo edição. */
@Composable
fun EditBar(state: LauncherState, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    Row(
        modifier
            .glass(RoundedCornerShape(26.dp), fill = Royal.NavyDeep.copy(alpha = 0.9f))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditBarButton("Adicionar apps", false) { state.openDrawer() }
        EditBarButton("Widgets", false) { state.widgetPickerOpen = true }
        EditBarButton("Personalizar", false) { state.editOpen = true }
        Box(
            Modifier
                .background(accent, RoundedCornerShape(20.dp))
                .clickable { state.editing = false }
                .padding(horizontal = 22.dp, vertical = 10.dp),
        ) {
            Text("Concluir", style = Royal.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Royal.Navy))
        }
    }
}

@Composable
private fun EditBarButton(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(text, style = Royal.body.copy(fontSize = 14.sp, color = if (selected) LocalAccent.current else Royal.Ivory))
    }
}
