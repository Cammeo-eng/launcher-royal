package com.tostes.royal.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.tostes.royal.AgendaSource
import com.tostes.royal.ContactsSource
import com.tostes.royal.Config
import com.tostes.royal.Icons
import com.tostes.royal.LauncherState
import com.tostes.royal.LineIcon
import com.tostes.royal.LocalAccent
import com.tostes.royal.LockService
import com.tostes.royal.NotificationService
import com.tostes.royal.Royal
import com.tostes.royal.formatDate
import com.tostes.royal.glass
import com.tostes.royal.quoteOfToday
import com.tostes.royal.rememberNow

/** Painel do dia, que entra pela esquerda: agenda completa, frase e música. */
@Composable
fun DayPanel(state: LauncherState) {
    val now by rememberNow()
    val accent = LocalAccent.current
    val (allowed, events) = rememberAgenda(state, 8)
    var dragged = 0f
    Box(
        Modifier
            .fillMaxHeight()
            .widthIn(max = 540.dp)
            .fillMaxWidth(0.86f)
            .background(Royal.NavyDeep.copy(alpha = 0.97f))
            .border(1.dp, Royal.GlassBorder)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onHorizontalDrag = { _, amount -> dragged += amount },
                    onDragEnd = { if (dragged < -80f) state.closeAll() },
                )
            },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column {
                Text(
                    when (state.dayTab) { 1 -> "CLIMA"; 2 -> "NOTÍCIAS"; else -> "HOJE" },
                    style = Royal.kicker(accent).copy(fontSize = 12.sp, letterSpacing = 0.24.em),
                )
                Text(
                    formatDate(now),
                    style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 36.sp, lineHeight = 40.sp, color = Royal.Ivory),
                )
            }
            // Abas: Hoje · Clima · Notícias
            Row(
                Modifier
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(22.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("Hoje", "Clima", "Notícias").forEachIndexed { i, label ->
                    val selected = state.dayTab == i
                    Box(
                        Modifier
                            .weight(1f)
                            .background(if (selected) Royal.Ivory else Color.Transparent, RoundedCornerShape(18.dp))
                            .clickable { state.dayTab = i }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = Royal.body.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (selected) Royal.Navy else Royal.Ivory))
                    }
                }
            }
            when (state.dayTab) {
                1 -> WeatherDetailView()
                2 -> NewsView(state)
                else -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .glass(RoundedCornerShape(22.dp))
                            .clickable { if (!allowed) state.ask(Manifest.permission.READ_CALENDAR) }
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Kicker("Agenda")
                        AgendaList(allowed, events, compact = false)
                    }
                    RemindersWidget(state, Modifier.fillMaxWidth(), height = 360.dp, maxItems = 8)
                    MusicWidget(state, 150.dp, Modifier.fillMaxWidth())
                    FavoritesCard(state)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .glass(RoundedCornerShape(22.dp))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Kicker("Frase do dia")
                        Text(
                            quoteOfToday(),
                            style = TextStyle(fontFamily = Royal.Serif, fontStyle = FontStyle.Italic, fontSize = 26.sp, lineHeight = 30.sp, color = Royal.Ivory),
                        )
                    }
                }
            }
        }
    }
}

