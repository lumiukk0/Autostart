package com.example.autostart

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.util.TypedValue
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class Palette(context: Context) {
    private val dark = (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val bg = if (dark) 0xFF121212.toInt() else 0xFFF2F3F5.toInt()
    val card = if (dark) 0xFF1F1F23.toInt() else 0xFFFFFFFF.toInt()
    val text = if (dark) 0xFFECECEC.toInt() else 0xFF1B1B1F.toInt()
    val subtext = if (dark) 0xFF9EA3AB.toInt() else 0xFF5F6368.toInt()
    val accent = if (dark) 0xFF8AB4F8.toInt() else 0xFF1A73E8.toInt()
    val onAccent = if (dark) 0xFF0B1F3A.toInt() else 0xFFFFFFFF.toInt()
    val good = if (dark) 0xFF81C995.toInt() else 0xFF188038.toInt()
    val bad = if (dark) 0xFFF28B82.toInt() else 0xFFD93025.toInt()
    val selected = (accent and 0x00FFFFFF) or 0x22000000
    val logBg = if (dark) 0xFF0B0B0D.toInt() else 0xFF1E1F24.toInt()
    val logText = 0xFFD5D8DC.toInt()
}

fun Context.dp(v: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

fun Context.rounded(color: Int, radiusDp: Int): GradientDrawable =
    GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

fun Context.lp(w: Int, h: Int, top: Int = 0, weight: Float = 0f): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(w, h, weight).apply { topMargin = dp(top) }

fun Context.label(text: String, sizeSp: Float, color: Int, bold: Boolean = false): TextView =
    TextView(this).apply {
        this.text = text
        textSize = sizeSp
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

fun Context.card(p: Palette): LinearLayout =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(p.card, 16)
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }

fun Context.styledButton(p: Palette, label: String, filled: Boolean, onClick: () -> Unit): Button =
    Button(this).apply {
        text = label
        isAllCaps = false
        stateListAnimator = null
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (filled) p.onAccent else p.accent)
        val base = rounded(if (filled) p.accent else 0x00000000, 20)
        background = RippleDrawable(ColorStateList.valueOf(0x33888888), base, null)
        minHeight = 0
        minimumHeight = 0
        setPadding(dp(18), dp(10), dp(18), dp(10))
        setOnClickListener { onClick() }
    }

/** Keeps content clear of the status bar, navigation bar and display cutout. */
@Suppress("DEPRECATION")
fun LinearLayout.applyInsets(sidePx: Int, extraPx: Int) {
    setOnApplyWindowInsetsListener { v, insets ->
        val top: Int
        val bottom: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val bars = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            top = bars.top
            bottom = bars.bottom
        } else {
            top = insets.systemWindowInsetTop
            bottom = insets.systemWindowInsetBottom
        }
        v.setPadding(sidePx, top + extraPx, sidePx, bottom + extraPx)
        insets
    }
}
