package com.tostes.royal.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Gestos da tela inicial:
 *  ↑ deslizar para cima: todos os apps
 *  ↓ deslizar para baixo: notificações
 *  → a partir da borda esquerda: painel do dia
 *  ← a partir da borda direita: menu Edge (ferramentas)
 *  segurar num espaço vazio: modo edição
 *  pinça: personalizar
 *  toque duplo: bloquear
 */
fun Modifier.launcherGestures(
    enabled: () -> Boolean = { true },
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onEdgeRight: () -> Unit,
    onEdgeLeft: () -> Unit,
    onPinch: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
): Modifier = this
    .pointerInput(Unit) {
        val threshold = 90.dp.toPx()
        val edge = 36.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val start = down.position
            var total = Offset.Zero
            var totalRaw = Offset.Zero
            var startDistance = -1f
            var multi = false
            var pinched = false
            while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) break
                if (pressed.size >= 2) {
                    multi = true
                    val d = (pressed[0].position - pressed[1].position).getDistance()
                    if (startDistance < 0f) {
                        startDistance = d
                    } else if (!pinched && d < startDistance * 0.7f && enabled()) {
                        pinched = true
                        onPinch()
                    }
                } else if (!multi) {
                    total += pressed[0].positionChange()
                    // Mesmo que a página deslize, o gesto da borda continua valendo.
                    totalRaw += pressed[0].positionChangeIgnoreConsumed()
                }
            }
            if (!multi && enabled()) {
                val dx = total.x
                val dy = total.y
                val rawX = totalRaw.x
                if (start.x < edge && rawX > threshold && abs(totalRaw.y) < abs(rawX)) {
                    onEdgeRight()
                } else if (start.x > size.width - edge && rawX < -threshold && abs(totalRaw.y) < abs(rawX)) {
                    onEdgeLeft()
                } else if (abs(dy) > abs(dx) * 1.3f) {
                    if (dy < -threshold) onSwipeUp() else if (dy > threshold) onSwipeDown()
                }
            }
        }
    }
    .pointerInput(Unit) {
        detectTapGestures(onDoubleTap = { onDoubleTap() }, onLongPress = { onLongPress() })
    }
