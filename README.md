# AutoStart

A small Android app that launches an app of your choice after the phone reboots.
Built with plain Android views in Kotlin (no third-party libraries).
Developed and tested on an Honor X5c (Android 15).

## How it works

1. You pick one app in the list. AutoStart itself is in the list too, marked "(this app)". The package name is stored in `SharedPreferences`.
2. `BootReceiver` listens for `BOOT_COMPLETED` (and `QUICKBOOT_POWERON`).
3. On boot it adds a 1x1 invisible overlay window, starts the chosen app, then removes the overlay.
   Android 15 only lets an app start activities from the background if it has a visible overlay window.
4. About 6 seconds later it checks (via usage access) whether the app really reached the foreground
   and writes the result to the in-app log.

## Requirements

- Android 8.0 (API 26) or newer, tested on Android 15
- Android Studio (current stable), which includes the JDK and Android SDK

## Build

1. Open the project folder in Android Studio and wait for the Gradle sync.
2. Connect a phone with USB debugging on and press **Run**, or use **Build > Build APK(s)**.
   The debug APK ends up in `androidApp/build/outputs/apk/debug/app-debug.apk`.

Run the unit tests with `./gradlew test` (Windows: `gradlew.bat test`).
The tests need JUnit, so `androidApp/build.gradle.kts` must contain
`testImplementation("junit:junit:4.13.2")` inside `dependencies { }` (the standard templates already include it).

## Phone setup

1. Open AutoStart and tap **Open** next to **Display over other apps**. Turn it on.
2. Tap **Open** next to **Unrestricted battery** and allow AutoStart to run unrestricted.
3. Optional: grant **Usage access** so the log can confirm that the app really opened.
4. Tap the app that should start after a reboot. A checkmark and the top card confirm the choice.
5. Tap **Test now (simulate reboot)**, then open **Logs** to see the result.

### Honor / Huawei / Xiaomi / Oppo / Vivo

These phones block autostart by default.
On Honor: **Settings > Apps > App launch > AutoStart**, turn off "Manage automatically" and enable
**Auto-launch**, **Secondary launch** and **Run in background**.
The phone must also be unlocked once after a reboot, because Android sends the boot signal only after the first unlock.

## Debugging

Open the **Logs** page. It shows device info, permission status and a timestamped trail:
broadcast received, overlay added, launch attempted, and finally
`OK: ... is open` or `NOT OPEN: ...` with the app that was in the foreground instead.
Use **Copy** to paste the log into a bug report.

Simulate a boot from a PC (the real `BOOT_COMPLETED` cannot be sent over adb on current Android versions):

```
adb shell am broadcast -a android.intent.action.QUICKBOOT_POWERON -n com.example.autostart/.BootReceiver
```

## Project structure

| File | Purpose |
|------|---------|
| `MainActivity.kt` | App picker, status card, permission checks, test button |
| `LogActivity.kt` | Log viewer with copy and clear |
| `BootReceiver.kt` | Receives the boot broadcast and launches the chosen app |
| `Logger.kt` | Log storage (`Logger`), device summary (`Diagnostics`), launch check (`LaunchVerifier`) |
| `Ui.kt` | Colors (light/dark), small view helpers, window-inset handling |
| `res/values/strings_autostart.xml` | All user-visible text |

## Changing the package name

`com.example.autostart` is a placeholder. To rename it:

1. In the Project panel (Android view) right-click the package `com.example.autostart`,
   choose **Refactor > Rename**, pick **Rename package** and enter your new name.
2. In `androidApp/build.gradle.kts` change both `namespace` and `applicationId` to the same name.
3. Update the package in the `adb` command above.

The manifest uses relative class names (`.MainActivity`), so it needs no change.

## Release build

Signing keys must never be committed. `.gitignore` already excludes `keystore.properties`, `*.jks` and `*.keystore`.

1. Create a keystore: **Build > Generate Signed App Bundle / APK > Create new...**
   and keep the file and passwords somewhere safe. You need the same key for every future update.
2. Copy `keystore.properties.example` to `keystore.properties` and fill in your values.
3. Add this to the top of `androidApp/build.gradle.kts` (imports must be the first lines):

```kotlin
import java.io.FileInputStream
import java.util.Properties

val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) load(FileInputStream(f))
}
```

4. Inside the `android { ... }` block add:

```kotlin
signingConfigs {
    create("release") {
        if (keystoreProps.isNotEmpty()) {
            storeFile = file(keystoreProps["storeFile"] as String)
            storePassword = keystoreProps["storePassword"] as String
            keyAlias = keystoreProps["keyAlias"] as String
            keyPassword = keystoreProps["keyPassword"] as String
        }
    }
}
```

5. In the existing `buildTypes { release { ... } }` block add:

```kotlin
if (keystoreProps.isNotEmpty()) {
    signingConfig = signingConfigs.getByName("release")
}
```

6. Build with `./gradlew assembleRelease`. The APK is in `androidApp/build/outputs/apk/release/`.

## Limitations

- Starts one app only.
- Cannot launch anything before the phone is unlocked after a reboot.
- The phone maker's own autostart and battery switches cannot be changed from an app.
- Google Play restricts apps that use "Display over other apps" and "Usage access" to launch other apps,
  so this project is meant for personal use and sideloading.

## License

MIT, see `LICENSE`. Replace `[your name]` in that file with your own name.
