package com.ketick.karen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(apps: List<AppEntry>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    val byKey = remember(apps) { apps.associateBy { it.key } }
    var picking by remember { mutableStateOf<Corner?>(null) }
    var latS by remember { mutableStateOf(Store.lat.toString()) }
    var lonS by remember { mutableStateOf(Store.lon.toString()) }
    var placeS by remember { mutableStateOf(Store.place) }
    val scope = rememberCoroutineScope()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                if (Wall.import(ctx, uri)) {
                    Store.edit {
                        wallMode = WallMode.CUSTOM
                        wallVersion++
                    }
                    Apps.toast(ctx, "WALLPAPER DITUKAR")
                } else {
                    Apps.toast(ctx, "GAGAL BACA GAMBAR")
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(overlayBg()).blockTouches()) {
        LazyColumn(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("CFG // KAREN", style = hud(16.sp, K.Red))
                    Spacer(Modifier.weight(1f))
                    Text(
                        "[X]",
                        style = hud(14.sp, K.Dim),
                        modifier = Modifier.clickable { onClose() }.padding(8.dp),
                    )
                }
            }

            item { Section("TEMA") }
            item {
                ChoiceRow("TEMA", Store.theme, ThemeMode.entries, { it.label }) { v -> Store.applyTheme(v) }
            }
            item {
                Note(
                    when (Store.theme) {
                        ThemeMode.KAREN -> "HUD Karen: merah-biru-hitam, imbasan, jam dot-matrix."
                        ThemeMode.NOTHING -> "Monokrom, titik merah, widget bulat, ikon mono, dock. 4 pin pertama = dock."
                        ThemeMode.IOS -> "Widget kaca, ikon squircle, carian, dock kabur. 4 pin pertama = dock."
                    } + " Tekan lama ruang kosong di home = CFG. UI sistem (status bar, notifikasi, Settings) " +
                        "hanya boleh ditukar melalui app Tema HyperOS.",
                )
            }

            item { Section("LAUNCHER") }
            item { ActionRow("JADIKAN LAUNCHER UTAMA") { Apps.openHomeSettings(ctx) } }

            item { Section("NAVIGASI") }
            item {
                ChoiceRow("MOD NAVIGASI", Store.navMode, NavMode.entries, { it.label }) { v ->
                    Store.edit { navMode = v }
                }
            }
            item {
                Note(
                    if (Store.navMode == NavMode.GESTURE) "Swipe atas/bawah di home. Gestur bucu kekal aktif."
                    else "Butang APP / NOTIF / CFG di bawah home. Swipe dimatikan, gestur bucu kekal aktif.",
                )
            }

            item { Section("WALLPAPER") }
            item {
                ChoiceRow("JENIS", Store.wallMode, WallMode.entries, { it.label }) { v ->
                    Store.edit { wallMode = v }
                }
            }
            if (Store.wallMode == WallMode.CUSTOM) {
                item {
                    ActionRow("PILIH GAMBAR DARI GALERI") {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
            }
            if (Store.wallMode != WallMode.BLACK) {
                item {
                    ChoiceRow("GELAP", Store.wallDim, listOf(0, 20, 40, 60, 80), { "$it%" }) { v ->
                        Store.edit { wallDim = v }
                    }
                }
            }

            item { Section("DRAWER") }
            item {
                ChoiceRow("SUSUNAN", Store.drawerLayout, DrawerLayout.entries, { it.label }) { v ->
                    Store.edit { drawerLayout = v }
                }
            }
            item {
                ChoiceRow("PERALIHAN", Store.drawerAnim, DrawerAnim.entries, { it.label }) { v ->
                    Store.edit { drawerAnim = v }
                }
            }
            item {
                if (Store.drawerAnim == DrawerAnim.HORIZONTAL) Note("Mod MENDATAR: swipe kiri di home juga buka drawer.")
            }
            item {
                ToggleRow("TUNJUK IKON APP", Store.showIcons) { v -> Store.edit { showIcons = v } }
            }
            if (Store.showIcons) {
                item {
                    ToggleRow("IKON MONOKROM", Store.monoIcons) { v -> Store.edit { monoIcons = v } }
                }
            }

            item { Section("GESTUR BUCU") }
            item { Note("Tarik dari bucu skrin ke tengah untuk buka app. Bucu kosong = tak aktif.") }
            items(Corner.entries) { c ->
                val label = Store.corners[c]?.let { byKey[it]?.label?.disp() ?: "APP HILANG" } ?: "TIADA"
                ValueRow("${c.glyph} ${c.label}", label) { picking = c }
            }

            item { Section("GESTUR LAIN") }
            item { Note("Swipe atas = senarai app (tetap).") }
            item {
                ToggleRow("SWIPE BAWAH = NOTIFIKASI", Store.pullNotif) { v -> Store.edit { pullNotif = v } }
            }
            item {
                ToggleRow("GETARAN (HAPTIK)", Store.haptics) { v -> Store.edit { haptics = v } }
            }

            item { Section("CARIAN") }
            item {
                ToggleRow("PAPAN KEKUNCI AUTO", Store.autoKeyboard) { v -> Store.edit { autoKeyboard = v } }
            }
            item {
                ToggleRow("AUTO BUKA BILA 1 HASIL", Store.autoLaunch) { v -> Store.edit { autoLaunch = v } }
            }

            if (Store.theme == ThemeMode.KAREN) item { Section("PAPARAN") }
            if (Store.theme == ThemeMode.KAREN) {
                item {
                    ToggleRow("ANIMASI IMBASAN", Store.scan) { v -> Store.edit { scan = v } }
                }
                item {
                    ToggleRow("GARIS BUCU (BRACKET)", Store.brackets) { v -> Store.edit { brackets = v } }
                }
            }

            item { Section("CUACA") }
            item { HudField("LATITUD", latS, KeyboardType.Decimal) { latS = it } }
            item { HudField("LONGITUD", lonS, KeyboardType.Decimal) { lonS = it } }
            item { HudField("NAMA TEMPAT", placeS, KeyboardType.Text) { placeS = it } }
            item {
                ActionRow("SIMPAN LOKASI") {
                    val la = latS.toDoubleOrNull()
                    val lo = lonS.toDoubleOrNull()
                    if (la == null || lo == null || la !in -90.0..90.0 || lo !in -180.0..180.0) {
                        Apps.toast(ctx, "KOORDINAT TAK SAH")
                    } else {
                        Store.edit {
                            lat = la
                            lon = lo
                            place = placeS.ifBlank { "?" }
                        }
                        Apps.toast(ctx, "LOKASI DISIMPAN")
                    }
                }
            }

            item { Section("APP TERSEMBUNYI (${Store.hidden.size})") }
            if (Store.hidden.isEmpty()) {
                item { Note("Tiada. Tekan lama app dalam senarai > SOROK APP.") }
            }
            items(Store.hidden.toList(), key = { it }) { key ->
                ValueRow(byKey[key]?.label?.disp() ?: Apps.pkgOf(key), "TUNJUK") {
                    Store.toggleHidden(key)
                }
            }
            if (Store.hidden.isNotEmpty()) {
                item {
                    ActionRow("SALIN ARAHAN ADB (BUANG BLOATWARE)") {
                        val cmds = Store.hidden.map { Apps.pkgOf(it) }.distinct()
                            .joinToString("\n") { "adb shell pm uninstall -k --user 0 $it" }
                        clip.setText(AnnotatedString(cmds))
                        Apps.toast(ctx, "DISALIN")
                    }
                }
                item {
                    Note(
                        "Launcher tak boleh buang app sistem sendiri. Tampal arahan dalam Termux (adb). " +
                            "Pulihkan: adb shell cmd package install-existing <package>",
                    )
                }
            }

            item { Section("MODUL KHAS") }
            item { Note("SLOT KOSONG // ciri khas baru akan ditambah di sini.") }

            item {
                Spacer(Modifier.height(24.dp))
                Text("KAREN LAUNCHER v0.3 // KETICK", style = hud(10.sp, K.Dim))
                Spacer(Modifier.height(40.dp))
            }
        }

        picking?.let { c ->
            AppPicker(
                apps = apps,
                title = "${c.glyph} ${c.label}",
                onPick = { key ->
                    Store.setCorner(c, key)
                    picking = null
                },
                onDismiss = { picking = null },
            )
        }
    }
}

