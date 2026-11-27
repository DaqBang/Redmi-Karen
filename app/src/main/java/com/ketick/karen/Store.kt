package com.ketick.karen

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Empat bucu skrin untuk gestur "tarik dari bucu". */
enum class Corner(val label: String, val glyph: String) {
    TL("ATAS KIRI", "◤"),
    TR("ATAS KANAN", "◥"),
    BL("BAWAH KIRI", "◣"),
    BR("BAWAH KANAN", "◢"),
}

enum class NavMode(val label: String) { GESTURE("GESTUR"), BUTTON("BUTANG") }
enum class WallMode(val label: String) { BLACK("HITAM OLED"), SYSTEM("WALLPAPER SISTEM"), CUSTOM("GAMBAR SENDIRI") }
enum class DrawerLayout(val label: String) { LIST("SENARAI"), GRID("GRID"), ALPHA("ABJAD") }
enum class DrawerAnim(val label: String) { VERTICAL("MENEGAK"), HORIZONTAL("MENDATAR"), FADE("PUDAR"), ZOOM("ZUM") }

/** Semua tetapan launcher. Nilai ialah Compose state, jadi UI auto-kemas kini. */
object Store {
    private lateinit var sp: SharedPreferences

    const val MAX_PINNED = 8

    /** Kunci app = "package/activity". */
    val hidden = mutableStateListOf<String>()
    val pinned = mutableStateListOf<String>()
    val corners = mutableStateMapOf<Corner, String>()

    var scan by mutableStateOf(true)
    var haptics by mutableStateOf(true)
    var autoKeyboard by mutableStateOf(true)
    var autoLaunch by mutableStateOf(false)
    var pullNotif by mutableStateOf(true)
    var lat by mutableStateOf(3.139)
    var lon by mutableStateOf(101.6869)
    var place by mutableStateOf("KL")

    var navMode by mutableStateOf(NavMode.GESTURE)
    var wallMode by mutableStateOf(WallMode.BLACK)
    var wallDim by mutableStateOf(40)
    /** Naik setiap kali gambar wallpaper baru dipilih (tidak disimpan). */
    var wallVersion by mutableStateOf(0)
    var brackets by mutableStateOf(false)
    var drawerLayout by mutableStateOf(DrawerLayout.LIST)
    var drawerAnim by mutableStateOf(DrawerAnim.VERTICAL)
    var showIcons by mutableStateOf(true)
    var monoIcons by mutableStateOf(false)

    fun init(ctx: Context) {
        if (::sp.isInitialized) return
        sp = ctx.getSharedPreferences("karen", Context.MODE_PRIVATE)
        hidden.addAll(list("hidden"))
        pinned.addAll(list("pinned"))
        Corner.entries.forEach { c ->
            sp.getString("corner_${c.name}", null)?.let { corners[c] = it }
        }
        scan = sp.getBoolean("scan", true)
        haptics = sp.getBoolean("haptics", true)
        autoKeyboard = sp.getBoolean("autoKeyboard", true)
        autoLaunch = sp.getBoolean("autoLaunch", false)
        pullNotif = sp.getBoolean("pullNotif", true)
        lat = sp.getString("lat", null)?.toDoubleOrNull() ?: 3.139
        lon = sp.getString("lon", null)?.toDoubleOrNull() ?: 101.6869
        place = sp.getString("place", null) ?: "KL"
        navMode = enumPref("navMode", NavMode.GESTURE)
        wallMode = enumPref("wallMode", WallMode.BLACK)
        wallDim = sp.getInt("wallDim", 40)
        brackets = sp.getBoolean("brackets", false)
        drawerLayout = enumPref("drawerLayout", DrawerLayout.LIST)
        drawerAnim = enumPref("drawerAnim", DrawerAnim.VERTICAL)
        showIcons = sp.getBoolean("showIcons", true)
        monoIcons = sp.getBoolean("monoIcons", false)
    }

    private inline fun <reified T : Enum<T>> enumPref(key: String, def: T): T =
        sp.getString(key, null)?.let { v -> enumValues<T>().firstOrNull { it.name == v } } ?: def

    private fun list(key: String): List<String> =
        (sp.getString(key, "") ?: "").split("\n").filter { it.isNotBlank() }

    /** Ubah tetapan kemudian simpan. */
    fun edit(block: Store.() -> Unit) {
        block()
        save()
    }

    private fun save() {
        val e = sp.edit()
        e.putString("hidden", hidden.joinToString("\n"))
        e.putString("pinned", pinned.joinToString("\n"))
        Corner.entries.forEach { c ->
            val v = corners[c]
            if (v == null) e.remove("corner_${c.name}") else e.putString("corner_${c.name}", v)
        }
        e.putBoolean("scan", scan)
        e.putBoolean("haptics", haptics)
        e.putBoolean("autoKeyboard", autoKeyboard)
        e.putBoolean("autoLaunch", autoLaunch)
        e.putBoolean("pullNotif", pullNotif)
        e.putString("lat", lat.toString())
        e.putString("lon", lon.toString())
        e.putString("place", place)
        e.putString("navMode", navMode.name)
        e.putString("wallMode", wallMode.name)
        e.putInt("wallDim", wallDim)
        e.putBoolean("brackets", brackets)
        e.putString("drawerLayout", drawerLayout.name)
        e.putString("drawerAnim", drawerAnim.name)
        e.putBoolean("showIcons", showIcons)
        e.putBoolean("monoIcons", monoIcons)
        e.apply()
    }

    fun toggleHidden(key: String) = edit {
        if (key in hidden) {
            hidden.remove(key)
        } else {
            hidden.add(key)
            pinned.remove(key)
        }
    }

    /** Pulangkan false jika slot pin sudah penuh. */
    fun togglePin(key: String): Boolean {
        if (key in pinned) {
            edit { pinned.remove(key) }
            return true
        }
        if (pinned.size >= MAX_PINNED) return false
        edit { pinned.add(key) }
        return true
    }

    fun setCorner(c: Corner, key: String?) = edit {
        if (key == null) corners.remove(c) else corners[c] = key
    }
}
