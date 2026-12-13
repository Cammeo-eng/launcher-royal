package com.tostes.royal.ui

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.service.notification.StatusBarNotification
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tostes.royal.AppRepository
import com.tostes.royal.Icons
import com.tostes.royal.LauncherState
import com.tostes.royal.LineIcon
import com.tostes.royal.LocalAccent
import com.tostes.royal.NotificationService
import com.tostes.royal.Royal
import com.tostes.royal.StatusIcons
import com.tostes.royal.formatDate
import com.tostes.royal.formatTime
import com.tostes.royal.glass
import com.tostes.royal.filete
import com.tostes.royal.rememberBluetooth
import com.tostes.royal.rememberNow
import com.tostes.royal.rememberWifi
import kotlin.math.roundToInt

/** Central de notificações e controles rápidos, no estilo do Royal. */
@Composable
fun NotificationCenter(state: LauncherState, landscape: Boolean) {
    val now by rememberNow()
    val accent = LocalAccent.current
    val items by NotificationService.items.collectAsState()
    val listenerOn = NotificationService.isEnabled(state.context).also { state.resumeTick }

    val pushToClose = remember {
        object : NestedScrollConnection {
            var pushed = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    pushed += -available.y
                    if (pushed > 220f) {
                        pushed = 0f
                        state.closeAll()
                    }
                } else if (consumed.y != 0f) {
                    pushed = 0f
                }
                return Offset.Zero
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(
                start = if (landscape) 64.dp else 40.dp,
                end = if (landscape) 64.dp else 40.dp,
                top = if (landscape) 36.dp else 48.dp,
            ),
    ) {
        // Cabeçalho
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(
                    formatTime(now),
                    style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 56.sp, lineHeight = 58.sp, color = Royal.Ivory),
                )
                Text(formatDate(now).uppercase(), style = Royal.kicker(accent).copy(fontSize = 12.sp, letterSpacing = 0.24.em))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusIcons()
                Box(
                    Modifier
                        .size(40.dp)
                        .glass(CircleShape)
                        .clickable { state.start(Intent(Settings.ACTION_SETTINGS)) }
                        .semantics { contentDescription = "Configurações" },
                    contentAlignment = Alignment.Center,
                ) { LineIcon(Icons.Gear, Royal.Ivory, 18.dp) }
            }
        }

        Spacer(Modifier.height(28.dp))

        if (landscape) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                QuickControls(state, Modifier.width(440.dp))
                NotificationList(state, items, listenerOn, Modifier.weight(1f).nestedScroll(pushToClose))
            }
        } else {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(32.dp)) {
                QuickControls(state, Modifier.fillMaxWidth())
                NotificationList(state, items, listenerOn, Modifier.weight(1f).nestedScroll(pushToClose))
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clickable { state.closeAll() }
                .padding(top = 10.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("DESLIZE PARA CIMA PARA FECHAR", style = Royal.kicker(Royal.IvoryDim))
            Box(
                Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .background(Royal.Ivory.copy(alpha = 0.55f), RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun QuickControls(state: LauncherState, modifier: Modifier) {
    val context = state.context
    val accent = LocalAccent.current
    val wifi = rememberWifi()
    val bt = rememberBluetooth()
    val nm = context.getSystemService(NotificationManager::class.java)
    var dnd by remember { mutableStateOf(nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL) }
    var rotation by remember { mutableStateOf(readRotation(context)) }
    val audio = context.getSystemService(AudioManager::class.java)
    val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    var volume by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }
    var brightness by remember { mutableFloatStateOf(readBrightness(context)) }

    LaunchedEffect(state.resumeTick) {
        dnd = nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL
        rotation = readRotation(context)
        brightness = readBrightness(context)
        volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("CONTROLES", style = Royal.kicker(accent))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Toggle("Wi-Fi", if (wifi) "Conectado" else "Desconectado", Icons.Wifi, wifi, Modifier.weight(1f)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    state.start(Intent(Settings.Panel.ACTION_WIFI))
                } else {
                    state.start(Intent(Settings.ACTION_WIFI_SETTINGS))
                }
            }
            Toggle("Bluetooth", if (bt) "Ligado" else "Desligado", Icons.Bluetooth, bt, Modifier.weight(1f)) {
                state.start(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Toggle("Não perturbe", if (dnd) "Ligado" else "Desligado", Icons.Moon, dnd, Modifier.weight(1f)) {
                if (nm.isNotificationPolicyAccessGranted) {
                    nm.setInterruptionFilter(
                        if (dnd) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                    )
                    dnd = !dnd
                } else {
                    state.toast("Permita o acesso ao Não perturbe para o Royal")
                    state.start(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                }
            }
            Toggle("Rotação", if (rotation) "Automática" else "Travada", Icons.Rotate, rotation, Modifier.weight(1f)) {
                if (Settings.System.canWrite(context)) {
                    Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (rotation) 0 else 1)
                    rotation = !rotation
                } else {
                    askWriteSettings(state)
                }
            }
        }
        // Brilho: a tela responde na hora (pré-visualização) e o valor só é gravado ao soltar o dedo.
        SliderRow(
            "Brilho",
            Icons.Sun,
            brightness,
            onFinished = {
                if (Settings.System.canWrite(context)) state.commitBrightness(brightness)
            },
        ) { v ->
            if (Settings.System.canWrite(context)) {
                brightness = v
                state.previewBrightness(v)
            } else {
                askWriteSettings(state)
            }
        }
        SliderRow("Volume", Icons.Volume, volume) { v ->
            volume = v
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).roundToInt(), 0)
        }
        ControlGrid(state, 6, Modifier.padding(top = 6.dp))
    }
}

private var askedWrite = 0L

private fun askWriteSettings(state: LauncherState) {
    if (System.currentTimeMillis() - askedWrite < 3000) return
    askedWrite = System.currentTimeMillis()
    state.toast("Permita que o Royal altere o brilho e a rotação")
    state.start(
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:${state.context.packageName}")),
    )
}

private fun readRotation(context: Context): Boolean = try {
    Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION) == 1
} catch (e: Exception) {
    true
}

