package com.tostes.royal

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val ptBR = Locale("pt", "BR")

/** Hora atual, atualizada a cada virada de minuto. */
@Composable
fun rememberNow(): State<Long> {
    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now.longValue = System.currentTimeMillis()
            delay(60_000L - (now.longValue % 60_000L) + 50L)
        }
    }
    return now
}

fun formatTime(millis: Long): String = SimpleDateFormat("HH:mm", ptBR).format(Date(millis))

fun formatDate(millis: Long): String {
    val s = SimpleDateFormat("EEEE · d 'de' MMMM", ptBR).format(Date(millis))
    return s.replaceFirstChar { it.titlecase(ptBR) }
}

fun greeting(millis: Long): String {
    val h = Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)
    val g = when (h) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }
    return "$g, ${Config.OWNER_NAME}"
}

@Composable
private fun rememberReceiver(filter: IntentFilter, handler: (Intent) -> Unit) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) = handler(intent)
        }
        val sticky = ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        if (sticky != null) handler(sticky)
        onDispose { context.unregisterReceiver(receiver) }
    }
}

@Composable
fun rememberBattery(): Pair<Int, Boolean> {
    var level by remember { mutableIntStateOf(100) }
    var charging by remember { mutableStateOf(false) }
    rememberReceiver(IntentFilter(Intent.ACTION_BATTERY_CHANGED)) { i ->
        val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (l >= 0 && s > 0) level = l * 100 / s
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
    }
    return level to charging
}

@Composable
fun rememberWifi(): Boolean {
    val context = LocalContext.current
    var connected by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                connected = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            }

            override fun onLost(network: Network) {
                connected = false
            }
        }
        try {
            cm.registerDefaultNetworkCallback(cb)
        } catch (e: Exception) {
        }
        onDispose {
            try {
                cm.unregisterNetworkCallback(cb)
            } catch (e: Exception) {
            }
        }
    }
    return connected
}

fun bluetoothOn(context: Context): Boolean = try {
    context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
} catch (e: SecurityException) {
    false
}

@Composable
fun rememberBluetooth(): Boolean {
    val context = LocalContext.current
    var on by remember { mutableStateOf(bluetoothOn(context)) }
    rememberReceiver(IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)) {
        on = bluetoothOn(context)
    }
    return on
}

@Composable
fun BatteryGlyph(level: Int, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 26.dp, height = 16.dp)) {
        val u = size.width / 26f
        drawRoundRect(
            color = color.copy(alpha = 0.6f),
            topLeft = Offset(1f * u, 2f * u),
            size = Size(21f * u, 12f * u),
            cornerRadius = CornerRadius(3.5f * u),
            style = Stroke(width = 1.2f * u),
        )
        val w = 17f * u * (level.coerceIn(0, 100) / 100f)
        drawRoundRect(
            color = if (level <= 15) Color(0xFFE08A7A) else color,
            topLeft = Offset(3f * u, 4f * u),
            size = Size(w.coerceAtLeast(1.5f * u), 8f * u),
            cornerRadius = CornerRadius(2f * u),
        )
        drawLine(
            color = color.copy(alpha = 0.6f),
            start = Offset(24f * u, 6f * u),
            end = Offset(24f * u, 10f * u),
            strokeWidth = 1.6f * u,
            cap = StrokeCap.Round,
        )
    }
}

/** Ícones finos de Bluetooth, Wi-Fi e bateria, no lugar da barra do sistema. */
@Composable
fun StatusIcons(modifier: Modifier = Modifier) {
    val (level, _) = rememberBattery()
    val wifi = rememberWifi()
    val bt = rememberBluetooth()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (bt) LineIcon(Icons.Bluetooth, Royal.Ivory, 16.dp)
        LineIcon(Icons.Wifi, if (wifi) Royal.Ivory else Royal.Ivory.copy(alpha = 0.3f), 18.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$level%", style = Royal.body.copy(fontSize = 13.sp, color = Royal.IvoryMuted))
            BatteryGlyph(level, Royal.Ivory)
        }
    }
}