/** Personalizar (pinça com dois dedos) e configuração inicial. */
@Composable
fun EditSheet(state: LauncherState, landscape: Boolean) {
    val accent = LocalAccent.current
    val context = state.context
    val tick = state.resumeTick // rechecar ao voltar das configurações
    val first = !state.prefs.onboarded

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xB3000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (!first) state.editOpen = false
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth(if (landscape) 0.6f else 0.88f)
                .glass(RoundedCornerShape(28.dp), fill = Royal.NavyDeep)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Column {
                Text(if (first) "BEM-VINDO" else "PERSONALIZAR", style = Royal.kicker(accent).copy(fontSize = 12.sp, letterSpacing = 0.24.em))
                Text(
                    if (first) "Vamos deixar tudo pronto" else "Do seu jeito",
                    style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 36.sp, lineHeight = 40.sp, color = Royal.Ivory),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Kicker("Cor de destaque")
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Config.ACCENTS.forEachIndexed { i, c ->
                        val selected = state.accent == c
                        Column(
                            Modifier.clickable { state.setAccentColor(c) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .background(Color(c), CircleShape)
                                    .border(if (selected) 2.dp else 0.dp, if (selected) Royal.Ivory else Color.Transparent, CircleShape),
                            )
                            Text(Config.ACCENT_NAMES[i], style = Royal.small.copy(fontSize = 11.sp))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Kicker("Fundo")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Chip("Marinho", !state.blackBackground) { state.setBlack(false) }
                    Chip("Preto", state.blackBackground) { state.setBlack(true) }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Kicker("Permissões")
                PermissionRow(
                    "Launcher padrão",
                    "Para o botão Home abrir o Royal",
                    isDefaultLauncher(state).also { tick },
                ) { state.start(Intent(Settings.ACTION_HOME_SETTINGS)) }
                PermissionRow(
                    "Notificações e música",
                    "Central de notificações, bolinhas e widget de música",
                    NotificationService.isEnabled(context),
                ) { state.start(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                PermissionRow(
                    "Toque duplo para bloquear",
                    "Em Acessibilidade, ative “Royal”",
                    LockService.isEnabled(context),
                ) { state.start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                PermissionRow(
                    "Agenda",
                    "Mostrar seus compromissos de hoje",
                    AgendaSource.hasPermission(context),
                ) { state.ask(Manifest.permission.READ_CALENDAR) }
                PermissionRow(
                    "Contatos favoritos",
                    "Favoritos em monograma e contatos na busca",
                    ContactsSource.hasPermission(context),
                ) { state.ask(Manifest.permission.READ_CONTACTS) }
                PermissionRow(
                    "Brilho e rotação",
                    "Controles rápidos da central",
                    Settings.System.canWrite(context),
                ) {
                    state.start(
                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:${context.packageName}")),
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PermissionRow(
                        "Bluetooth",
                        "Mostrar o ícone quando estiver ligado",
                        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED,
                    ) { state.ask(Manifest.permission.BLUETOOTH_CONNECT) }
                }
            }

            Text(
                "Gestos: ↑ apps · ↓ notificações e controles · da borda esquerda → painel do dia · da borda direita ← ferramentas · pinça ou segurar o fundo: editar · toque duplo: bloquear · deslize na barra: onda.\nTeclado: comece a digitar para buscar · Ctrl + / mostra todos os atalhos.\nNa tomada e parado por 1 minuto, o Royal vira relógio de salão.",
                style = Royal.small.copy(lineHeight = 18.sp),
            )

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(accent, RoundedCornerShape(26.dp))
                    .clickable { state.finishOnboarding() },
                contentAlignment = Alignment.Center,
            ) {
                Text("Concluir", style = Royal.body.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Royal.Navy))
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

private fun isDefaultLauncher(state: LauncherState): Boolean {
    val pm = state.context.packageManager
    @Suppress("DEPRECATION")
    val info = pm.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
    return info?.activityInfo?.packageName == state.context.packageName
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(20.dp)
    val m = if (selected) Modifier.background(Royal.Ivory, shape).border(1.dp, accent, shape) else Modifier.glass(shape)
    Box(m.clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text(text, style = Royal.body.copy(fontSize = 14.sp, color = if (selected) Royal.Navy else Royal.Ivory))
    }
}

@Composable
private fun PermissionRow(title: String, sub: String, granted: Boolean, onClick: () -> Unit) {
    val accent = LocalAccent.current
    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp))
            .clickable(enabled = !granted, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .semantics { contentDescription = if (granted) "$title: ativado" else "$title: toque para ativar" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Royal.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium))
            Text(sub, style = Royal.small)
        }
        if (granted) {
            LineIcon(Icons.Check, accent, 20.dp)
        } else {
            Text("Ativar", style = Royal.body.copy(color = accent, fontWeight = FontWeight.SemiBold))
        }
    }
}
