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
    val list = if (q.isEmpty()) state.apps else state.apps.filter { it.label.plain().contains(q) }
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

        if (list.isEmpty() && state.query.isNotBlank()) {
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
