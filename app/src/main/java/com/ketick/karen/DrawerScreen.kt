package com.ketick.karen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun DrawerScreen(apps: List<AppEntry>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val kb = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    var q by remember { mutableStateOf("") }
    val results = remember(apps, q) { filterApps(apps, q) }

    val open: (AppEntry) -> Unit = { app ->
        kb?.hide()
        Apps.launch(ctx, app.key)
        onClose()
    }

    LaunchedEffect(Unit) {
        if (Store.autoKeyboard) {
            delay(180)
            focus.requestFocus()
            kb?.show()
        }
    }
    LaunchedEffect(q, results) {
        if (Store.autoLaunch && q.isNotBlank() && results.size == 1) open(results[0])
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(overlayBg())
            .blockTouches()
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 18.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(">", style = hud(18.sp, K.Red))
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = q,
                onValueChange = { q = it },
                singleLine = true,
                textStyle = hud(18.sp, K.White),
                cursorBrush = SolidColor(K.Red),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { results.firstOrNull()?.let(open) }),
                modifier = Modifier.weight(1f).focusRequester(focus),
                decorationBox = { inner ->
                    Box {
                        if (q.isEmpty()) Text("CARI APP...", style = hud(18.sp, K.Dim))
                        inner()
                    }
                },
            )
            Text(
                "[X]",
                style = hud(14.sp, K.Dim),
                modifier = Modifier
                    .clickable {
                        kb?.hide()
                        onClose()
                    }
                    .padding(8.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(K.Red.copy(alpha = 0.6f)))
        Text(
            "${results.size} DIJUMPAI // ${Store.drawerLayout.label} // TEKAN LAMA = MENU",
            style = hud(10.sp, K.Blue),
            modifier = Modifier.padding(vertical = 8.dp),
        )

        when {
            Store.drawerLayout == DrawerLayout.GRID -> {
                LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f)) {
                    items(results.size, key = { results[it].key }) { i -> GridCell(results[i], open) }
                }
            }

            Store.drawerLayout == DrawerLayout.ALPHA && q.isBlank() -> {
                val groups = remember(results) { results.groupBy { letterOf(it.label) } }
                LazyColumn(Modifier.weight(1f)) {
                    groups.forEach { (letter, list) ->
                        item(key = "h_$letter") { LetterHeader(letter) }
                        items(list, key = { it.key }) { app -> ListRow(app, open) }
                    }
                }
            }

            else -> {
                LazyColumn(Modifier.weight(1f)) {
                    items(results, key = { it.key }) { app -> ListRow(app, open) }
                }
            }
        }
    }
}

private fun letterOf(label: String): String {
    val c = label.firstOrNull()?.uppercaseChar() ?: '#'
    return if (c.isLetter()) c.toString() else "#"
}

@Composable
private fun LetterHeader(letter: String) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(letter, style = hud(14.sp, K.Red))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(K.Red.copy(alpha = 0.3f)))
    }
}

@Composable
private fun ListRow(app: AppEntry, onOpen: (AppEntry) -> Unit) {
    val pinned = app.key in Store.pinned
    val corner = Store.corners.entries.firstOrNull { it.value == app.key }?.key
    AppTile(app, onOpen, Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = if (Store.showIcons) 7.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (Store.showIcons) {
                AppIcon(app, 34.dp)
                Spacer(Modifier.width(14.dp))
            }
            Text(
                app.label.uppercase(),
                style = hud(16.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (pinned) Text(" PIN", style = hud(10.sp, K.Red))
            if (corner != null) Text(" ${corner.glyph}", style = hud(12.sp, K.Blue))
        }
    }
}

@Composable
private fun GridCell(app: AppEntry, onOpen: (AppEntry) -> Unit) {
    AppTile(app, onOpen, Modifier.padding(4.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (Store.showIcons) {
                AppIcon(app, 48.dp)
            } else {
                Box(
                    Modifier.size(48.dp).border(1.dp, K.Blue.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(app.label.take(2).uppercase(), style = hud(14.sp, K.Blue))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                app.label.uppercase(),
                style = hud(10.sp).copy(letterSpacing = 0.5.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Bekas app: tekan = buka, tekan lama = menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    app: AppEntry,
    onOpen: (AppEntry) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val ctx = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val pinned = app.key in Store.pinned

    Box(modifier.combinedClickable(onClick = { onOpen(app) }, onLongClick = { menu = true })) {
        content()
        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            modifier = Modifier.background(Color(0xFF0A0A0A)),
        ) {
            MenuItem(if (pinned) "NYAHPIN DARI HOME" else "PIN KE HOME") {
                menu = false
                if (!Store.togglePin(app.key)) Apps.toast(ctx, "PIN PENUH (MAX ${Store.MAX_PINNED})")
            }
            MenuItem("SOROK APP") {
                menu = false
                Store.toggleHidden(app.key)
            }
            Corner.entries.forEach { c ->
                MenuItem("BUCU ${c.glyph} ${c.label}", K.Blue) {
                    menu = false
                    Store.setCorner(c, app.key)
                    Apps.toast(ctx, "BUCU ${c.label} > ${app.label.uppercase()}")
                }
            }
            MenuItem("INFO APP") {
                menu = false
                Apps.info(ctx, app.key)
            }
            MenuItem("NYAHPASANG", K.Red) {
                menu = false
                Apps.uninstall(ctx, app.key)
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, color: Color = K.White, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text, style = hud(13.sp, color)) }, onClick = onClick)
}
