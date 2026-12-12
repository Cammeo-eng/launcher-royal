package com.tostes.royal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tostes.royal.Icons
import com.tostes.royal.LauncherState
import com.tostes.royal.LineIcon
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.glass
import com.tostes.royal.filete
import com.tostes.royal.AppCollection
import com.tostes.royal.Calc
import com.tostes.royal.Contact
import com.tostes.royal.ContactsSource
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import java.text.Normalizer

private fun String.plain(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

/** Todos os apps: grade simples em ordem alfabética, com busca. */
@Composable
fun AppDrawer(state: LauncherState, landscape: Boolean, badges: Set<String>) {
    val accent = LocalAccent.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val q = state.query.trim().plain()
    val byCollection = if (state.collection == AppCollection.All) state.apps else state.apps.filter { it.collection == state.collection }
    val list = if (q.isEmpty()) byCollection else state.apps.filter { it.label.plain().contains(q) }
    val available = remember(state.apps) {
        listOf(AppCollection.All) + AppCollection.values().filter { c -> c != AppCollection.All && state.apps.any { it.collection == c } }
    }
    val calc = remember(state.query) { Calc.evaluate(state.query) }
    var contacts by remember { mutableStateOf<List<Contact>>(emptyList()) }
    val context = state.context
    LaunchedEffect(state.query) {
        delay(150)
        contacts = if (state.query.trim().length >= 2 && calc == null) ContactsSource.search(context, state.query.trim()) else emptyList()
    }
    val hPad = if (landscape) 96.dp else 48.dp

    // Puxar a lista para baixo quando ela já está no topo fecha a gaveta.
    val pullToClose = remember {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f) {
                    pulled += available.y
                    if (pulled > 220f) {
                        pulled = 0f
                        state.closeAll()
                    }
                } else if (consumed.y != 0f) {
                    pulled = 0f
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(state.focusSearch) {
        if (state.focusSearch) {
            try {
                focus.requestFocus()
            } catch (e: Exception) {
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(top = if (landscape) 40.dp else 56.dp),
    ) {
        val title = @Composable {
            Column {
                Text("BIBLIOTECA", style = Royal.kicker(accent).copy(fontSize = 12.sp, letterSpacing = 0.24.em))
                Text(
                    "Todos os apps",
                    style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 48.sp, lineHeight = 52.sp, color = Royal.Ivory),
                )
            }
        }
        val search = @Composable { m: Modifier ->
            Row(
                m
                    .height(44.dp)
                    .glass(RoundedCornerShape(22.dp))
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LineIcon(Icons.Search, Royal.Ivory, 18.dp)
                Box(Modifier.weight(1f)) {
                    if (state.query.isEmpty()) Text("Buscar app", style = Royal.body.copy(fontSize = 14.sp, color = Royal.IvoryDim))
                    BasicTextField(
                        value = TextFieldValue(state.query, TextRange(state.query.length)),
                        onValueChange = { state.query = it.text },
                        singleLine = true,
                        textStyle = Royal.body.copy(fontSize = 14.sp),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            keyboard?.hide()
                            val first = list.firstOrNull()
                            if (first != null) state.launch(first) else if (state.query.isNotBlank()) state.webSearch(state.query)
                        }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                if (state.query.isNotEmpty()) {
                    Box(Modifier.clickable { state.query = "" }.padding(4.dp)) {
                        LineIcon(Icons.Close, Royal.IvoryDim, 16.dp)
                    }
                }
            }
        }

        if (landscape) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = hPad),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                title()
                search(Modifier.width(380.dp))
            }
        } else {
            Column(Modifier.padding(horizontal = hPad), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                title()
                search(Modifier.fillMaxWidth())
            }
        }

        Spacer(Modifier.height(26.dp))
        Box(
            Modifier
                .padding(horizontal = hPad)
                .fillMaxWidth()
                .height(1.dp)
                .background(accent.copy(alpha = 0.28f)),
        )

        if (state.query.isBlank() && available.size > 2) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = hPad)
                    .padding(top = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                available.forEach { c ->
                    val selected = state.collection == c
                    val shape = RoundedCornerShape(20.dp)
                    Box(
                        (if (selected) Modifier.background(Royal.Ivory, shape).border(1.dp, accent, shape) else Modifier.glass(shape))
                            .clickable { state.collection = c }
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                    ) {
                        Text(
                            c.title,
                            style = TextStyle(
                                fontFamily = Royal.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                color = if (selected) Royal.Navy else Royal.Ivory,
                            ),
                        )
                    }
                }
            }
        }

        if (calc != null) {
            Row(
                Modifier
                    .padding(horizontal = hPad)
                    .padding(top = 24.dp)
                    .glass(RoundedCornerShape(22.dp))
                    .filete(22.dp, accent.copy(alpha = 0.25f))
                    .clickable {
                        val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("Resultado", calc))
                        state.toast("Resultado copiado")
                    }
                    .padding(horizontal = 26.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("=", style = TextStyle(fontFamily = Royal.Serif, fontSize = 34.sp, color = accent))
                Text(calc, style = TextStyle(fontFamily = Royal.Serif, fontWeight = FontWeight.Medium, fontSize = 40.sp, color = Royal.Ivory))
                Text("TOQUE PARA COPIAR", style = Royal.kicker(Royal.IvoryDim))
            }
        }

        if (contacts.isNotEmpty()) {
            Row(
                Modifier
                    .padding(horizontal = hPad)
                    .padding(top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                contacts.forEach { ContactBubble(it, state, 52) }
            }
        }

        if (list.isEmpty() && state.query.isNotBlank() && calc == null) {
            Row(
                Modifier
                    .padding(horizontal = hPad, vertical = 40.dp)
                    .glass(RoundedCornerShape(22.dp))
                    .clickable { state.webSearch(state.query) }
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LineIcon(Icons.Globe, accent, 20.dp)
                Text("Buscar “${state.query}” na web", style = Royal.body.copy(fontSize = 15.sp))
            }
            Spacer(Modifier.weight(1f))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (landscape) 8 else 5),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(pullToClose),
                contentPadding = PaddingValues(start = hPad, end = hPad, top = 40.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(34.dp),
            ) {
                items(list, key = { it.key }) { app ->
                    Box(contentAlignment = Alignment.Center) {
                        AppIcon(app, state, 62.dp, showLabel = true, hasBadge = app.pkg in badges)
                    }
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clickable { state.closeAll() }
                .padding(top = 8.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .background(Royal.Ivory.copy(alpha = 0.55f), RoundedCornerShape(2.dp)),
            )
            Text("DESLIZE PARA FECHAR", style = Royal.kicker(Royal.IvoryDim))
        }
    }
}
