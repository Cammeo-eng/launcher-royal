package com.tostes.royal.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tostes.royal.AppEntry
import com.tostes.royal.LauncherState
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.glass
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

private const val MAX_GROWTH = 0.55f // o ícone embaixo do dedo cresce até 55%
private const val REACH = 2.6f // quantos ícones de distância a onda alcança

/** Um espaço da barra: um app ou o botão de todos os apps. */
private sealed class Slot {
    data class App(val app: AppEntry) : Slot()
    object AllApps : Slot()
}

/**
 * A barra de vidro com os apps fixos, os recentes e o botão de todos os apps.
 * Passando o dedo por cima, os ícones crescem em onda, como no Mac.
 * Soltar o dedo em cima de um ícone abre o app.
 */
@Composable
fun Dock(state: LauncherState, landscape: Boolean, badges: Set<String>, modifier: Modifier = Modifier) {
    val iconSize = if (landscape) 72.dp else 62.dp
    val gap = if (landscape) 16.dp else 10.dp
    val fixed = state.dockApps().take(if (landscape) 9 else 7)
    val recents = if (state.editing) emptyList() else state.recentApps(if (landscape) 2 else 1)
    val drag = remember { DragState() }
    val shape = RoundedCornerShape(38.dp)
    val accent = LocalAccent.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val iconPx = with(density) { iconSize.toPx() }
    val slopPx = with(density) { 10.dp.toPx() }

    val slots: List<Slot> = remember(fixed, recents) {
        fixed.map { Slot.App(it) } + recents.map { Slot.App(it) } + Slot.AllApps
    }
    val dividerAfter = fixed.size - 1 // o divisor vem depois do último app fixo

    // Centro de cada espaço, medido sem o efeito (a disposição não muda com a onda).
    val centers = remember { mutableStateMapOf<Int, Float>() }
    var fingerX by remember { mutableStateOf<Float?>(null) }
    var lastHovered by remember { mutableStateOf(-1) }

    fun growthFor(index: Int): Float {
        if (state.editing) return 0f
        val x = fingerX ?: return 0f
        val c = centers[index] ?: return 0f
        val d = abs(x - c)
        val range = iconPx * REACH
        if (d >= range) return 0f
        return MAX_GROWTH * 0.5f * (1f + cos(PI.toFloat() * d / range))
    }

    fun nearest(x: Float): Int {
        var best = -1
        var bestD = Float.MAX_VALUE
        for ((i, c) in centers) {
            val d = abs(x - c)
            if (d < bestD) {
                bestD = d
                best = i
            }
        }
        return if (bestD <= iconPx * 0.75f) best else -1
    }

    fun onFinger(x: Float?) {
        fingerX = x
        val h = if (x == null) -1 else nearest(x)
        if (h != -1 && h != lastHovered) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        lastHovered = h
    }

    // Quanto cada ícone cresce (com mola, para ficar suave).
    val growth = slots.indices.map { i ->
        animateFloatAsState(
            targetValue = growthFor(i),
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
            label = "dock$i",
        ).value
    }
    val extra = growth.map { it * iconPx }

    Box(modifier) {
        // Fundo de vidro separado, para os ícones poderem crescer para fora da barra.
        Box(
            Modifier
                .matchParentSize()
                .shadow(28.dp, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                .glass(shape, fill = Color(0x8C0E1626)),
        )
        Row(
            Modifier
                .pointerInput(slots, state.editing) {
                    if (state.editing) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val startX = down.position.x
                        val startY = down.position.y
                        var sliding = false
                        onFinger(startX)
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (sliding) {
                                    when (val s = slots.getOrNull(nearest(change.position.x))) {
                                        is Slot.App -> state.launch(s.app)
                                        Slot.AllApps -> state.openDrawer()
                                        null -> {}
                                    }
                                    change.consume()
                                }
                                break
                            }
                            val dx = change.position.x - startX
                            val dy = change.position.y - startY
                            if (!sliding && abs(dx) > slopPx && abs(dx) > abs(dy)) sliding = true
                            if (sliding) {
                                // Arrastando de lado: a barra cuida do gesto.
                                change.consume()
                            } else if (abs(dy) > slopPx * 3 && abs(dy) > abs(dx)) {
                                // Deslizar para cima/baixo continua sendo gesto da tela inicial.
                                break
                            }
                            onFinger(change.position.x)
                        }
                        onFinger(null)
                    }
                }
                .pointerInput(Unit) {
                    // Mouse ou caneta passando por cima, sem clicar.
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val c = event.changes.firstOrNull() ?: continue
                            when (event.type) {
                                PointerEventType.Move -> if (!c.pressed) onFinger(c.position.x)
                                PointerEventType.Exit -> onFinger(null)
                                else -> {}
                            }
                        }
                    }
                }
                .padding(horizontal = 28.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.Bottom,
        ) {
            slots.forEachIndexed { i, slot ->
                // Os vizinhos se afastam para abrir espaço para o ícone que cresce.
                val shift = (extra.take(i).sum() - extra.drop(i + 1).sum()) / 2f
                val scale = 1f + growth[i]
                val itemModifier = Modifier
                    .width(iconSize)
                    .onGloballyPositioned { centers[i] = it.positionInParent().x + it.size.width / 2f }
                    .graphicsLayer {
                        translationX = shift
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                when (slot) {
                    is Slot.App -> AppIcon(
                        slot.app,
                        state,
                        iconSize,
                        showLabel = false,
                        hasBadge = slot.app.pkg in badges,
                        modifier = itemModifier.reorderable(slot.app.pkg, drag, state.editing) { from, to -> state.moveDock(from, to) },
                        editing = state.editing,
                        onRemove = { state.removeFromDock(slot.app) },
                    )
                    Slot.AllApps -> Box(itemModifier) { AllAppsButton(iconSize, accent) { state.openDrawer() } }
                }
                if (i == dividerAfter && recents.isNotEmpty()) {
                    val dividerShift = (extra.take(i + 1).sum() - extra.drop(i + 1).sum()) / 2f
                    Box(
                        Modifier
                            .align(Alignment.CenterVertically)
                            .graphicsLayer { translationX = dividerShift }
                            .padding(horizontal = 4.dp)
                            .width(1.dp)
                            .height(44.dp)
                            .background(accent.copy(alpha = 0.4f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun AllAppsButton(size: Dp, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(size * 0.235f)
    Column(
        Modifier
            .size(size)
            .background(Royal.Ivory.copy(alpha = 0.10f), shape)
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Todos os apps" }
            .padding(size * 0.25f),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.weight(1f).background(accent, RoundedCornerShape(3.dp)).fillMaxHeight())
            Box(Modifier.weight(1f).background(Royal.Ivory, RoundedCornerShape(3.dp)).fillMaxHeight())
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.weight(1f).background(Royal.Ivory, RoundedCornerShape(3.dp)).fillMaxHeight())
            Box(Modifier.weight(1f).background(accent, RoundedCornerShape(3.dp)).fillMaxHeight())
        }
    }
}
