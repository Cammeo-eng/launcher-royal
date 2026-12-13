package com.tostes.royal.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tostes.royal.AppRepository
import com.tostes.royal.Folder
import com.tostes.royal.LauncherState
import com.tostes.royal.LocalAccent
import com.tostes.royal.Royal
import com.tostes.royal.filete
import com.tostes.royal.glass

/** Ícone de pasta: quadrado de vidro com as miniaturas dos 4 primeiros apps. */
@Composable
fun FolderIcon(
    folder: Folder,
    state: LauncherState,
    size: Dp,
    hasBadge: Boolean,
    modifier: Modifier = Modifier,
    editing: Boolean = false,
) {
    val accent = LocalAccent.current
    val apps = folder.apps.mapNotNull { state.appFor(it) }.take(4)
    Column(
        modifier
            .width(size + 34.dp)
            .clickable(enabled = !editing) { state.openFolderId = folder.id },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(size)
                .wiggle(editing, folder.id.hashCode())
                .glass(RoundedCornerShape(size * AppRepository.ICON_CORNER), fill = Royal.Ivory.copy(alpha = 0.12f))
                .padding(size * 0.14f),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(size * 0.06f)) {
                apps.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(size * 0.06f)) {
                        row.forEach { Image(it.icon, null, Modifier.size(size * 0.33f)) }
                    }
                }
            }
            if (hasBadge) {
                WaxSeal(accent, 13.dp, Modifier.align(Alignment.TopEnd))
            }
        }
        Text(
            folder.name,
            style = Royal.body.copy(fontSize = 12.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** Pasta aberta: cartão de vidro com nome editável e os apps dentro. */
@Composable
fun FolderOverlay(state: LauncherState, badges: Set<String>) {
    val accent = LocalAccent.current
    val folder = state.openFolderId?.let { state.folders[it] } ?: return
    var name by remember(folder.id) { mutableStateOf(folder.name) }
    val apps = folder.apps.mapNotNull { state.appFor(it) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x80000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                state.renameFolder(folder.id, name)
                state.openFolderId = null
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.8f)
                .glass(RoundedCornerShape(30.dp), fill = Color(0xF20B1220))
                .filete(30.dp, accent.copy(alpha = 0.25f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicTextField(
                value = name,
                onValueChange = { name = it.take(24) },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = Royal.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 30.sp,
                    color = Royal.Ivory,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { state.renameFolder(folder.id, name) }),
                modifier = Modifier.fillMaxWidth(),
            )
            Ornament(accent, Modifier.width(180.dp).padding(vertical = 2.dp).size(width = 180.dp, height = 10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                apps.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { app ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                AppIcon(app, state, 62.dp, showLabel = true, hasBadge = app.pkg in badges)
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Text(
                "Segure um app e toque em “Tirar da pasta” para devolvê-lo à tela inicial",
                style = Royal.small.copy(fontSize = 11.sp),
                textAlign = TextAlign.Center,
            )
        }
    }
}
