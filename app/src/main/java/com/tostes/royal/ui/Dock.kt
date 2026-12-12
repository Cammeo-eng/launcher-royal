package com.tostes.royal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tostes.royal.LauncherState
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.glass

/** A barra de vidro com os apps fixos, os recentes e o botão de todos os apps. */
@Composable
fun Dock(state: LauncherState, landscape: Boolean, badges: Set<String>, modifier: Modifier = Modifier) {
    val iconSize = if (landscape) 56.dp else 52.dp
    val gap = if (landscape) 12.dp else 8.dp
    val fixed = state.dockApps().take(if (landscape) 10 else 8)
    val recents = state.recentApps(if (landscape) 3 else 2)
    val shape = RoundedCornerShape(30.dp)
    val accent = LocalAccent.current

    Row(
        modifier = modifier
            .shadow(28.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .glass(shape, fill = Color(0x8C0E1626))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        fixed.forEach { app ->
            AppIcon(app, state, iconSize, showLabel = false, hasBadge = app.pkg in badges, modifier = Modifier.width(iconSize))
        }
        if (recents.isNotEmpty()) {
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(40.dp)
                    .background(accent.copy(alpha = 0.4f)),
            )
            recents.forEach { app ->
                AppIcon(app, state, iconSize, showLabel = false, hasBadge = app.pkg in badges, modifier = Modifier.width(iconSize))
            }
        }
        AllAppsButton(iconSize, accent) { state.openDrawer() }
    }
}

@Composable
private fun AllAppsButton(size: Dp, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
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

