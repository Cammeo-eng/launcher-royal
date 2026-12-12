package com.tostes.royal.ui

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tostes.royal.AgendaSource
import com.tostes.royal.Config
import com.tostes.royal.Icons
import com.tostes.royal.LauncherState
import com.tostes.royal.LineIcon
import com.tostes.royal.LocalAccent
import com.tostes.royal.NewsItem
import com.tostes.royal.NewsSource
import com.tostes.royal.ReminderStore
import com.tostes.royal.Royal
import com.tostes.royal.WeatherDetail
import com.tostes.royal.WeatherSource
import com.tostes.royal.daysWithEvents
import com.tostes.royal.glass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val ptBR = Locale("pt", "BR")

// ---------------------------------------------------------------- Calendário

/** Calendário do mês: hoje com anel dourado, dias com compromisso com um ponto que brilha. */
@Composable
fun CalendarWidget(state: LauncherState, modifier: Modifier = Modifier, height: Dp = 264.dp) {
    val accent = LocalAccent.current
    val context = state.context
    val today = remember { Calendar.getInstance() }
    var offset by remember { mutableIntStateOf(0) }
    val shown = remember(offset) { (today.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, offset) } }
    val year = shown.get(Calendar.YEAR)
    val month = shown.get(Calendar.MONTH)
    var marked by remember { mutableStateOf<Set<Int>>(emptySet()) }
    val allowed = AgendaSource.hasPermission(context)
    LaunchedEffect(year, month, allowed, state.resumeTick) {
        marked = daysWithEvents(context, year, month)
    }
    val title = SimpleDateFormat("MMMM", ptBR).format(shown.time).replaceFirstChar { it.uppercase() }
    val firstWeekday = (shown.get(Calendar.DAY_OF_WEEK) + 5) % 7 // segunda = 0
    val daysInMonth = shown.getActualMaximum(Calendar.DAY_OF_MONTH)
    val isThisMonth = offset == 0

    WidgetCard(height, modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, color = Royal.Ivory),
                modifier = Modifier.weight(1f),
            )
            Text("$year", style = Royal.small)
            Spacer(Modifier.width(8.dp))
            NavArrow("‹", "Mês anterior") { offset-- }
            NavArrow("›", "Próximo mês") { offset++ }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("S", "T", "Q", "Q", "S", "S", "D").forEach {
                Text(it, style = Royal.kicker(accent).copy(fontSize = 10.sp), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        val cells = firstWeekday + daysInMonth
        val rows = (cells + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val day = r * 7 + c - firstWeekday + 1
                        Box(Modifier.weight(1f).height(26.dp), contentAlignment = Alignment.Center) {
                            if (day in 1..daysInMonth) {
                                DayCell(
                                    day = day,
                                    isToday = isThisMonth && day == today.get(Calendar.DAY_OF_MONTH),
                                    hasEvent = day in marked,
                                    accent = accent,
                                ) {
                                    if (!allowed) {
                                        state.ask(Manifest.permission.READ_CALENDAR)
                                    } else {
                                        val t = (shown.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day); set(Calendar.HOUR_OF_DAY, 9) }.timeInMillis
                                        val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").also { ContentUris.appendId(it, t) }.build()
                                        state.start(Intent(Intent.ACTION_VIEW, uri))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavArrow(symbol: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = TextStyle(fontFamily = Royal.Serif, fontSize = 24.sp, color = Royal.IvoryMuted))
    }
}

@Composable
private fun DayCell(day: Int, isToday: Boolean, hasEvent: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(26.dp)
            .then(if (isToday) Modifier.background(accent, CircleShape) else Modifier)
            .clickable(onClick = onClick)
            .drawBehind {
                if (hasEvent && !isToday) {
                    // Pontinho com brilho embaixo do número
                    val c = Offset(size.width / 2f, size.height - 2.dp.toPx())
                    drawCircle(
                        Brush.radialGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent), center = c, radius = 6.dp.toPx()),
                        radius = 6.dp.toPx(),
                        center = c,
                    )
                    drawCircle(accent, radius = 1.8.dp.toPx(), center = c)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$day",
            style = TextStyle(
                fontFamily = Royal.Sans,
                fontSize = 12.sp,
                fontWeight = if (isToday || hasEvent) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isToday) Royal.Navy else Royal.Ivory.copy(alpha = if (hasEvent) 1f else 0.8f),
            ),
        )
    }
}

// ---------------------------------------------------------------- Lembretes

/** Lembretes: digite e Enter. Toque no círculo para concluir. Horário opcional com um toque. */
@Composable
fun RemindersWidget(state: LauncherState, modifier: Modifier = Modifier, height: Dp = 264.dp, maxItems: Int = 4) {
    val accent = LocalAccent.current
    val store = state.reminders
    val all = store.items.value.let { store.sorted() }
    var text by remember { mutableStateOf("") }
    var at by remember { mutableStateOf<Long?>(null) }
    var whenIndex by remember { mutableIntStateOf(0) }
    val whenOptions = listOf("Sem horário", "Em 1 hora", "Hoje 20h", "Amanhã 9h")

    fun add() {
        if (text.isBlank()) return
        if (at != null && ReminderStore.needsNotificationPermission(state.context)) {
            state.ask(Manifest.permission.POST_NOTIFICATIONS)
        }
        store.add(text, at)
        text = ""
        at = null
        whenIndex = 0
    }

    WidgetCard(height, modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Kicker("Lembretes") }
            if (all.any { it.done }) {
                Text("Limpar feitos", style = Royal.small.copy(color = accent), modifier = Modifier.clickable { store.clearDone() })
            }
        }
        Column(Modifier.weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (all.isEmpty()) {
                Text("Nada pendente. Escreva abaixo e toque Enter.", style = Royal.small)
            }
            all.take(maxItems).forEach { r ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .size(20.dp)
                            .clickable { store.toggle(r.id) }
                            .then(
                                if (r.done) Modifier.background(accent, CircleShape) else Modifier.border(1.2.dp, accent.copy(alpha = 0.7f), CircleShape),
                            )
                            .semantics { contentDescription = if (r.done) "Desmarcar" else "Concluir" },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (r.done) LineIcon(Icons.Check, Royal.Navy, 12.dp, strokeWidth = 2.4f)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            r.text,
                            style = Royal.body.copy(
                                fontSize = 14.sp,
                                color = if (r.done) Royal.IvoryDim else Royal.Ivory,
                                textDecoration = if (r.done) TextDecoration.LineThrough else null,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        r.whenLabel?.let { Text(it, style = Royal.small.copy(fontSize = 11.sp, color = accent)) }
                    }
                }
            }
            if (all.size > maxItems) Text("+${all.size - maxItems} no painel do dia", style = Royal.small.copy(fontSize = 11.sp))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(Royal.Ivory.copy(alpha = 0.06f), RoundedCornerShape(19.dp))
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) Text("Novo lembrete…", style = Royal.body.copy(color = Royal.IvoryDim))
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = Royal.body.copy(fontSize = 14.sp),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                Modifier
                    .clickable {
                        whenIndex = (whenIndex + 1) % whenOptions.size
                        at = when (whenIndex) {
                            1 -> ReminderStore.inOneHour()
                            2 -> ReminderStore.todayAt(20).let { if (it < System.currentTimeMillis()) ReminderStore.tomorrowAt(20) else it }
                            3 -> ReminderStore.tomorrowAt(9)
                            else -> null
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(whenOptions[whenIndex], style = Royal.small.copy(fontSize = 11.sp, color = if (whenIndex == 0) Royal.IvoryDim else accent))
            }
        }
    }
}

