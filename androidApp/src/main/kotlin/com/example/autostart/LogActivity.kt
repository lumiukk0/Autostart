package com.example.autostart

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class LogActivity : Activity() {

    private lateinit var p: Palette
    private lateinit var info: TextView
    private lateinit var logView: TextView
    private lateinit var scroll: ScrollView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        p = Palette(this)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(styledButton(p, getString(R.string.btn_back), false) { finish() })
            addView(label(getString(R.string.log_title), 22f, p.text, true), lp(0, -2, weight = 1f))
        }

        info = label("", 12f, p.text).apply { typeface = Typeface.MONOSPACE }
        val infoCard = card(p).apply {
            addView(label(getString(R.string.log_device_header), 12f, p.subtext, true))
            addView(info, lp(-2, -2, top = 6))
        }

        logView = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setTextColor(p.logText)
            setTextIsSelectable(true)
        }
        scroll = ScrollView(this).apply {
            background = rounded(p.logBg, 12)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            addView(logView)
        }

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(styledButton(p, getString(R.string.btn_refresh), false) { refresh() }, lp(0, -2, weight = 1f))
            addView(styledButton(p, getString(R.string.btn_copy), true) { copyLog() }, lp(0, -2, weight = 1f))
            addView(styledButton(p, getString(R.string.btn_clear), false) {
                Logger.clear(this@LogActivity)
                refresh()
            }, lp(0, -2, weight = 1f))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.bg)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            addView(header)
            addView(infoCard, lp(-1, -2, top = 12))
            addView(scroll, lp(-1, 0, top = 12, weight = 1f))
            addView(buttons, lp(-1, -2, top = 12))
            applyInsets(dp(16), dp(8))
        }
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        info.text = Diagnostics.summary(this)
        val text = Logger.read(this)
        logView.text = if (text.isEmpty()) {
            getString(R.string.log_empty)
        } else text
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun copyLog() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = Diagnostics.summary(this) + "\n\n" + Logger.read(this)
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.log_clip_label), text))
        Toast.makeText(this, getString(R.string.log_copied), Toast.LENGTH_SHORT).show()
    }
}
