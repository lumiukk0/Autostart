package com.example.autostart

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import android.os.PowerManager
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Logger {
    private const val FILE = "autostart_log"
    private const val KEY = "lines"
    private const val MAX_LINES = 300

    @Synchronized
    fun add(context: Context, message: String) {
        val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val stamp = SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val line = formatLogLine(stamp, message)
        val old = prefs.getString(KEY, "") ?: ""
        prefs.edit().putString(KEY, appendTrimmed(old, line, MAX_LINES)).commit()
    }

    @Synchronized
    fun read(context: Context): String =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""

    @Synchronized
    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().remove(KEY).commit()
    }
}

object Diagnostics {
    fun summary(context: Context): String {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val pkg = prefs.getString("pkg", null)
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return buildString {
            appendLine("Device:   ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android:  ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Overlay permission:   ${yesNo(Settings.canDrawOverlays(context))}")
            appendLine("Battery unrestricted: ${yesNo(power.isIgnoringBatteryOptimizations(context.packageName))}")
            appendLine("Usage access (launch check): ${yesNo(LaunchVerifier.hasUsageAccess(context))}")
            append("Selected app: ${pkg ?: "none"}")
        }
    }

    private fun yesNo(b: Boolean) = if (b) "yes" else "no"
}

object LaunchVerifier {

    @Suppress("DEPRECATION")
    fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = ops.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Describes whether [pkg] came to the foreground since [sinceMs]. */
    @Suppress("DEPRECATION")
    fun check(context: Context, pkg: String, sinceMs: Long): String {
        if (!hasUsageAccess(context)) {
            return "CANNOT VERIFY if $pkg is open: enable Usage access on the main screen"
        }
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usm.queryEvents(sinceMs - 2000, System.currentTimeMillis())
        val e = UsageEvents.Event()
        val foreground = mutableListOf<String>()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) foreground.add(e.packageName)
        }
        return describeLaunchResult(pkg, foreground)
    }
}

/** Appends [line] to [existing] (newline separated) and keeps only the newest [maxLines] lines. */
internal fun appendTrimmed(existing: String, line: String, maxLines: Int): String {
    val lines = if (existing.isEmpty()) mutableListOf<String>() else existing.split("\n").toMutableList()
    lines.add(line)
    return lines.takeLast(maxLines).joinToString("\n")
}

/** One log line: timestamp, two spaces, message. Newlines are removed so one event stays on one line. */
internal fun formatLogLine(stamp: String, message: String): String =
    "$stamp  ${message.replace("\n", " ")}"

/**
 * Builds the log line for a launch check.
 * [foregroundPackages] lists the apps that came to the foreground, oldest first.
 */
internal fun describeLaunchResult(pkg: String, foregroundPackages: List<String>): String =
    if (pkg in foregroundPackages) {
        "OK: $pkg is open (came to the foreground)"
    } else {
        "NOT OPEN: $pkg did not come to the foreground. " +
            "Last app in foreground: ${foregroundPackages.lastOrNull() ?: "unknown"}. " +
            "The launch was probably blocked by the system or by Honor's autostart/battery settings"
    }