// ---------------------------------------------------------------- Clima completo

@Composable
fun rememberWeatherDetail(): WeatherDetail? {
    var detail by remember { mutableStateOf<WeatherDetail?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            detail = WeatherSource.detail()
            delay(if (detail == null) 60_000L else 30 * 60_000L)
        }
    }
    return detail
}

@Composable
fun WeatherDetailView(modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    val d = rememberWeatherDetail()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        if (d == null) {
            Text("Buscando a previsão…", style = Royal.body.copy(color = Royal.IvoryMuted))
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            LineIcon(d.now.icon, accent, 56.dp, strokeWidth = 1.2f)
            Column {
                Text("${d.now.temp}°", style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 64.sp, lineHeight = 64.sp, color = Royal.Ivory))
                Text("${d.now.description} · ${Config.CITY}", style = Royal.small)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Sensação", "${d.feelsLike}°", Modifier.weight(1f))
            Stat("Umidade", "${d.humidity}%", Modifier.weight(1f))
            Stat("Vento", "${d.wind} km/h", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Nascer do sol", d.sunrise, Modifier.weight(1f))
            Stat("Pôr do sol", d.sunset, Modifier.weight(1f))
        }
        Kicker("Próximas horas")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            d.hours.forEach { h ->
                Column(
                    Modifier
                        .width(64.dp)
                        .glass(RoundedCornerShape(16.dp))
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(h.label, style = Royal.small.copy(fontSize = 11.sp))
                    LineIcon(h.icon, accent, 22.dp)
                    Text("${h.temp}°", style = Royal.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium))
                    Text(if (h.rain > 0) "${h.rain}%" else " ", style = Royal.small.copy(fontSize = 10.sp, color = Color(0xFF9DB4D6)))
                }
            }
        }
        Kicker("Próximos dias")
        val lo = d.days.minOf { it.min }
        val hi = d.days.maxOf { it.max }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            d.days.forEach { day ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(day.label, style = Royal.body.copy(fontSize = 14.sp), modifier = Modifier.width(52.dp))
                    LineIcon(day.icon, accent, 20.dp)
                    Text(if (day.rain >= 20) "${day.rain}%" else "", style = Royal.small.copy(fontSize = 11.sp, color = Color(0xFF9DB4D6)), modifier = Modifier.width(34.dp))
                    Text("${day.min}°", style = Royal.small, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
                    // Barra de temperatura do dia, dentro da faixa da semana
                    Box(Modifier.weight(1f).height(4.dp).background(Royal.Ivory.copy(alpha = 0.12f), RoundedCornerShape(2.dp))) {
                        val span = (hi - lo).coerceAtLeast(1).toFloat()
                        val startF = (day.min - lo) / span
                        val endF = (day.max - lo) / span
                        Row(Modifier.fillMaxWidth()) {
                            if (startF > 0f) Spacer(Modifier.weight(startF))
                            Box(
                                Modifier
                                    .weight((endF - startF).coerceAtLeast(0.05f))
                                    .height(4.dp)
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF9DB4D6), accent)), RoundedCornerShape(2.dp)),
                            )
                            if (endF < 1f) Spacer(Modifier.weight(1f - endF))
                        }
                    }
                    Text("${day.max}°", style = Royal.body.copy(fontSize = 14.sp), modifier = Modifier.width(30.dp))
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier
            .glass(RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(label.uppercase(), style = Royal.kicker(Royal.IvoryDim).copy(fontSize = 10.sp))
        Text(value, style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 24.sp, color = Royal.Ivory))
    }
}

