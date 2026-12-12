package com.tostes.royal.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tostes.royal.Royal

/** Momento do dia, para o fundo e o modo "luz de velas". */
enum class DayPhase { Dawn, Day, Dusk, Evening, Night }

fun phaseFor(hour: Int): DayPhase = when (hour) {
    in 5..9 -> DayPhase.Dawn
    in 10..16 -> DayPhase.Day
    in 17..18 -> DayPhase.Dusk
    in 19..21 -> DayPhase.Evening
    else -> DayPhase.Night
}

/**
 * Fundo: marinho (ou preto) com textura de linhas bem sutil e o "T" como marca d'água.
 * Acompanha o dia: brilho dourado de manhã, rosado no fim da tarde, mais fundo à noite.
 */
@Composable
fun RoyalBackground(base: Color, accent: Color, landscape: Boolean, phase: DayPhase = DayPhase.Day) {
    val dawn by animateFloatAsState(if (phase == DayPhase.Dawn) 1f else 0f, tween(4000), label = "dawn")
    val dusk by animateFloatAsState(if (phase == DayPhase.Dusk) 1f else 0f, tween(4000), label = "dusk")
    val night by animateFloatAsState(if (phase == DayPhase.Night) 1f else 0f, tween(4000), label = "night")

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(base)
            val step = 22.dp.toPx()
            val line = accent.copy(alpha = 0.035f)
            val w = size.width
            val h = size.height
            var x = -h
            while (x < w + h) {
                drawLine(line, Offset(x, 0f), Offset(x + h, h), strokeWidth = 1f)
                drawLine(line, Offset(x + h, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            val r = 700.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x552B3F68), Color.Transparent), center = Offset(0f, h), radius = r),
                radius = r,
                center = Offset(0f, h),
            )
            // Manhã: luz dourada entrando pelo alto, à direita.
            if (dawn > 0.01f) {
                val rr = maxOf(w, h) * 0.8f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFC9A96E).copy(alpha = 0.13f * dawn), Color.Transparent),
                        center = Offset(w, 0f),
                        radius = rr,
                    ),
                    radius = rr,
                    center = Offset(w, 0f),
                )
            }
            // Fim de tarde: um rosado discreto pela esquerda.
            if (dusk > 0.01f) {
                val rr = maxOf(w, h) * 0.8f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFD99A8C).copy(alpha = 0.09f * dusk), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = rr,
                    ),
                    radius = rr,
                    center = Offset(0f, 0f),
                )
            }
            // Noite: mais fundo.
            if (night > 0.01f) drawRect(Color.Black.copy(alpha = 0.28f * night))
        }
        Text(
            "T",
            style = TextStyle(
                fontFamily = Royal.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (landscape) 700.sp else 820.sp,
                color = accent.copy(alpha = 0.05f),
            ),
            modifier = Modifier
                .align(if (landscape) Alignment.TopEnd else Alignment.CenterEnd)
                .offset(x = 30.dp, y = if (landscape) (-150).dp else 0.dp),
        )
    }
}

/** Luz de velas: depois das 22h, uma camada quente e mais escura por cima de tudo. */
@Composable
fun CandleLight(active: Boolean) {
    val a by animateFloatAsState(if (active) 1f else 0f, tween(3000), label = "candle")
    if (a > 0.01f) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color(0xFFFF9E40).copy(alpha = 0.07f * a))
            drawRect(Color.Black.copy(alpha = 0.12f * a))
        }
    }
}
