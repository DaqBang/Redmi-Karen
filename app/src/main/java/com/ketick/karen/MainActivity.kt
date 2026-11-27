package com.ketick.karen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { HOME, DRAWER, SETTINGS }

class MainActivity : ComponentActivity() {

    private val screen = mutableStateOf(Screen.HOME)
    private val apps = mutableStateOf<List<AppEntry>>(emptyList())

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        // Wallpaper sistem: window mesti minta sistem lukis wallpaper di belakang.
        lifecycleScope.launch {
            snapshotFlow { Store.wallMode }.collect { m ->
                if (m == WallMode.SYSTEM) window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, pkgReceiver, filter, ContextCompat.RECEIVER_EXPORTED)

        setContent {
            KarenTheme { Root(screen, apps.value) }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        unregisterReceiver(pkgReceiver)
        super.onDestroy()
    }

    /** Butang Home ditekan semasa launcher dibuka: balik ke skrin utama. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        screen.value = Screen.HOME
    }

    private fun refresh() {
        lifecycleScope.launch {
            apps.value = withContext(Dispatchers.IO) { Apps.load(this@MainActivity) }
        }
    }
}

@Composable
private fun Root(screen: MutableState<Screen>, all: List<AppEntry>) {
    val visible = remember(all, Store.hidden.toList()) { all.filter { it.key !in Store.hidden } }

    // Launcher tak pernah "keluar" dengan butang back.
    BackHandler(enabled = true) { screen.value = Screen.HOME }

    val theme = Store.theme
    // iOS: kaburkan home bila drawer/CFG dibuka.
    val blurOn = theme == ThemeMode.IOS && screen.value != Screen.HOME
    val blur by animateDpAsState(if (blurOn) 28.dp else 0.dp, label = "blur")

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().blur(blur)) {
            WallpaperLayer()
            if (theme != ThemeMode.IOS) HudBackground(brackets = Store.brackets && theme == ThemeMode.KAREN)
            if (Store.scan && theme == ThemeMode.KAREN) ScanLine()

            HomeScreen(
                apps = all,
                active = screen.value == Screen.HOME,
                onDrawer = { screen.value = Screen.DRAWER },
                onSettings = { screen.value = Screen.SETTINGS },
            )
        }

        AnimatedVisibility(
            visible = screen.value == Screen.DRAWER,
            enter = drawerEnter(Store.drawerAnim),
            exit = drawerExit(Store.drawerAnim),
        ) {
            DrawerScreen(visible) { screen.value = Screen.HOME }
        }

        AnimatedVisibility(
            visible = screen.value == Screen.SETTINGS,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SettingsScreen(all) { screen.value = Screen.HOME }
        }
    }
}

private fun drawerEnter(a: DrawerAnim): EnterTransition = when (a) {
    DrawerAnim.VERTICAL -> slideInVertically { it / 3 } + fadeIn()
    DrawerAnim.HORIZONTAL -> slideInHorizontally { it } + fadeIn()
    DrawerAnim.FADE -> fadeIn(tween(220))
    DrawerAnim.ZOOM -> scaleIn(initialScale = 0.86f) + fadeIn()
}

private fun drawerExit(a: DrawerAnim): ExitTransition = when (a) {
    DrawerAnim.VERTICAL -> slideOutVertically { it / 3 } + fadeOut()
    DrawerAnim.HORIZONTAL -> slideOutHorizontally { it } + fadeOut()
    DrawerAnim.FADE -> fadeOut(tween(180))
    DrawerAnim.ZOOM -> scaleOut(targetScale = 0.86f) + fadeOut()
}
