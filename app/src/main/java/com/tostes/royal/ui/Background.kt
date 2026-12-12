package com.tostes.royal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** Fundo: marinho (ou preto) com textura de linhas bem sutil e o "T" como marca d'água. */
@Composable
fun RoyalBackground(base: Color, accent: Color, landscape: Boolean) {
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
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x552B3F68), Color.Transparent),
                    center = Offset(0f, h),
                    radius = r,
                ),
                radius = r,
                center = Offset(0f, h),
            )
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