private fun readBrightness(context: Context): Float = try {
    kotlin.math.sqrt(Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f)
} catch (e: Exception) {
    0.5f
}

@Composable
private fun Toggle(name: String, sub: String, icon: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(20.dp)
    val base = if (on) {
        modifier.clip(shape).background(Royal.Ivory).border(1.dp, accent, shape)
    } else {
        modifier.glass(shape)
    }
    Row(
        base
            .height(76.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(if (on) Royal.Navy else Royal.Ivory.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { LineIcon(icon, if (on) accent else Royal.Ivory, 20.dp) }
        Column {
            Text(name, style = Royal.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (on) Royal.Navy else Royal.Ivory))
            Text(sub, style = Royal.small.copy(color = if (on) Royal.Ink else Royal.IvoryDim))
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    icon: String,
    value: Float,
    onFinished: () -> Unit = {},
    onChange: (Float) -> Unit,
) {
    val accent = LocalAccent.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .glass(RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LineIcon(icon, accent, 20.dp)
        Text(label, style = Royal.body, modifier = Modifier.width(56.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onFinished,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Royal.Ivory,
                activeTrackColor = accent,
                inactiveTrackColor = Royal.Ivory.copy(alpha = 0.16f),
            ),
        )
        Text("${(value * 100).roundToInt()}%", style = Royal.small, modifier = Modifier.width(40.dp))
    }
}

@Composable
private fun NotificationList(
    state: LauncherState,
    items: List<StatusBarNotification>,
    listenerOn: Boolean,
    modifier: Modifier,
) {
    val accent = LocalAccent.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("NOTIFICAÇÕES", style = Royal.kicker(accent))
            if (items.isNotEmpty()) {
                Text(
                    "Limpar tudo",
                    style = Royal.body.copy(color = accent),
                    modifier = Modifier.clickable { NotificationService.instance?.dismissAll() }.padding(4.dp),
                )
            }
        }
        when {
            !listenerOn -> InfoCard("Ative o acesso às notificações para vê-las aqui.") {
                state.start(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            items.isEmpty() -> InfoCard("Tudo em dia. Nenhuma notificação.", null)
            else -> {
                // Como correspondência: agrupa por remetente (app + título).
                val groups = items
                    .groupBy { it.packageName + "|" + (it.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "") }
                    .values
                    .map { list -> list.maxBy { it.postTime } to list }
                    .sortedByDescending { it.first.postTime }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(groups, key = { it.first.key }) { (latest, all) -> NotificationCard(state, latest, all) }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(text: String, onClick: (() -> Unit)?) {
    var m = Modifier
        .fillMaxWidth()
        .glass(RoundedCornerShape(20.dp))
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m.padding(horizontal = 18.dp, vertical = 18.dp)) {
        Text(text, style = Royal.body.copy(fontSize = 14.sp, color = Royal.IvoryMuted))
    }
}

private fun relativeTime(post: Long): String {
    val diff = (System.currentTimeMillis() - post) / 60_000L
    return when {
        diff < 1 -> "agora"
        diff < 60 -> "$diff min"
        diff < 24 * 60 -> "${diff / 60} h"
        else -> "${diff / (24 * 60)} d"
    }
}

@Composable
private fun NotificationCard(state: LauncherState, sbn: StatusBarNotification, all: List<StatusBarNotification>) {
    val context = state.context
    val extras = sbn.notification.extras
    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
        ?.toString().orEmpty()
    val label = remember(sbn.packageName) { AppRepository.labelFor(context, sbn.packageName) }
    val icon = remember(sbn.packageName) { AppRepository.iconFor(context, sbn.packageName) }

    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(20.dp))
            .filete(20.dp, LocalAccent.current.copy(alpha = 0.18f))
            .clickable { openNotification(state, sbn) }
            .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) {
            Image(icon, null, Modifier.size(40.dp))
        } else {
            Box(Modifier.size(40.dp).background(Royal.NavyTile, RoundedCornerShape(12.dp)))
        }
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label.uppercase(), style = Royal.small.copy(letterSpacing = 0.12.em), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(relativeTime(sbn.postTime), style = Royal.small)
            }
            if (title.isNotBlank()) {
                Text(title, style = Royal.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
            if (text.isNotBlank()) {
                Text(text, style = Royal.body.copy(color = Royal.IvoryMuted), maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            }
            if (all.size > 1) {
                val accent = LocalAccent.current
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WaxSeal(accent, 11.dp)
                    Text("${all.size} mensagens", style = Royal.small.copy(color = accent))
                }
            }
        }
        if (all.any { it.isClearable }) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { all.filter { it.isClearable }.forEach { NotificationService.instance?.dismiss(it.key) } }
                    .semantics { contentDescription = "Dispensar" },
                contentAlignment = Alignment.Center,
            ) { LineIcon(Icons.Close, Royal.IvoryDim, 14.dp) }
        }
    }
}

private fun openNotification(state: LauncherState, sbn: StatusBarNotification) {
    val pi = sbn.notification.contentIntent
    try {
        if (pi != null) {
            val opts = ActivityOptions.makeBasic()
            if (Build.VERSION.SDK_INT >= 34) {
                opts.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            }
            pi.send(state.context, 0, null, null, null, null, opts.toBundle())
            if ((sbn.notification.flags and Notification.FLAG_AUTO_CANCEL) != 0) {
                NotificationService.instance?.dismiss(sbn.key)
            }
        } else {
            state.context.packageManager.getLaunchIntentForPackage(sbn.packageName)?.let { state.start(it) }
        }
    } catch (e: Exception) {
        state.context.packageManager.getLaunchIntentForPackage(sbn.packageName)?.let { state.start(it) }
    }
    state.closeAll()
}
