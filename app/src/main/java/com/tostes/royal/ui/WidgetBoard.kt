package com.tostes.royal.ui

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.tostes.royal.AppRepository
import com.tostes.royal.LauncherState
import com.tostes.royal.LocalAccent
import com.tostes.royal.PlacedWidget
import com.tostes.royal.Royal
import com.tostes.royal.filete
import com.tostes.royal.glass
import kotlin.math.roundToInt

/** Segunda página da tela inicial: seus widgets de verdade, em uma ou duas colunas. */
@Composable
fun WidgetBoard(state: LauncherState, landscape: Boolean) {
    val accent = LocalAccent.current
    val placed = state.widgets.placed.value
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = if (landscape) 58.dp else 40.dp, start = 48.dp, end = 48.dp, bottom = 140.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("SEUS WIDGETS", style = Royal.kicker(accent).copy(fontSize = 12.sp, letterSpacing = 0.24.em))
                Text(
                    "Painel",
                    style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 44.sp, color = Royal.Ivory),
                )
            }
            Text(
                "+ Adicionar widget",
                style = Royal.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Royal.Navy),
                modifier = Modifier
                    .background(accent, RoundedCornerShape(20.dp))
                    .clickable { state.widgetPickerOpen = true }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
        Spacer(Modifier.height(22.dp))
        if (placed.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .glass(RoundedCornerShape(24.dp))
                    .filete(24.dp, accent.copy(alpha = 0.2f))
                    .clickable { state.widgetPickerOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Seu painel está vazio", style = TextStyle(fontFamily = Royal.Serif, fontSize = 26.sp, color = Royal.Ivory))
                    Text("Toque para escolher widgets do Google Agenda, Spotify, Keep, clima…", style = Royal.small)
                }
            }
            return@Column
        }
        val columns = if (landscape) 2 else 1
        Row(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            for (c in 0 until columns) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    placed.filterIndexed { i, _ -> i % columns == c }.forEach { w ->
                        key(w.id) { HostedWidget(state, w) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HostedWidget(state: LauncherState, w: PlacedWidget) {
    val accent = LocalAccent.current
    val info = remember(w.id) { state.widgets.info(w.id) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(w.heightDp.dp)
                .glass(RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp)),
        ) {
            if (info == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Widget indisponível", style = Royal.small)
                }
            } else {
                val wDp = maxWidth.value.roundToInt()
                val hDp = w.heightDp
                AndroidView(
                    factory = { ctx ->
                        (state.widgets.host.createView(ctx, w.id, info) as AppWidgetHostView).apply {
                            setPadding(0, 0, 0, 0)
                        }
                    },
                    update = { view ->
                        @Suppress("DEPRECATION")
                        view.updateAppWidgetSize(null, wDp, hDp, wDp, hDp)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (state.editing) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallChip("Menor") { state.widgets.resize(w.id, -40) }
                SmallChip("Maior") { state.widgets.resize(w.id, 40) }
                SmallChip("Subir") {
                    val i = state.widgets.placed.value.indexOfFirst { it.id == w.id }
                    state.widgets.move(w.id, i - 1)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "Remover",
                    style = Royal.small.copy(color = accent),
                    modifier = Modifier.clickable { state.widgets.remove(w.id) }.padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun SmallChip(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = Royal.small.copy(color = Royal.Ivory),
        modifier = Modifier
            .glass(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

/** Escolher um widget: lista por app, com a pré-visualização que cada app fornece. */
@Composable
fun WidgetPicker(state: LauncherState) {
    val accent = LocalAccent.current
    val context = state.context
    val providers = remember { state.widgets.providers() }
    val density = context.resources.displayMetrics.density
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { state.widgetPickerOpen = false },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(0.86f)
                .padding(vertical = 40.dp)
                .navigationBarsPadding()
                .glass(RoundedCornerShape(28.dp), fill = Color(0xF50B1220))
                .filete(28.dp, accent.copy(alpha = 0.25f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) {
            Column(Modifier.padding(start = 28.dp, end = 28.dp, top = 26.dp, bottom = 14.dp)) {
                Text("WIDGETS", style = Royal.kicker(accent).copy(letterSpacing = 0.24.em))
                Text("Escolha um widget", style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 32.sp, color = Royal.Ivory))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(accent.copy(alpha = 0.18f)))
            if (providers.isEmpty()) {
                Text("Nenhum app instalado oferece widgets.", style = Royal.body.copy(color = Royal.IvoryMuted), modifier = Modifier.padding(28.dp))
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(providers, key = { it.provider.flattenToString() }) { p ->
                    PickerRow(state, p, density)
                }
            }
        }
    }
}

@Composable
private fun PickerRow(state: LauncherState, p: AppWidgetProviderInfo, density: Float) {
    val context = state.context
    val appIcon = remember(p.provider.packageName) { AppRepository.iconFor(context, p.provider.packageName) }
    val preview: ImageBitmap? = remember(p.provider) {
        try {
            p.loadPreviewImage(context, 0)?.let { d -> with(AppRepository) { d.toImage(220) } }
        } catch (e: Exception) {
            null
        }
    }
    val label = remember(p.provider) { p.loadLabel(context.packageManager) ?: "" }
    val appLabel = remember(p.provider.packageName) { AppRepository.labelFor(context, p.provider.packageName) }
    val wDp = (p.minWidth / density).roundToInt()
    val hDp = (p.minHeight / density).roundToInt()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                state.widgetPickerOpen = false
                state.page = 1
                state.pageRequest = 1
                state.widgets.add(p)
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier
                .size(width = 110.dp, height = 74.dp)
                .background(Royal.Ivory.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                .border(1.dp, Royal.GlassBorder, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            when {
                preview != null -> Image(preview, null, Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit)
                appIcon != null -> Image(appIcon, null, Modifier.size(40.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(appLabel.uppercase(), style = Royal.kicker(LocalAccent.current).copy(fontSize = 10.sp), maxLines = 1)
            Text(label, style = Royal.body.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("aprox. ${wDp} × ${hDp}", style = Royal.small.copy(fontSize = 11.sp))
        }
        Box(Modifier.width(4.dp))
    }
}
