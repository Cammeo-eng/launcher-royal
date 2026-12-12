package com.tostes.royal.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tostes.royal.Config
import com.tostes.royal.Contact
import com.tostes.royal.ContactsSource
import com.tostes.royal.LauncherState
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.Weather
import com.tostes.royal.WeatherSource
import com.tostes.royal.filete
import com.tostes.royal.formatDate
import com.tostes.royal.formatTime
import com.tostes.royal.glass
import com.tostes.royal.greeting
import com.tostes.royal.quoteOfToday
import com.tostes.royal.rememberBattery
import com.tostes.royal.rememberNow
import kotlinx.coroutines.delay
import java.util.Calendar

// ---------------------------------------------------------------- Boletim do dia

/** Cartão do primeiro acesso do dia: saudação, clima e agenda, como o jornal entregue pelo mordomo. */
@Composable
fun BriefingCard(state: LauncherState, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    val now by rememberNow()
    var weather by remember { mutableStateOf<Weather?>(null) }
    val (allowed, events) = rememberAgenda(state, 6)

    LaunchedEffect(Unit) {
        weather = WeatherSource.get()
    }
    LaunchedEffect(Unit) {
        delay(16_000L)
        state.briefingOpen = false
    }

    val lines = buildList {
        weather?.let { add("${it.temp}° em ${Config.CITY} · ${it.description.lowercase()}, máxima de ${it.max}°") }
        if (allowed) {
            if (events.isEmpty()) {
                add("Agenda livre hoje")
            } else {
                val first = events.first()
                val n = events.size
                add(
                    (if (n == 1) "1 compromisso" else "$n compromissos") +
                        " · ${if (first.allDay) "o dia todo" else "o primeiro às ${first.timeLabel}"}: ${first.title}",
                )
            }
        }
    }

    Column(
        modifier
            .widthIn(max = 560.dp)
            .glass(RoundedCornerShape(26.dp), fill = Color(0xE60B1220))
            .filete(26.dp, accent.copy(alpha = 0.3f))
            .clickable { state.briefingOpen = false }
            .padding(horizontal = 30.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Crest(Config.OWNER_NAME.take(1), accent, 40.dp)
        Text(
            greeting(now),
            style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 34.sp, color = Royal.Ivory),
            textAlign = TextAlign.Center,
        )
        Text(formatDate(now).uppercase(), style = Royal.kicker(accent).copy(letterSpacing = 0.24.em))
        Ornament(accent, Modifier.width(200.dp).height(10.dp))
        if (lines.isEmpty()) {
            Text("Tenha um excelente dia.", style = Royal.body.copy(fontSize = 15.sp, color = Royal.IvoryMuted))
        }
        lines.forEach {
            Text(it, style = Royal.body.copy(fontSize = 15.sp, color = Royal.IvoryMuted), textAlign = TextAlign.Center)
        }
        Text(
            quoteOfToday().replace("\n", " "),
            style = TextStyle(fontFamily = Royal.Serif, fontStyle = FontStyle.Italic, fontSize = 20.sp, color = Royal.Ivory),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

// ---------------------------------------------------------------- Relógio de salão

/** Quando o tablet está carregando e parado: relógio grande, brilho baixo, toque para sair. */
@Composable
fun SalonScreen(state: LauncherState) {
    val accent = LocalAccent.current
    val now by rememberNow()
    val (level, charging) = rememberBattery()
    // Move um pouquinho a cada minuto, para não marcar a tela.
    val minute = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.MINUTE)
    val dx = ((minute % 5) - 2) * 6
    val dy = ((minute % 3) - 1) * 6

    LaunchedEffect(charging) {
        if (!charging) state.exitSalon()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF05080F))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { state.exitSalon() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.offset(x = dx.dp, y = dy.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Crest(Config.OWNER_NAME.take(1), accent.copy(alpha = 0.8f), 48.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                formatTime(now),
                style = TextStyle(
                    fontFamily = Royal.Serif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 200.sp,
                    lineHeight = 190.sp,
                    color = Royal.Ivory.copy(alpha = 0.92f),
                ),
            )
            Text(formatDate(now).uppercase(), style = Royal.kicker(accent).copy(fontSize = 14.sp, letterSpacing = 0.3.em))
            Spacer(Modifier.height(22.dp))
            Ornament(accent, Modifier.width(240.dp).height(10.dp))
            Spacer(Modifier.height(22.dp))
            Text(
                quoteOfToday().replace("\n", " "),
                style = TextStyle(fontFamily = Royal.Serif, fontStyle = FontStyle.Italic, fontSize = 24.sp, color = Royal.IvoryMuted),
            )
        }
        Text(
            "CARREGANDO · $level%",
            style = Royal.kicker(Royal.IvoryDim),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
        )
    }
}

// ---------------------------------------------------------------- Favoritos

@Composable
fun rememberFavorites(state: LauncherState): List<Contact> {
    var list by remember { mutableStateOf<List<Contact>>(emptyList()) }
    val context = state.context
    LaunchedEffect(state.resumeTick) {
        list = ContactsSource.favorites(context, 6)
    }
    return list
}

/** Contatos favoritos (com estrela) em monograma dourado. */
@Composable
fun ContactBubble(contact: Contact, state: LauncherState, size: Int = 56) {
    val accent = LocalAccent.current
    Column(
        Modifier
            .width((size + 24).dp)
            .clickable { contact.open(state) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(Royal.NavyTile)
                .border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val photo = contact.photo
            if (photo != null) {
                Image(photo, contact.name, Modifier.size(size.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            } else {
                Text(
                    contact.initials,
                    style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.SemiBold, fontSize = (size * 0.4f).sp, color = accent),
                )
            }
        }
        Text(
            contact.name.substringBefore(" "),
            style = Royal.body.copy(fontSize = 12.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun FavoritesCard(state: LauncherState, modifier: Modifier = Modifier) {
    val favorites = rememberFavorites(state)
    val allowed = ContactsSource.hasPermission(state.context)
    if (allowed && favorites.isEmpty()) return
    Column(
        modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(22.dp))
            .filete(22.dp, LocalAccent.current.copy(alpha = 0.22f))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Kicker("Favoritos")
        if (!allowed) {
            Text(
                "Toque para mostrar aqui seus contatos com estrela.",
                style = Royal.small,
                modifier = Modifier.clickable { state.ask(android.Manifest.permission.READ_CONTACTS) },
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                favorites.forEach { ContactBubble(it, state) }
            }
        }
    }
}

