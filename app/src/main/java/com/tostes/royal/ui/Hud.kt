package com.tostes.royal.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tostes.royal.Icons
import com.tostes.royal.LauncherState
import com.tostes.royal.LineIcon
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.filete
import com.tostes.royal.glass
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

const val MUTED = "M4 9h4l5-4v14l-5-4H4zM17 9l5 6M22 9l-5 6"

/** Indicador de volume/brilho no lugar do do sistema: uma pílula de vidro que enche com mola suave. */
@Composable
fun LevelHud(state: LauncherState) {
    val accent = LocalAccent.current
    val level by animateFloatAsState(
        state.hudLevel,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
        label = "hud",
    )
    LaunchedEffect(state.hudTick) {
        delay(1600)
        state.hudKind = null
    }
    val icon = when {
        state.hudKind == "brilho" -> Icons.Sun
        state.hudLevel <= 0.001f -> MUTED
        else -> Icons.Volume
    }
    Row(
        Modifier
            .width(320.dp)
            .height(56.dp)
            .glass(RoundedCornerShape(28.dp), fill = Color(0xEE0B1220))
            .filete(28.dp, accent.copy(alpha = 0.25f))
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LineIcon(icon, accent, 20.dp)
        Box(
            Modifier
                .weight(1f)
                .height(6.dp)
                .background(Royal.Ivory.copy(alpha = 0.14f), RoundedCornerShape(3.dp)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(level.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), accent)), RoundedCornerShape(3.dp)),
            )
        }
        Text("${(state.hudLevel * 100).roundToInt()}", style = Royal.body.copy(color = Royal.IvoryMuted), modifier = Modifier.width(30.dp))
    }
}
