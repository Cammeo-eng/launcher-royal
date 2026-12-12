package com.tostes.royal.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tostes.royal.AppEntry
import com.tostes.royal.Calc
import com.tostes.royal.Config
import com.tostes.royal.Contact
import com.tostes.royal.ContactsSource
import com.tostes.royal.Icons
import com.tostes.royal.LauncherState
import com.tostes.royal.LineIcon
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.StatusIcons
import com.tostes.royal.filete
import com.tostes.royal.glass
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ptBR = Locale("pt", "BR")

private fun String.plain(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

const val CONTROL_ICON = "M4 7h9M17 7h3M15 5v4M4 17h3M11 17h9M9 15v4"

// ---------------------------------------------------------------- Barra de menu (modo MacBook)

/** Barra fina no topo, como a do macOS: brasão e menus à esquerda, status e hora à direita. */
@Composable
fun MenuBar(state: LauncherState, now: Long) {
    val accent = LocalAccent.current
    val time = SimpleDateFormat("EEE d 'de' MMM  HH:mm", ptBR).format(Date(now))
        .replace(".", "")
        .replaceFirstChar { it.uppercase() }
    Row(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(Color(0x800B1220))
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Crest(Config.OWNER_NAME.take(1), accent, 24.dp)
        Spacer(Modifier.width(10.dp))
        Text("Royal", style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Royal.Ivory))
        Spacer(Modifier.width(18.dp))
        MenuBarItem("Aplicativos") { state.openDrawer() }
        MenuBarItem("Hoje") { state.dayTab = 0; state.dayPanelOpen = true }
        MenuBarItem("Clima") { state.dayTab = 1; state.dayPanelOpen = true }
        MenuBarItem("Notícias") { state.dayTab = 2; state.dayPanelOpen = true }
        MenuBarItem("Ferramentas") { state.edgeOpen = true }
        MenuBarItem("Editar") { state.editing = true }
        Spacer(Modifier.weight(1f))
        StatusIcons()
        Spacer(Modifier.width(14.dp))
        MenuBarIcon(Icons.Search, "Buscar (Ctrl+Espaço)") { state.openSpotlight() }
        MenuBarIcon(CONTROL_ICON, "Central de controle") { state.notificationsOpen = true }
        Spacer(Modifier.width(8.dp))
        Text(
            time,
            style = Royal.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            modifier = Modifier.clickable { state.dayTab = 0; state.dayPanelOpen = true }.padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(accent.copy(alpha = 0.18f)))
}

@Composable
private fun MenuBarItem(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = Royal.body.copy(fontSize = 13.sp),
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
    )
}

@Composable
private fun MenuBarIcon(path: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { LineIcon(path, Royal.Ivory, 17.dp) }
}

// ---------------------------------------------------------------- Spotlight

private sealed class Hit {
    data class App(val app: AppEntry) : Hit()
    data class Person(val contact: Contact) : Hit()
    data class Math(val result: String) : Hit()
    data class Web(val text: String) : Hit()
}

