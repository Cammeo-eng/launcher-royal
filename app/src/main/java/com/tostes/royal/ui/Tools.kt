package com.tostes.royal.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tostes.royal.LauncherState
import com.tostes.royal.LineIcon
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.filete
import com.tostes.royal.glass

/** Ícones das ferramentas (traço fino, 24×24). */
object ToolIcons {
    const val Torch = "M8 3h8l-1 6H9zM9 9h6v4l-1.5 8h-3L9 13zM12 13v3"
    const val Camera = "M4 8h3l2-3h6l2 3h3v11H4V8zM12 10a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7z"
    const val Screenshot = "M4 8V4h4M16 4h4v4M20 16v4h-4M8 20H4v-4M9 12h6M12 9v6"
    const val Mic = "M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM6 11a6 6 0 0 0 12 0M12 17v4"
    const val Map = "M9 4 3 6v14l6-2 6 2 6-2V4l-6 2-6-2zM9 4v14M15 6v14"
    const val Calc = "M6 3h12v18H6zM9 7h6M9 12h.01M12 12h.01M15 12h.01M9 16h.01M12 16h.01M15 16h.01"
    const val Alarm = "M12 7a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM12 10v4l2 2M5 3 2 6M19 3l3 3"
    const val Timer = "M12 8a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM12 11v4M10 2h4M12 2v3"
    const val Notes = "M6 3h9l4 4v14H6zM9 11h7M9 15h7"
    const val Lock = "M6 11h12v10H6zM8 11V8a4 4 0 0 1 8 0v3"
    const val Plane = "M2 13l8-2 4-8h2l-2 8 6 1 2-2h1l-1 4 1 4h-1l-2-2-6 1 2 8h-2l-4-8-8-2z"
    const val Globe = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM3 12h18M12 3c2.5 2.7 3.8 5.7 3.8 9s-1.3 6.3-3.8 9c-2.5-2.7-3.8-5.7-3.8-9S9.5 5.7 12 3z"
    const val Pin = "M12 21s-7-6-7-11a7 7 0 0 1 14 0c0 5-7 11-7 11zM12 7a3 3 0 1 0 0 6 3 3 0 0 0 0-6z"
    const val Battery = "M3 8h15v8H3zM21 11v2M6 10v4M9 10v4"
    const val Cast = "M3 7V5h18v14h-6M3 11a8 8 0 0 1 8 8M3 15a4 4 0 0 1 4 4M3 19h.01"
    const val Settings = "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM12 2v3M12 19v3M4.2 4.2l2.1 2.1M17.7 17.7l2.1 2.1M2 12h3M19 12h3M4.2 19.8l2.1-2.1M17.7 6.3l2.1-2.1"
}

class Tool(val label: String, val icon: String, val action: (LauncherState) -> Unit)

private fun recorder(s: LauncherState) {
    if (!s.openPackage("com.google.android.apps.recorder", "com.android.soundrecorder", "com.sec.android.app.voicenote")) {
        s.openFirst(Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION))
    }
}

private fun calculator(s: LauncherState) {
    if (!s.openPackage("com.google.android.calculator", "com.android.calculator2")) {
        s.openFirst(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR))
    }
}

private fun notes(s: LauncherState) {
    if (!s.openPackage("com.google.android.keep", "com.samsung.android.app.notes", "com.microsoft.office.onenote")) {
        s.toast("Instale o Google Keep para notas rápidas")
    }
}

