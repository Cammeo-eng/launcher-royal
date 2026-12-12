package com.tostes.royal.ui

import android.Manifest
import android.content.Intent
import android.provider.CalendarContract
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tostes.royal.AgendaEvent
import com.tostes.royal.AgendaSource
import com.tostes.royal.Config
import com.tostes.royal.Icons
import com.tostes.royal.LauncherState
import com.tostes.royal.LineIcon
import com.tostes.royal.LocalAccent
import com.tostes.royal.NotificationService
import com.tostes.royal.Royal
import com.tostes.royal.Weather
import com.tostes.royal.WeatherSource
import com.tostes.royal.glass
import com.tostes.royal.filete
import com.tostes.royal.quoteOfToday
import kotlinx.coroutines.delay

private val widgetShape = RoundedCornerShape(22.dp)

@Composable
fun WidgetCard(
    height: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    var m = modifier
        .height(height)
        .glass(widgetShape)
        .filete(22.dp, LocalAccent.current.copy(alpha = 0.22f))
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(
        m.padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        content = content,
    )
}

@Composable
fun Kicker(text: String) {
    Text(text.uppercase(), style = Royal.kicker(LocalAccent.current), maxLines = 1)
}

/** Grade 2×2 de widgets: agenda, clima, frase e música. */
@Composable
fun WidgetGrid(state: LauncherState, height: Dp, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            AgendaWidget(state, height, Modifier.weight(1f))
            WeatherWidget(height, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            NewsWidget(state, Modifier.weight(1f), height)
            MusicWidget(state, height, Modifier.weight(1f))
        }
    }
}

@Composable
fun rememberAgenda(state: LauncherState, limit: Int): Pair<Boolean, List<AgendaEvent>> {
    val context = state.context
    var events by remember { mutableStateOf<List<AgendaEvent>>(emptyList()) }
    val allowed = AgendaSource.hasPermission(context)
    LaunchedEffect(state.resumeTick, allowed) {
        while (true) {
            events = AgendaSource.today(context, limit)
            delay(5 * 60_000L)
        }
    }
    return allowed to events
}

@Composable
fun AgendaWidget(state: LauncherState, height: Dp, modifier: Modifier = Modifier) {
    val (allowed, events) = rememberAgenda(state, 3)
    WidgetCard(height, modifier, onClick = {
        if (!allowed) {
            state.ask(Manifest.permission.READ_CALENDAR)
        } else {
            state.start(Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()))
        }
    }) {
        Kicker("Agenda de hoje")
        AgendaList(allowed, events, compact = true)
    }
}

@Composable
fun AgendaList(allowed: Boolean, events: List<AgendaEvent>, compact: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        when {
            !allowed -> Text("Toque para mostrar sua agenda aqui.", style = Royal.small)
            events.isEmpty() -> Text("Nada marcado para hoje.", style = Royal.small)
            else -> events.forEach { e ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(e.timeLabel, style = Royal.small, modifier = Modifier.width(56.dp), maxLines = 1)
                    Text(
                        e.title,
                        style = Royal.body.copy(fontSize = if (compact) 13.sp else 15.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherWidget(height: Dp, modifier: Modifier = Modifier) {
    var weather by remember { mutableStateOf<Weather?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            weather = WeatherSource.get()
            delay(if (weather == null) 60_000L else 30 * 60_000L)
        }
    }
    val accent = LocalAccent.current
    WidgetCard(height, modifier) {
        Kicker(Config.CITY)
        val w = weather
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (w != null) "${w.temp}°" else "—",
                style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 52.sp, color = Royal.Ivory),
            )
            LineIcon(w?.icon ?: Icons.Cloud, accent, 42.dp, strokeWidth = 1.3f)
        }
        Text(
            if (w != null) "${w.description} · máx. ${w.max}° mín. ${w.min}°" else "Buscando o clima…",
            style = Royal.small,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun QuoteWidget(height: Dp, modifier: Modifier = Modifier) {
    WidgetCard(height, modifier) {
        Kicker("Frase do dia")
        Text(
            quoteOfToday(),
            style = TextStyle(
                fontFamily = Royal.Serif,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Medium,
                fontSize = 23.sp,
                lineHeight = 27.sp,
                color = Royal.Ivory,
            ),
        )
    }
}

@Composable
fun MusicWidget(state: LauncherState, height: Dp, modifier: Modifier = Modifier) {
    val now = state.media.state.value
    val accent = LocalAccent.current
    val context = state.context
    val listenerOn = NotificationService.isEnabled(context).also { state.resumeTick }

    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(now) {
        while (now != null && now.duration > 0) {
            progress = (now.currentPosition().toFloat() / now.duration).coerceIn(0f, 1f)
            if (!now.playing) break
            delay(1000L)
        }
        if (now == null || now.duration <= 0) progress = 0f
    }

    WidgetCard(height, modifier, onClick = {
        when {
            !listenerOn -> state.start(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            now != null -> state.context.packageManager.getLaunchIntentForPackage(now.pkg)?.let { state.start(it) }
            else -> (
                state.context.packageManager.getLaunchIntentForPackage("com.spotify.music")
                    ?: Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=com.spotify.music"))
                ).let { state.start(it) }
        }
    }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Kicker(now?.appLabel ?: "Spotify")
            if (now != null && now.playing) Text("Tocando", style = Royal.small.copy(fontSize = 11.sp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Royal.NavyTile)
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val art = now?.art
                if (art != null) {
                    Image(art, null, Modifier.size(48.dp), contentScale = ContentScale.Crop)
                } else {
                    Text("♪", style = TextStyle(fontFamily = Royal.Serif, fontSize = 24.sp, color = accent))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    now?.title ?: if (listenerOn) "Nada tocando" else "Conectar música",
                    style = Royal.body.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    now?.artist?.ifBlank { null } ?: if (listenerOn) "Toque para abrir o Spotify" else "Toque e ative o acesso",
                    style = Royal.small,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Royal.Ivory.copy(alpha = 0.18f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress)
                        .height(3.dp)
                        .background(accent),
                )
            }
            MediaButton(Icons.Prev, "Anterior", 30.dp, ring = false) { state.media.previous() }
            MediaButton(if (now?.playing == true) Icons.Pause else Icons.Play, if (now?.playing == true) "Pausar" else "Tocar", 34.dp, ring = true) {
                state.media.playPause()
            }
            MediaButton(Icons.Next, "Próxima", 30.dp, ring = false) { state.media.next() }
        }
    }
}

@Composable
private fun MediaButton(icon: String, label: String, size: Dp, ring: Boolean, onClick: () -> Unit) {
    val accent = LocalAccent.current
    var m = Modifier
        .size(size)
        .clip(CircleShape)
    if (ring) m = m.border(1.dp, accent.copy(alpha = 0.55f), CircleShape)
    Box(
        m.clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        LineIcon(icon, Royal.Ivory, if (ring) 13.dp else 15.dp, filled = true)
    }
}
