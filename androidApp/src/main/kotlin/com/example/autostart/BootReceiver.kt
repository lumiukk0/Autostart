package com.example.autostart

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.WindowManager

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        Logger.add(app, "Received broadcast: ${intent.action}")

        if (!isBootAction(intent.action)) {
            Logger.add(app, "Ignored: not a boot action")
            return
        }

        val pkg = app.getSharedPreferences("prefs", Context.MODE_PRIVATE).getString("pkg", null)
        if (pkg == null) {
            Logger.add(app, "No app selected - nothing to launch")
            return
        }
        val launch = app.packageManager.getLaunchIntentForPackage(pkg)
        if (launch == null) {
            Logger.add(app, "No launch intent for $pkg (uninstalled or disabled?)")
            return
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val canOverlay = Settings.canDrawOverlays(app)
        Logger.add(app, "Target: $pkg | overlay permission: $canOverlay | API ${Build.VERSION.SDK_INT}")

        val pending = goAsync()
        val handler = Handler(Looper.getMainLooper())
        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val overlay = View(app)
        var overlayAdded = false

        // Android 15: background launches need a visible overlay window
        if (canOverlay) {
            try {
                val lp = WindowManager.LayoutParams(
                    1, 1,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT
                )
                wm.addView(overlay, lp)
                overlayAdded = true
                Logger.add(app, "Overlay window added")
            } catch (e: Exception) {
                Logger.add(app, "Overlay FAILED: ${e.javaClass.simpleName}: ${e.message}")
            }
        } else {
            Logger.add(app, "WARNING: overlay permission missing, launch will probably be blocked")
        }

        handler.postDelayed({
            val launchTime = System.currentTimeMillis()
            try {
                Logger.add(app, "Launching $pkg ...")
                app.startActivity(launch)
                Logger.add(app, "startActivity returned without error (system may still block it)")
            } catch (e: Exception) {
                Logger.add(app, "Launch FAILED: ${e.javaClass.simpleName}: ${e.message}")
            }
            // Wait a few seconds, then check whether the app really opened
            handler.postDelayed({
                try {
                    Logger.add(app, LaunchVerifier.check(app, pkg, launchTime))
                } catch (e: Exception) {
                    Logger.add(app, "Verify FAILED: ${e.javaClass.simpleName}: ${e.message}")
                }
                if (overlayAdded) {
                    try { wm.removeView(overlay) } catch (e: Exception) { }
                }
                Logger.add(app, "Done")
                pending.finish()
            }, 6000)
        }, 500)
    }
}

internal fun isBootAction(action: String?): Boolean =
    action == "android.intent.action.BOOT_COMPLETED" ||
        action == "android.intent.action.QUICKBOOT_POWERON"