// ---------------------------------------------------------------- Notícias

@Composable
fun NewsView(state: LauncherState, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    var items by remember { mutableStateOf<List<NewsItem>?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(refresh) {
        items = NewsSource.latest(force = refresh > 0)
    }
    Column(modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "CNN Brasil",
                style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, color = Royal.Ivory),
                modifier = Modifier.weight(1f),
            )
            Text("Atualizar", style = Royal.small.copy(color = accent), modifier = Modifier.clickable { refresh++ }.padding(6.dp))
        }
        val list = items
        when {
            list == null -> Text("Carregando manchetes…", style = Royal.body.copy(color = Royal.IvoryMuted))
            list.isEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Não consegui carregar as manchetes agora.", style = Royal.body.copy(color = Royal.IvoryMuted))
                Text(
                    "Abrir CNN Brasil",
                    style = Royal.body.copy(color = accent, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.clickable { state.start(Intent(Intent.ACTION_VIEW, Uri.parse(NewsSource.SITE))) },
                )
            }
            else -> list.forEachIndexed { i, n ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { state.start(Intent(Intent.ACTION_VIEW, Uri.parse(n.link))) }
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        n.category?.let { Text(it.uppercase(), style = Royal.kicker(accent).copy(fontSize = 10.sp), maxLines = 1) }
                        Text(NewsSource.ago(n.published), style = Royal.small.copy(fontSize = 11.sp))
                    }
                    Text(
                        n.title,
                        style = if (i == 0) {
                            TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 28.sp, color = Royal.Ivory)
                        } else {
                            TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 23.sp, color = Royal.Ivory)
                        },
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (i < list.size - 1) Box(Modifier.fillMaxWidth().height(1.dp).background(accent.copy(alpha = 0.15f)))
            }
        }
    }
}

/** Manchete única para o cartão de notícias da tela inicial. */
@Composable
fun NewsWidget(state: LauncherState, modifier: Modifier = Modifier, height: Dp) {
    val accent = LocalAccent.current
    var items by remember { mutableStateOf<List<NewsItem>>(emptyList()) }
    LaunchedEffect(Unit) {
        while (true) {
            items = NewsSource.latest()
            delay(15 * 60_000L)
        }
    }
    WidgetCard(height, modifier, onClick = {
        state.dayTab = 2
        state.dayPanelOpen = true
    }) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) { Kicker("CNN Brasil") }
            items.firstOrNull()?.let { Text(NewsSource.ago(it.published), style = Royal.small.copy(fontSize = 11.sp)) }
        }
        Text(
            items.firstOrNull()?.title ?: "Carregando manchetes…",
            style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 23.sp, color = Royal.Ivory),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Text("Toque para ver mais", style = Royal.small.copy(fontSize = 11.sp, color = accent))
    }
}

