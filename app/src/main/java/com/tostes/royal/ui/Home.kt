package com.tostes.royal.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tostes.royal.Config
import com.tostes.royal.Icons
import com.tostes.royal.LauncherState
import com.tostes.royal.LineIcon
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.StatusIcons
import com.tostes.royal.formatDate
import com.tostes.royal.formatTime
import com.tostes.royal.glass
import com.tostes.royal.greeting
import com.tostes.royal.rememberNow

@Composable
fun Greeting(now: Long) {
    val accent = LocalAccent.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(40.dp)
                .border(1.dp, accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                Config.OWNER_NAME.take(1),
                style = TextStyle(fontFamily = Royal.Serif, fontSize = 22.sp, color = accent),
            )
        }
        Text(greeting(now).uppercase(), style = Royal.kicker(accent).copy(fontSize = 12.sp, letterSpacing = 0.22.em))
    }
}

@Composable
fun SearchPill(state: LauncherState, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(44.dp)
            .glass(RoundedCornerShape(22.dp))
            .clickable { state.openDrawer(focus = true) }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LineIcon(Icons.Search, Royal.Ivory, 18.dp)
        Text("Buscar apps ou na web", style = Royal.body.copy(fontSize = 14.sp, color = Royal.IvoryDim))
    }
}

@Composable
fun BigClock(now: Long, size: Int) {
    val accent = LocalAccent.current
    Column {
        Text(
            formatTime(now),
            style = TextStyle(
                fontFamily = Royal.Serif,
                fontWeight = FontWeight.Medium,
                fontSize = size.sp,
                lineHeight = (size * 0.95f).sp,
                letterSpacing = (-0.01).em,
                color = Royal.Ivory,
            ),
        )
        Spacer(Modifier.height(8.dp))
        Text(formatDate(now).uppercase(), style = Royal.kicker(accent).copy(fontSize = 13.sp, letterSpacing = 0.24.em))
    }
}

@Composable
fun HomeAppsGrid(state: LauncherState, badges: Set<String>, columns: Int, modifier: Modifier = Modifier) {
    val apps = state.homeApps()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(26.dp)) {
        apps.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { app ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        AppIcon(app, state, 64.dp, showLabel = true, hasBadge = app.pkg in badges)
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun HomeLandscape(state: LauncherState, badges: Set<String>, widgetHeight: Dp) {
    val now by rememberNow()
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 48.dp, end = 48.dp, top = 28.dp),
    ) {
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.align(Alignment.CenterStart)) { Greeting(now) }
            SearchPill(state, Modifier.align(Alignment.Center).width(420.dp))
            StatusIcons(Modifier.align(Alignment.CenterEnd))
        }
        Spacer(Modifier.height(26.dp))
        Row {
            Column(Modifier.width(560.dp)) {
                BigClock(now, 104)
                Spacer(Modifier.height(22.dp))
                WidgetGrid(state, widgetHeight)
            }
            Spacer(Modifier.width(56.dp))
            HomeAppsGrid(state, badges, 4, Modifier.weight(1f).padding(top = 150.dp))
        }
    }
}

@Composable
fun HomePortrait(state: LauncherState, badges: Set<String>, widgetHeight: Dp) {
    val now by rememberNow()
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 40.dp, end = 40.dp, top = 32.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Greeting(now)
            StatusIcons()
        }
        Spacer(Modifier.height(18.dp))
        SearchPill(state, Modifier.fillMaxWidth())
        Spacer(Modifier.height(40.dp))
        BigClock(now, 120)
        Spacer(Modifier.height(28.dp))
        WidgetGrid(state, widgetHeight)
        Spacer(Modifier.height(40.dp))
        HomeAppsGrid(state, badges, 4)
    }
}
