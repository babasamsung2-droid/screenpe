# ScreenPe — Android TV QR Pay App

**ScreenPe** — *Big Screen. Bada QR. Simple Payment.*

📖 **Guide page:** https://babasamsung2-droid.github.io/screenpe/ — what ScreenPe
is, how it works, and step-by-step installation, setup and Remote Mapper guides.

🔓 **Open source:** ScreenPe is free and open source under the
[MIT License](LICENSE) — Copyright (c) 2026 Yasir (Altmash Graphics). Read the
code, build it yourself, or contribute on GitHub.

A very simple, universal Android TV / Google TV app for shops. The shopkeeper
presses one chosen button on the TV remote, types the amount, presses OK, and
a large UPI payment QR for exactly that amount appears full-screen on the shop
TV. The rest of the time ScreenPe stays in the background and the TV does its
normal work.

- Package: `in.screenpe.app`
- minSdk 24 (Android TV 7.0), targetSdk 34
- Native Kotlin, plain XML Views (no Compose), ZXing core for offline QR generation
- No account, no server, no internet permission — QR codes are generated on the TV

## How it works

1. **One-time Setup Wizard** (first launch): Shop Name → UPI ID → Confirm
   screen with a ₹1.00 test QR → Save (stored in SharedPreferences).
2. **Amount Pad** (home screen): big calculator-style pad. Works with the
   remote's number keys and with the on-screen D-pad pad. Supports rupees and
   paise, Clear and Backspace. Amount range ₹1 to ₹1,00,000.
3. **QR Screen**: full-screen, very large QR built offline from
   `upi://pay?pa=<upiId>&pn=<shopName>&am=<amount>&cu=INR`, with the amount and
   shop name in large text. Pressing **Back** returns to a cleared Amount Pad.
4. **Settings**: change Shop Name, change UPI ID, Remote Mapper,
   Accessibility Settings shortcut, About.
5. **Remote Mapper**: "Teach Your Button" — press any remote button and
   ScreenPe learns its Android keycode and saves it. Because the code is
   learned, it works with any brand's remote. An `AccessibilityService`
   (`KeyMapperService`) listens for that keycode system-wide and opens
   ScreenPe when it is pressed.

## Open in Android Studio

1. Install Android Studio (Hedgehog or newer) with Android SDK Platform 34
   and JDK 17 (bundled with Android Studio).
2. **File → Open** and select this `ScreenPe` folder.
3. Let Gradle sync. The project uses AGP 8.5.2, Kotlin 1.9.24 and
   Gradle 8.7 (`gradle/wrapper/gradle-wrapper.properties`).
   - Note: this source was prepared on a machine without a Java/Android SDK,
     so the `gradle-wrapper.jar` and the `gradlew` / `gradlew.bat` scripts are
     not included. Android Studio generates them automatically on first sync;
     from a terminal you can also run `gradle wrapper --gradle-version 8.7`
     once (with any local Gradle install) to create them.
4. Run on an Android TV emulator (TV profile, 1080p) or a real TV (below).

## Build an APK

- **Debug APK** (for testing): Build → Build App Bundle(s) / APK(s) →
  Build APK(s). Output: `app/build/outputs/apk/debug/app-debug.apk`
  - Terminal: `./gradlew assembleDebug`
- **Release APK** (for sharing / publishing): first create your own signing
  key (Build → Generate Signed App Bundle / APK in Android Studio, or
  `keytool`), configure signing in `app/build.gradle`, then Build →
  Generate Signed App Bundle / APK. Output:
  `app/build/outputs/apk/release/`
  - Terminal: `./gradlew assembleRelease`

## Install on a TV

**Option A — USB / file manager:** copy the APK to a pen drive, plug it into
the TV, open it with the TV's file manager, and allow "Install unknown apps"
for the file manager when Android asks.

**Option B — adb (developer mode):**
1. On the TV: Settings → About → tap Build 7 times to enable Developer
   options, then enable USB debugging / Network debugging in Developer options.
