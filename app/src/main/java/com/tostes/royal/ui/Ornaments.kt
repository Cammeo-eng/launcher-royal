package com.tostes.royal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tostes.royal.LineIcon
import com.tostes.royal.Royal

const val CROWN = "M4 17l1.6-8.5 4.2 4.3L12 5.5l2.2 7.3 4.2-4.3L20 17zM4.5 19.5h15"

/** Brasão pessoal: monograma com coroa fina, dentro de um anel duplo, como selo de cera. */
@Composable
fun Crest(letter: String, accent: Color, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val letterSp = with(density) { (size * 0.40f).toSp() }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            drawCircle(accent, radius = r - 0.6.dp.toPx(), style = Stroke(1.dp.toPx()))
            drawCircle(accent.copy(alpha = 0.4f), radius = r - 3.5.dp.toPx(), style = Stroke(0.6.dp.toPx()))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = (-1).dp),
        ) {
            LineIcon(CROWN, accent, size * 0.26f, strokeWidth = 1.5f)
            Text(
                letter,
                style = TextStyle(
                    fontFamily = Royal.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = letterSp,
                    lineHeight = letterSp,
                    color = accent,
                ),
                modifier = Modifier.offset(y = (-3).dp),
            )
        }
    }
}

/** "Selo de cera": bolinha de notificação com anel escuro e brilho no centro. */
@Composable
fun WaxSeal(accent: Color, size: Dp = 13.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f
        drawCircle(Royal.Navy, radius = r)
        drawCircle(accent, radius = r - 2.dp.toPx())
        drawCircle(Color.White.copy(alpha = 0.35f), radius = (r - 2.dp.toPx()) * 0.35f, center = center.copy(x = center.x - r * 0.2f, y = center.y - r * 0.2f))
    }
}

/** Divisória com um losango no meio, para separar seções com elegância. */
@Composable
fun Ornament(accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val y = size.height / 2f
        val mid = size.width / 2f
        val line = accent.copy(alpha = 0.35f)
        drawLine(line, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(mid - 10.dp.toPx(), y), strokeWidth = 0.8.dp.toPx())
        drawLine(line, androidx.compose.ui.geometry.Offset(mid + 10.dp.toPx(), y), androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
        val d = 3.5.dp.toPx()
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(mid, y - d); lineTo(mid + d, y); lineTo(mid, y + d); lineTo(mid - d, y); close()
        }
        drawPath(path, accent.copy(alpha = 0.7f))
    }
}
