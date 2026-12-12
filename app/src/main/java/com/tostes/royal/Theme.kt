package com.tostes.royal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

object Royal {
    val Navy = Color(0xFF0E1626)
    val NavyDeep = Color(0xFF0B1220)
    val Black = Color(0xFF0A0A0C)
    val NavyTile = Color(0xFF1B2A44)
    val Ivory = Color(0xFFF3EDE2)
    val IvoryMuted = Color(0xC7F3EDE2)
    val IvoryDim = Color(0xB3F3EDE2)
    val GlassFill = Color(0x12F3EDE2)
    val GlassBorder = Color(0x4DC9A96E)
    val Ink = Color(0xFF3A4458)

    val Serif = FontFamily(
        Font(R.font.cormorant_medium, FontWeight.Medium),
        Font(R.font.cormorant_semibold, FontWeight.SemiBold),
        Font(R.font.cormorant_medium_italic, FontWeight.Medium, FontStyle.Italic),
    )
    val Sans = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
    )

    fun kicker(color: Color) = TextStyle(
        fontFamily = Sans,
        fontSize = 11.sp,
        letterSpacing = 0.2.em,
        color = color,
    )

    val body = TextStyle(fontFamily = Sans, fontSize = 13.sp, color = Ivory)
    val small = TextStyle(fontFamily = Sans, fontSize = 12.sp, color = IvoryDim)
}

val LocalAccent = compositionLocalOf { Color(0xFFC9A96E) }

fun Modifier.glass(shape: Shape, fill: Color = Royal.GlassFill): Modifier =
    this.clip(shape).background(fill).border(1.dp, Royal.GlassBorder, shape)

/** Curva das transições: começa firme e assenta devagar, sem quique (efeito "cortina"). */
val CurtainEasing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** Filete dourado fininho por dentro da borda, como cartão impresso em gráfica antiga. */
fun Modifier.filete(corner: androidx.compose.ui.unit.Dp, color: Color, inset: androidx.compose.ui.unit.Dp = 5.dp): Modifier =
    this.drawWithContent {
        drawContent()
        val i = inset.toPx()
        val r = (corner.toPx() - i).coerceAtLeast(0f)
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(i, i),
            size = androidx.compose.ui.geometry.Size(size.width - 2 * i, size.height - 2 * i),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.8.dp.toPx()),
        )
    }
