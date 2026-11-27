package com.ketick.karen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
            .background(K.Black)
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
            "${results.size} DIJUMPAI // TEKAN LAMA = MENU",
            style = hud(10.sp, K.Blue),
            modifier = Modifier.padding(vertical = 8.dp),
        )
        LazyColumn(Modifier.weight(1f)) {
            items(results, key = { it.key }) { app -> DrawerRow(app, open) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerRow(app: AppEntry, onOpen: (AppEntry) -> Unit) {
    val ctx = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val pinned = app.key in Store.pinned
    val corner = Store.corners.entries.firstOrNull { it.value == app.key }?.key

    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = { onOpen(app) }, onLongClick = { menu = true })
                .padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
