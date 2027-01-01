package com.example.autostart

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var p: Palette
    private lateinit var prefs: SharedPreferences
    private lateinit var apps: List<ResolveInfo>
    private lateinit var labels: List<String>
    private lateinit var icons: List<Drawable>
    private lateinit var appAdapter: AppAdapter

    private lateinit var statusLabel: TextView
    private lateinit var statusApp: TextView
    private lateinit var statusIcon: ImageView
    private lateinit var overlayValue: TextView
    private lateinit var batteryValue: TextView
    private lateinit var usageValue: TextView

    private var selectedPkg: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        p = Palette(this)
        prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)
        selectedPkg = prefs.getString("pkg", null)

        val pm = packageManager
        apps = queryLauncherApps(pm)
        labels = apps.map {
            val name = it.loadLabel(pm).toString()
            if (it.activityInfo.packageName == packageName) getString(R.string.label_this_app, name) else name
        }
        icons = apps.map { it.loadIcon(pm) }
        appAdapter = AppAdapter()

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(label(getString(R.string.app_title), 26f, p.text, true), lp(0, -2, weight = 1f))
            addView(styledButton(p, getString(R.string.btn_logs), false) {
                startActivity(Intent(this@MainActivity, LogActivity::class.java))
            })
        }

        // Status card
        statusIcon = ImageView(this).apply { visibility = View.GONE }
        statusLabel = label("", 12f, p.subtext, true)
        statusApp = label("", 20f, p.text, true)
        val statusTexts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(statusLabel)
            addView(statusApp)
        }
        val statusCard = card(p).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(statusIcon, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(14) })
            addView(statusTexts, lp(0, -2, weight = 1f))
            addView(styledButton(p, getString(R.string.btn_disable), false) { disable() })
        }

        // Checks card
        overlayValue = label("", 13f, p.subtext, true)
        batteryValue = label("", 13f, p.subtext, true)
        usageValue = label("", 13f, p.subtext, true)
        val checksCard = card(p).apply {
            addView(checkRow(getString(R.string.check_overlay), overlayValue) { openOverlaySettings() })
            addView(checkRow(getString(R.string.check_battery), batteryValue) { openBatterySettings() }, lp(-1, -2, top = 8))
            addView(checkRow(getString(R.string.check_usage), usageValue) { openUsageSettings() }, lp(-1, -2, top = 8))
        }

        // App list
        val list = ListView(this).apply {
            divider = null
            dividerHeight = 0
            selector = ColorDrawable(0)
            adapter = appAdapter
            setOnItemClickListener { _, _, position, _ -> choose(position) }
        }
        val listCard = LinearLayout(this).apply {
            background = rounded(p.card, 16)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            addView(list, LinearLayout.LayoutParams(-1, -1))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.bg)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            addView(header)
            addView(statusCard, lp(-1, -2, top = 12))
            addView(checksCard, lp(-1, -2, top = 12))
            addView(
                styledButton(p, getString(R.string.btn_test), true) { testNow() },
                lp(-1, -2, top = 12)
            )
            addView(label(getString(R.string.section_choose), 13f, p.subtext, true), lp(-2, -2, top = 16))
            addView(listCard, lp(-1, 0, top = 8, weight = 1f))
            applyInsets(dp(16), dp(8))
        }
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun checkRow(title: String, value: TextView, onOpen: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val texts = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(label(title, 15f, p.text))
                addView(value)
            }
            addView(texts, lp(0, -2, weight = 1f))
            addView(styledButton(p, getString(R.string.btn_open), false) { onOpen() })
        }

    private fun refresh() {
        val overlay = Settings.canDrawOverlays(this)
        overlayValue.text = getString(if (overlay) R.string.state_granted else R.string.state_not_granted)
        overlayValue.setTextColor(if (overlay) p.good else p.bad)

        val battery = isBatteryUnrestricted()
        batteryValue.text = getString(if (battery) R.string.state_unrestricted else R.string.state_restricted)
        batteryValue.setTextColor(if (battery) p.good else p.bad)

        val usage = LaunchVerifier.hasUsageAccess(this)
        usageValue.text = getString(if (usage) R.string.state_granted else R.string.state_usage_missing)
        usageValue.setTextColor(if (usage) p.good else p.subtext)

        val pkg = selectedPkg
        if (pkg != null) {
            statusLabel.text = getString(R.string.status_on)
            statusApp.text = appName(pkg)
            try {
                statusIcon.setImageDrawable(packageManager.getApplicationIcon(pkg))
                statusIcon.visibility = View.VISIBLE
            } catch (e: Exception) {
                statusIcon.visibility = View.GONE
            }
        } else {
            statusLabel.text = getString(R.string.status_off)
            statusApp.text = getString(R.string.status_none)
            statusIcon.visibility = View.GONE
        }
        appAdapter.notifyDataSetChanged()
    }

    private fun choose(position: Int) {
        val pkg = apps[position].activityInfo.packageName
        selectedPkg = pkg
        prefs.edit().putString("pkg", pkg).apply()
        Logger.add(this, "Selected app: ${labels[position]} ($pkg)")
        refresh()
        Toast.makeText(this, getString(R.string.toast_saved, labels[position]), Toast.LENGTH_LONG).show()
    }

    private fun disable() {
        selectedPkg = null
        prefs.edit().remove("pkg").apply()
        Logger.add(this, "Autostart disabled")
        refresh()
        Toast.makeText(this, getString(R.string.toast_disabled), Toast.LENGTH_SHORT).show()
    }

    private fun testNow() {
        if (selectedPkg == null) {
            Toast.makeText(this, getString(R.string.toast_choose_first), Toast.LENGTH_SHORT).show()
            return
        }
        Logger.add(this, "Test: simulating boot broadcast")
        sendBroadcast(
            Intent("android.intent.action.QUICKBOOT_POWERON").setClass(this, BootReceiver::class.java)
        )
        Toast.makeText(this, getString(R.string.toast_simulating), Toast.LENGTH_LONG).show()
    }

    private fun openOverlaySettings() {
        startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
        )
    }

    private fun openBatterySettings() {
        try {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        } catch (e: Exception) {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        }
    }

    private fun openUsageSettings() {
        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    private fun isBatteryUnrestricted(): Boolean {
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        return power.isIgnoringBatteryOptimizations(packageName)
    }

    private fun appName(pkg: String): String {
        val i = apps.indexOfFirst { it.activityInfo.packageName == pkg }
        return if (i >= 0) labels[i] else pkg
    }

    @Suppress("DEPRECATION")
    private fun queryLauncherApps(pm: PackageManager): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.queryIntentActivities(intent, 0)
        }
        return found.sortedBy { it.loadLabel(pm).toString().lowercase() }
    }

    private inner class AppAdapter : BaseAdapter() {
        override fun getCount() = apps.size
        override fun getItem(position: Int): Any = apps[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val isSel = apps[position].activityInfo.packageName == selectedPkg
            val icon = ImageView(this@MainActivity).apply { setImageDrawable(icons[position]) }
            val name = label(labels[position], 16f, p.text, isSel)
            val check = label(if (isSel) "\u2713" else "", 18f, p.accent, true)
            return LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = if (isSel) rounded(p.selected, 12) else null
                layoutParams = AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
                addView(icon, LinearLayout.LayoutParams(dp(40), dp(40)).apply { rightMargin = dp(14) })
                addView(name, lp(0, -2, weight = 1f))
                addView(check)
            }
        }
    }
}