2. From your computer on the same network:
   ```
   adb connect <TV-IP-ADDRESS>:5555
   adb install -r app-debug.apk
   ```
3. ScreenPe appears on the TV home screen (Apps row) with its banner.

## One-time Accessibility permission (for the remote button)

The mapped remote button can only open ScreenPe from other apps after this
one-time step — Android does not allow any app to enable it automatically:

1. In ScreenPe: **Settings → Remote Mapper → Teach Your Button**, press your
   chosen remote button, then **Save Button**.
2. In ScreenPe Settings (or the Remote Mapper screen), tap
   **Open Accessibility Settings**.
3. Go to **Installed Services** (on some TVs: "Installed apps").
4. Select **ScreenPe Button Listener** and turn it **On**; confirm the
   Android warning dialog.
5. Go back to the TV home screen and test your button — ScreenPe should open.

If the button stops working after the TV restarts (some manufacturers stop
accessibility services on reboot), repeat steps 2–4 and toggle it Off and On
once. The service only listens for your one chosen button; it does not read
screen content and collects no data.

## Known limitations (read before publishing)

- **Locked buttons cannot be remapped.** Home, and the Netflix / YouTube /
  Prime Video / Assistant buttons on most remotes, are controlled by the
  system or by vendor-privileged apps. No normal app can take them over
  without root. The Remote Mapper detects Home and similar system/vendor keys
  and warns you to pick another button (a colour button works best).
- **Samsung TVs (Tizen) and LG TVs (webOS) are not supported** — they cannot
  run Android apps at all. ScreenPe works on Android TV / Google TV devices:
  Mi, Sony, OnePlus, TCL, Vu, Motorola, Nokia, Amazon Fire TV (Fire OS), etc.
- **No payment confirmation.** ScreenPe only *displays* a QR. It cannot know
  whether the customer actually paid — always confirm the payment on your
  phone or soundbox, as you normally do. ScreenPe never receives, holds or
  sends money; payments go directly from the customer to your UPI ID.
- **Background listening depends on the TV maker.** The accessibility
  listener is the standard Android way to hear a remote button system-wide,
  but a few manufacturers aggressively stop background services. Test on the
  target TV model.
- **Play Store publishing** additionally needs: a $25 one-time developer
  account, a real 320×180 banner PNG (the bundled banner is a placeholder
  drawable), a designed launcher icon (placeholder included), a privacy
  policy page, and an Accessibility API declaration — Google may ask why the
  app uses an accessibility service. Direct APK distribution is the fallback.

## Project structure

```
ScreenPe/
├── build.gradle / settings.gradle / gradle.properties
└── app/
    ├── build.gradle                 (ZXing core 3.5.3, SDK levels)
    └── src/main/
        ├── AndroidManifest.xml      (Leanback launcher, TV features, service, receiver)
        ├── java/in/screenpe/app/
        │   ├── MainActivity.kt          (routes: setup wizard or amount pad)
        │   ├── SetupWizardActivity.kt   (3-step first-launch setup + test QR)
        │   ├── AmountPadActivity.kt     (calculator pad, remote number keys)
        │   ├── QrActivity.kt            (full-screen QR)
        │   ├── SettingsActivity.kt
        │   ├── RemoteMapperActivity.kt  (teach-your-button, keycode capture)
        │   ├── KeyMapperService.kt      (AccessibilityService, onKeyEvent)
        │   ├── BootReceiver.kt          (honest boot note — see its comments)
        │   ├── ScreenPePrefs.kt         (SharedPreferences, validation, key warnings)
        │   └── QrHelper.kt              (UPI URI + ZXing bitmap, offline)
        └── res/
            ├── layout/  (setup, amount pad, QR, settings, remote mapper)
            ├── values/  (strings, colors, themes — big TV text sizes)
            ├── drawable/ (focusable button/input backgrounds, banner, icon)
            └── xml/accessibility_service_config.xml (flagRequestFilterKeyEvents)
```