/** Busca flutuante no centro, como o Spotlight: setas para escolher, Enter para abrir, Esc para fechar. */
@Composable
fun Spotlight(state: LauncherState) {
    val accent = LocalAccent.current
    val focus = remember { FocusRequester() }
    var selected by remember { mutableIntStateOf(0) }
    var contacts by remember { mutableStateOf<List<Contact>>(emptyList()) }
    val context = state.context
    val q = state.query.trim()
    val calc = remember(q) { Calc.evaluate(q) }
    LaunchedEffect(q) {
        delay(120)
        contacts = if (q.length >= 2 && calc == null) ContactsSource.search(context, q, 3) else emptyList()
    }
    val apps = remember(q, state.apps) {
        if (q.isEmpty()) {
            state.recentApps(6).ifEmpty { state.dockApps().take(6) }
        } else {
            val p = q.plain()
            state.apps.filter { it.label.plain().startsWith(p) } +
                state.apps.filter { !it.label.plain().startsWith(p) && it.label.plain().contains(p) }
        }.take(7)
    }
    val hits = buildList {
        calc?.let { add(Hit.Math(it)) }
        apps.forEach { add(Hit.App(it)) }
        contacts.forEach { add(Hit.Person(it)) }
        if (q.isNotEmpty() && calc == null) add(Hit.Web(q))
    }
    val sel = if (hits.isEmpty()) 0 else selected.coerceIn(0, hits.size - 1)

    fun open(hit: Hit) {
        when (hit) {
            is Hit.App -> state.launch(hit.app)
            is Hit.Person -> hit.contact.open(state)
            is Hit.Math -> {
                val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                cm?.setPrimaryClip(android.content.ClipData.newPlainText("Resultado", hit.result))
                state.toast("Resultado copiado")
            }
            is Hit.Web -> state.webSearch(hit.text)
        }
    }

    LaunchedEffect(Unit) {
        try {
            focus.requestFocus()
        } catch (e: Exception) {
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x59000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { state.closeAll() },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .padding(top = 110.dp)
                .widthIn(max = 680.dp)
                .fillMaxWidth(0.62f)
                .glass(RoundedCornerShape(24.dp), fill = Color(0xF20B1220))
                .filete(24.dp, accent.copy(alpha = 0.25f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) {
            Row(
                Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LineIcon(Icons.Search, accent, 24.dp)
                Box(Modifier.weight(1f)) {
                    if (state.query.isEmpty()) {
                        Text("Buscar apps, contatos, contas ou na web", style = Royal.body.copy(fontSize = 22.sp, color = Royal.IvoryDim))
                    }
                    BasicTextField(
                        value = TextFieldValue(state.query, TextRange(state.query.length)),
                        onValueChange = {
                            state.query = it.text
                            selected = 0
                        },
                        singleLine = true,
                        textStyle = Royal.body.copy(fontSize = 22.sp),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focus)
                            .onPreviewKeyEvent { e ->
                                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when (e.key) {
                                    Key.DirectionDown -> { if (hits.isNotEmpty()) selected = (sel + 1) % hits.size; true }
                                    Key.DirectionUp -> { if (hits.isNotEmpty()) selected = (sel - 1 + hits.size) % hits.size; true }
                                    Key.Enter, Key.NumPadEnter -> { hits.getOrNull(sel)?.let { open(it) }; true }
                                    Key.Escape -> { state.closeAll(); true }
                                    else -> false
                                }
                            },
                    )
                }
            }
            if (hits.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(accent.copy(alpha = 0.18f)))
                Column(Modifier.padding(8.dp)) {
                    if (q.isEmpty()) {
                        Text("RECENTES", style = Royal.kicker(accent).copy(fontSize = 10.sp), modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp))
                    }
                    hits.forEachIndexed { i, hit ->
                        val isSel = i == sel
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(if (isSel) accent.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable { open(hit) }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            when (hit) {
                                is Hit.App -> {
                                    Image(hit.app.icon, null, Modifier.size(34.dp))
                                    Text(hit.app.label, style = Royal.body.copy(fontSize = 16.sp), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Aplicativo", style = Royal.small)
                                }
                                is Hit.Person -> {
                                    Box(Modifier.size(34.dp).background(Royal.NavyTile, CircleShape).border(1.dp, accent, CircleShape), contentAlignment = Alignment.Center) {
                                        Text(hit.contact.initials, style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = accent))
                                    }
                                    Text(hit.contact.name, style = Royal.body.copy(fontSize = 16.sp), modifier = Modifier.weight(1f), maxLines = 1)
                                    Text("Contato", style = Royal.small)
                                }
                                is Hit.Math -> {
                                    Text("=", style = TextStyle(fontFamily = Royal.Serif, fontSize = 28.sp, color = accent), modifier = Modifier.width(34.dp))
                                    Text(hit.result, style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 28.sp, color = Royal.Ivory), modifier = Modifier.weight(1f))
                                    Text("Enter copia", style = Royal.small)
                                }
                                is Hit.Web -> {
                                    Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { LineIcon(Icons.Globe, accent, 22.dp) }
                                    Text("Buscar “${hit.text}” na web", style = Royal.body.copy(fontSize = 16.sp), modifier = Modifier.weight(1f), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Royal.Ivory.copy(alpha = 0.04f))
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text("↑↓ escolher", style = Royal.small.copy(fontSize = 11.sp))
                Text("Enter abrir", style = Royal.small.copy(fontSize = 11.sp))
                Text("Esc fechar", style = Royal.small.copy(fontSize = 11.sp))
                Spacer(Modifier.weight(1f))
                Text("Ctrl + / atalhos", style = Royal.small.copy(fontSize = 11.sp, color = accent))
            }
        }
    }
}

// ---------------------------------------------------------------- Atalhos de teclado

val KEYBOARD_SHORTCUTS = listOf(
    "Ctrl + Espaço" to "Buscar (Spotlight)",
    "Começar a digitar" to "Buscar",
    "Ctrl + A" to "Aplicativos",
    "Ctrl + N" to "Notificações e controles",
    "Ctrl + D" to "Painel do dia",
    "Ctrl + E" to "Ferramentas (menu Edge)",
    "Ctrl + L" to "Bloquear a tela",
    "Ctrl + 1 … 9" to "Abrir o app da barra",
    "Ctrl + /" to "Esta lista",
    "Esc" to "Fechar",
)

@Composable
fun ShortcutsHelp(state: LauncherState) {
    val accent = LocalAccent.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x80000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { state.closeAll() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .glass(RoundedCornerShape(24.dp), fill = Color(0xF20B1220))
                .filete(24.dp, accent.copy(alpha = 0.25f))
                .padding(30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("TECLADO", style = Royal.kicker(accent).copy(letterSpacing = 0.24.em))
            Text("Atalhos", style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 34.sp, color = Royal.Ivory))
            Ornament(accent, Modifier.fillMaxWidth().height(10.dp))
            KEYBOARD_SHORTCUTS.forEach { (k, v) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .width(170.dp),
                    ) {
                        Text(
                            k,
                            style = Royal.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            modifier = Modifier
                                .background(Royal.Ivory.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Text(v, style = Royal.body.copy(fontSize = 15.sp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Biblioteca estilo Finder

private val LIBRARY_SECTIONS = listOf("Todos os apps", "Recentes", "Na barra", "Tela inicial", "Instalados há pouco")
private val SORTS = listOf("Nome", "Mais recentes", "Data de instalação")

/** Biblioteca de apps em janela, inspirada no Finder: barra lateral, grade ou lista, ordenação. */
@Composable
fun Library(state: LauncherState, badges: Set<String>) {
    val accent = LocalAccent.current
    val focus = remember { FocusRequester() }
    var sortMenu by remember { mutableStateOf(false) }
    val q = state.query.trim().plain()
    val monthAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60_000L

    val base: List<AppEntry> = when (state.libraryFilter) {
        1 -> state.recent.mapNotNull { state.appFor(it) }
        2 -> state.dockApps()
        3 -> state.homeApps()
        4 -> state.apps.filter { it.installed > monthAgo }.sortedByDescending { it.installed }
        else -> state.apps
    }
    val filtered = if (q.isEmpty()) base else state.apps.filter { it.label.plain().contains(q) }
    val list = when (state.librarySort) {
        1 -> filtered.sortedBy { a -> state.recent.indexOf(a.pkg).let { if (it < 0) Int.MAX_VALUE else it } }
        2 -> filtered.sortedByDescending { it.installed }
        else -> if (state.libraryFilter == 1 || state.libraryFilter == 4) filtered else filtered.sortedBy { it.label.plain() }
    }

    LaunchedEffect(state.focusSearch) {
        if (state.focusSearch) try {
            focus.requestFocus()
        } catch (e: Exception) {
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { state.closeAll() }
            .navigationBarsPadding()
            .padding(horizontal = 56.dp, vertical = 40.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .glass(RoundedCornerShape(24.dp), fill = Color(0xF00B1220))
                .filete(24.dp, accent.copy(alpha = 0.22f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) {
            // Barra de título
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(30.dp)
                        .border(1.dp, accent.copy(alpha = 0.5f), CircleShape)
                        .clickable { state.closeAll() }
                        .semantics { contentDescription = "Fechar" },
                    contentAlignment = Alignment.Center,
                ) { LineIcon(Icons.Close, Royal.IvoryMuted, 13.dp) }
                Text(
                    LIBRARY_SECTIONS[state.libraryFilter],
                    style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, color = Royal.Ivory),
                )
                Text("${list.size} apps", style = Royal.small)
                Spacer(Modifier.weight(1f))
                // Grade / lista
                Row(Modifier.glass(RoundedCornerShape(12.dp)).padding(3.dp)) {
                    ViewToggle(GRID_ICON, "Grade", !state.libraryView) { state.chooseLibraryView(false) }
                    ViewToggle(LIST_ICON, "Lista", state.libraryView) { state.chooseLibraryView(true) }
                }
                Box {
                    Text(
                        "Ordenar: ${SORTS[state.librarySort]}",
                        style = Royal.body.copy(fontSize = 13.sp),
                        modifier = Modifier
                            .glass(RoundedCornerShape(12.dp))
                            .clickable { sortMenu = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        SORTS.forEachIndexed { i, label ->
                            DropdownMenuItem(
                                text = { Text(label, style = Royal.body.copy(fontSize = 14.sp, color = if (i == state.librarySort) accent else Royal.Ivory)) },
                                onClick = {
                                    state.librarySort = i
                                    sortMenu = false
                                },
                            )
                        }
                    }
                }
                Row(
                    Modifier
                        .width(260.dp)
                        .height(38.dp)
                        .glass(RoundedCornerShape(19.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LineIcon(Icons.Search, Royal.IvoryMuted, 15.dp)
                    Box(Modifier.weight(1f)) {
                        if (state.query.isEmpty()) Text("Buscar", style = Royal.body.copy(color = Royal.IvoryDim))
                        BasicTextField(
                            value = TextFieldValue(state.query, TextRange(state.query.length)),
                            onValueChange = { state.query = it.text },
                            singleLine = true,
                            textStyle = Royal.body.copy(fontSize = 14.sp),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focus)
                                .onPreviewKeyEvent { e ->
                                    if (e.type == KeyEventType.KeyDown && (e.key == Key.Enter || e.key == Key.NumPadEnter)) {
                                        list.firstOrNull()?.let { state.launch(it) }
                                        true
                                    } else if (e.type == KeyEventType.KeyDown && e.key == Key.Escape) {
                                        state.closeAll()
                                        true
                                    } else {
                                        false
                                    }
                                },
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(accent.copy(alpha = 0.18f)))
            Row(Modifier.fillMaxSize()) {
                // Barra lateral
                Column(
                    Modifier
                        .width(230.dp)
                        .fillMaxHeight()
                        .background(Royal.Ivory.copy(alpha = 0.03f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("BIBLIOTECA", style = Royal.kicker(accent).copy(fontSize = 10.sp), modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 8.dp))
                    LIBRARY_SECTIONS.forEachIndexed { i, label ->
                        val sel = state.libraryFilter == i && q.isEmpty()
                        Text(
                            label,
                            style = Royal.body.copy(fontSize = 14.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, color = if (sel) Royal.Navy else Royal.Ivory),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (sel) Royal.Ivory else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable {
                                    state.query = ""
                                    state.libraryFilter = i
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Arraste para cima na tela inicial ou use Ctrl + A",
                        style = Royal.small.copy(fontSize = 11.sp),
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Box(Modifier.width(1.dp).fillMaxHeight().background(accent.copy(alpha = 0.12f)))
                if (list.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Text(if (q.isEmpty()) "Nada por aqui ainda." else "Nenhum app com “${state.query}”.", style = Royal.body.copy(color = Royal.IvoryMuted))
                    }
                } else if (state.libraryView) {
                    LazyColumn(Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(12.dp)) {
                        items(list, key = { it.key }) { app -> LibraryRow(state, app, app.pkg in badges) }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(118.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentPadding = PaddingValues(24.dp),
                        verticalArrangement = Arrangement.spacedBy(26.dp),
                    ) {
                        items(list, key = { it.key }) { app ->
                            Box(contentAlignment = Alignment.Center) {
                                AppIcon(app, state, 64.dp, showLabel = true, hasBadge = app.pkg in badges)
                            }
                        }
                    }
                }
            }
        }
    }
}

const val GRID_ICON = "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z"
const val LIST_ICON = "M4 6h16M4 12h16M4 18h16"

@Composable
private fun ViewToggle(path: String, label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .background(if (selected) Royal.Ivory else Color.Transparent, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { LineIcon(path, if (selected) Royal.Navy else Royal.Ivory, 16.dp) }
}

@Composable
private fun LibraryRow(state: LauncherState, app: AppEntry, badge: Boolean) {
    val accent = LocalAccent.current
    val date = if (app.installed > 0) SimpleDateFormat("d 'de' MMM 'de' yyyy", ptBR).format(Date(app.installed)) else "—"
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { state.launch(app) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(app.icon, null, Modifier.size(36.dp))
        Text(app.label, style = Royal.body.copy(fontSize = 15.sp), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (badge) WaxSeal(accent, 11.dp)
        if (state.isInDock(app)) Text("Na barra", style = Royal.small.copy(fontSize = 11.sp, color = accent))
        Text(date, style = Royal.small, modifier = Modifier.width(150.dp))
    }
    Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(1.dp).background(accent.copy(alpha = 0.08f)))
}

