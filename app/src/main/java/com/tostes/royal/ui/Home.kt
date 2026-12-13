package com.tostes.royal.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.times
import com.tostes.royal.formatDate
import com.tostes.royal.formatTime
import com.tostes.royal.glass
import com.tostes.royal.greeting
import com.tostes.royal.rememberNow

@Composable
fun Greeting(now: Long) {
    val accent = LocalAccent.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Crest(Config.OWNER_NAME.take(1), accent, 46.dp)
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
fun HomeAppsGrid(
    state: LauncherState,
    badges: Set<String>,
    columns: Int,
    modifier: Modifier = Modifier,
    maxRows: Int = 3,
    iconSize: Dp = 64.dp,
) {
    // Itens da tela inicial: apps e pastas ("folder:id")
    val tokens = state.home.filter { t -> state.folderOf(t) != null || state.appFor(t) != null }.take(columns * maxRows)
    val drag = remember { DragState() }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        tokens.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { token ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        val dragMod = Modifier.reorderable(
                            token,
                            drag,
                            state.editing,
                            onDrop = { from, to -> state.mergeOnHome(from, to) },
                        ) { from, to -> state.moveHome(from, to) }
                        val folder = state.folderOf(token)
                        if (folder != null) {
                            FolderIcon(
                                folder,
                                state,
                                iconSize,
                                hasBadge = folder.apps.any { it in badges },
                                modifier = dragMod,
                                editing = state.editing,
                            )
                        } else {
                            val app = state.appFor(token) ?: return@Box
                            AppIcon(
                                app,
                                state,
                                iconSize,
                                showLabel = true,
                                hasBadge = app.pkg in badges,
                                modifier = dragMod,
                                editing = state.editing,
                                onRemove = { state.removeFromHome(app) },
                            )
                        }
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
    Column(Modifier.fillMaxSize()) {
        MenuBar(state, now)
        Column(Modifier.padding(start = 48.dp, end = 48.dp, top = 22.dp)) {
            Row(Modifier.height(IntrinsicSize.Min)) {
                Column(Modifier.width(560.dp)) {
                    BigClock(now, 100)
                    Spacer(Modifier.height(20.dp))
                    WidgetGrid(state, widgetHeight)
                }
                Spacer(Modifier.width(40.dp))
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    HomeAppsGrid(state, badges, 5, maxRows = 1, iconSize = 60.dp, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        CalendarWidget(state, Modifier.weight(1f), height = widgetHeight * 2 + 16.dp)
                        RemindersWidget(state, Modifier.weight(1f), height = widgetHeight * 2 + 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun HomePortrait(state: LauncherState, badges: Set<String>, widgetHeight: Dp, roomy: Boolean) {
    val now by rememberNow()
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 40.dp, end = 40.dp, top = 28.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Greeting(now)
            StatusIcons()
        }
        Spacer(Modifier.height(16.dp))
        SearchPill(state, Modifier.fillMaxWidth())
        Spacer(Modifier.height(28.dp))
        BigClock(now, if (roomy) 112 else 96)
        Spacer(Modifier.height(22.dp))
        WidgetGrid(state, widgetHeight)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CalendarWidget(state, Modifier.weight(1f), height = 256.dp)
            RemindersWidget(state, Modifier.weight(1f), height = 256.dp, maxItems = 3)
        }
        Spacer(Modifier.height(26.dp))
        HomeAppsGrid(state, badges, 5, maxRows = if (roomy) 2 else 1, iconSize = 60.dp)
    }
}