@Composable
private fun Section(title: String) {
    Column(Modifier.padding(top = 22.dp, bottom = 6.dp)) {
        Text("// $title", style = hud(12.sp, K.Red))
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(K.Red.copy(alpha = 0.35f)))
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = hud(11.sp, K.Dim).copy(letterSpacing = 0.5.sp), modifier = Modifier.padding(vertical = 4.dp))
}

@Composable
private fun ActionRow(text: String, onClick: () -> Unit) {
    Text(
        "> $text",
        style = hud(14.sp, K.White),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
    )
}

@Composable
private fun ValueRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = hud(14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(value, style = hud(12.sp, K.Blue), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Tekan untuk kitar pilihan seterusnya. */
@Composable
private fun <T> ChoiceRow(label: String, value: T, options: List<T>, name: (T) -> String, onChange: (T) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                val i = options.indexOf(value)
                onChange(options[(i + 1) % options.size])
            }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = hud(14.sp), modifier = Modifier.weight(1f))
        Text("[${name(value)}]", style = hud(13.sp, K.Blue))
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = hud(14.sp), modifier = Modifier.weight(1f))
        Text(if (value) "[ON ]" else "[OFF]", style = hud(13.sp, if (value) K.Blue else K.Dim))
    }
}

@Composable
private fun HudField(label: String, value: String, type: KeyboardType, onChange: (String) -> Unit) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Text(label, style = hud(10.sp, K.Dim))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = hud(15.sp, K.White),
            cursorBrush = SolidColor(K.Red),
            keyboardOptions = KeyboardOptions(keyboardType = type),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(K.Blue.copy(alpha = 0.5f)))
    }
}

@Composable
fun AppPicker(
    apps: List<AppEntry>,
    title: String,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var q by remember { mutableStateOf("") }
    val res = remember(apps, q) { filterApps(apps, q) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .background(K.Black)
                .border(1.dp, K.Red)
                .padding(14.dp),
        ) {
            Text("PILIH APP // $title", style = hud(13.sp, K.Red))
            Spacer(Modifier.height(10.dp))
            BasicTextField(
                value = q,
                onValueChange = { q = it },
                singleLine = true,
                textStyle = hud(15.sp, K.White),
                cursorBrush = SolidColor(K.Red),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box {
                        if (q.isEmpty()) Text("> CARI...", style = hud(15.sp, K.Dim))
                        inner()
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(K.Blue.copy(alpha = 0.5f)))
            LazyColumn(Modifier.weight(1f, fill = false)) {
                item {
                    Text(
                        "— TIADA (MATIKAN BUCU) —",
                        style = hud(14.sp, K.Dim),
                        modifier = Modifier.fillMaxWidth().clickable { onPick(null) }.padding(vertical = 11.dp),
                    )
                }
                items(res, key = { it.key }) { a ->
                    Text(
                        a.label.disp(),
                        style = hud(15.sp, Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().clickable { onPick(a.key) }.padding(vertical = 11.dp),
                    )
                }
            }
        }
    }
}
