package com.ketick.karen

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast

data class AppEntry(val label: String, val pkg: String, val cls: String) {
    val key: String get() = "$pkg/$cls"
}

object Apps {

    @Suppress("DEPRECATION")
    fun load(ctx: Context): List<AppEntry> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.queryIntentActivities(intent, 0)
        }
        return list.asSequence()
            .filter { it.activityInfo.packageName != ctx.packageName }
            .map {
                AppEntry(
                    label = it.loadLabel(pm).toString().trim(),
                    pkg = it.activityInfo.packageName,
                    cls = it.activityInfo.name,
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun pkgOf(key: String): String = key.substringBefore("/")

    fun launch(ctx: Context, key: String) {
        val parts = key.split("/", limit = 2)
        if (parts.size != 2) return
        val i = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(parts[0], parts[1])
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            ctx.startActivity(i)
        } catch (e: Exception) {
            toast(ctx, "GAGAL BUKA APP")
        }
    }

    fun info(ctx: Context, key: String) = start(
        ctx,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${pkgOf(key)}")),
    )

    fun uninstall(ctx: Context, key: String) = start(
        ctx,
        Intent(Intent.ACTION_DELETE, Uri.parse("package:${pkgOf(key)}")),
    )

    fun openHomeSettings(ctx: Context) {
        if (!start(ctx, Intent(Settings.ACTION_HOME_SETTINGS))) {
            start(ctx, Intent(Settings.ACTION_SETTINGS))
        }
    }

    /** Tarik turun panel notifikasi (API tersembunyi, guna reflection). */
    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotifications(ctx: Context) {
        try {
            val sb = ctx.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager")
                .getMethod("expandNotificationsPanel")
                .invoke(sb)
        } catch (_: Throwable) {
        }
    }

    private fun start(ctx: Context, i: Intent): Boolean = try {
        ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: Exception) {
        false
    }

    fun toast(ctx: Context, msg: String) =
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

/** Carian laju: awalan > awalan perkataan > huruf awal > mengandungi > nama package. */
fun filterApps(apps: List<AppEntry>, query: String): List<AppEntry> {
    val s = query.trim().lowercase()
    if (s.isEmpty()) return apps
    return apps.mapNotNull { a ->
        val l = a.label.lowercase()
        val words = l.split(' ', '-', '_', '.').filter { it.isNotEmpty() }
        val initials = words.joinToString("") { it.take(1) }
        val score = when {
            l.startsWith(s) -> 0
            words.any { it.startsWith(s) } -> 1
            initials.startsWith(s) -> 2
            l.contains(s) -> 3
            a.pkg.lowercase().contains(s) -> 4
            else -> -1
        }
        if (score < 0) null else score to a
    }
        .sortedWith(compareBy<Pair<Int, AppEntry>>({ it.first }, { it.second.label.lowercase() }))
        .map { it.second }
}