/** Ferramentas do menu Edge (lado direito). */
val EDGE_TOOLS = listOf(
    Tool("Lanterna", ToolIcons.Torch) { it.toggleTorch() },
    Tool("Câmera", ToolIcons.Camera) { it.openFirst(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) },
    Tool("Captura", ToolIcons.Screenshot) { it.screenshot() },
    Tool("Gravar", ToolIcons.Mic) { recorder(it) },
    Tool("Mapa", ToolIcons.Map) {
        if (!it.openPackage("com.google.android.apps.maps")) it.openFirst(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")))
    },
    Tool("Calculadora", ToolIcons.Calc) { calculator(it) },
    Tool("Alarme", ToolIcons.Alarm) { it.openFirst(Intent(AlarmClock.ACTION_SHOW_ALARMS)) },
    Tool("Timer", ToolIcons.Timer) {
        it.openFirst(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Intent(AlarmClock.ACTION_SHOW_TIMERS) else Intent(AlarmClock.ACTION_SET_TIMER),
            Intent(AlarmClock.ACTION_SET_TIMER),
        )
    },
    Tool("Notas", ToolIcons.Notes) { notes(it) },
    Tool("Ajustes", ToolIcons.Settings) { it.openFirst(Intent(Settings.ACTION_SETTINGS)) },
)

/** Botões extras da central de controle. */
val CONTROL_TOOLS = listOf(
    EDGE_TOOLS[0],
    EDGE_TOOLS[2],
    Tool("Bloquear", ToolIcons.Lock) { it.lockScreen() },
    Tool("Modo avião", ToolIcons.Plane) { it.openFirst(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)) },
    Tool("Internet", ToolIcons.Globe) {
        it.openFirst(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) else Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
        )
    },
    Tool("Localização", ToolIcons.Pin) { it.openFirst(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
    Tool("Economia", ToolIcons.Battery) { it.openFirst(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) },
    Tool("Transmitir", ToolIcons.Cast) { it.openFirst(Intent(Settings.ACTION_CAST_SETTINGS)) },
    EDGE_TOOLS[6],
    EDGE_TOOLS[7],
    EDGE_TOOLS[5],
    EDGE_TOOLS[1],
)

@Composable
fun ToolButton(tool: Tool, state: LauncherState, size: Dp = 52.dp, activeTorch: Boolean = false, onUsed: () -> Unit = {}) {
    val accent = LocalAccent.current
    Column(
        Modifier
            .width(size + 24.dp)
            .clickable {
                tool.action(state)
                onUsed()
            }
            .semantics { contentDescription = tool.label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(size)
                .background(if (activeTorch) Royal.Ivory else Royal.Ivory.copy(alpha = 0.08f), CircleShape)
                .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { LineIcon(tool.icon, if (activeTorch) Royal.Navy else Royal.Ivory, size * 0.42f) }
        Text(
            tool.label,
            style = Royal.small.copy(fontSize = 11.sp, color = Royal.IvoryMuted),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Menu Edge: entra pela borda direita com as ferramentas mais úteis. */
@Composable
fun EdgePanel(state: LauncherState, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    var torch by remember { mutableStateOf(false) }
    var dragged = 0f
    Column(
        modifier
            .glass(RoundedCornerShape(32.dp), fill = Color(0xF00B1220))
            .filete(32.dp, accent.copy(alpha = 0.25f))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onHorizontalDrag = { _, amount -> dragged += amount },
                    onDragEnd = { if (dragged > 60f) state.closeAll() },
                )
            }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("FERRAMENTAS", style = Royal.kicker(accent).copy(fontSize = 9.sp))
        EDGE_TOOLS.forEachIndexed { i, tool ->
            ToolButton(tool, state, 50.dp, activeTorch = i == 0 && torch) {
                if (i == 0) torch = !torch
            }
        }
    }
}

/** Grade de botões redondos da central de controle. */
@Composable
fun ControlGrid(state: LauncherState, columns: Int, modifier: Modifier = Modifier) {
    var torch by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CONTROL_TOOLS.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { tool ->
                    val isTorch = tool === EDGE_TOOLS[0]
                    ToolButton(tool, state, 48.dp, activeTorch = isTorch && torch) {
                        if (isTorch) torch = !torch
                    }
                }
            }
        }
    }
}

/**
 * Alça do menu Edge: um filete dourado discreto no meio da borda direita.
 * Toque nela ou deslize a partir dela para a esquerda.
 */
@Composable
fun EdgeHandle(visible: Boolean, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    if (!visible) return
    val accent = LocalAccent.current
    var dragged = 0f
    Box(
        modifier
            .width(28.dp)
            .height(150.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onOpen() }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        dragged += amount
                    },
                    onDragEnd = { if (dragged < -20f) onOpen() },
                )
            }
            .semantics { contentDescription = "Abrir ferramentas" },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            Modifier
                .padding(end = 5.dp)
                .width(4.dp)
                .height(64.dp)
                .background(accent.copy(alpha = 0.55f), RoundedCornerShape(2.dp)),
        )
    }
}
