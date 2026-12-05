# FF AI BOOSTER

**Scan your phone. Get your best settings. Train your aim. Improve your gameplay.**

An Android app (Kotlin + Jetpack Compose) that scans your phone's real hardware and builds one personal Free Fire setup: sensitivity, DPI, custom HUD, joystick, Fire Button, graphics/FPS, a battery plan and a headshot-training program. It refines that setup from your Training Ground feedback.

It runs fully offline and has no INTERNET permission. There is no aimbot, macro, script or game-file modification.

---

## বাংলা — দ্রুত শুরু

1. কম্পিউটারে **Android Studio** (Ladybug 2024.2 বা নতুন) ইনস্টল করুন।
2. এই zip খুলে **File → Open** দিয়ে `FFAIBooster` ফোল্ডার খুলুন। প্রথমবার Gradle নিজে প্রয়োজনীয় ফাইল ডাউনলোড করবে (ইন্টারনেট লাগবে)।
3. **Build → Build App Bundle(s)/APK(s) → Build APK(s)** চাপুন।
4. APK পাবেন: `app/build/outputs/apk/debug/app-debug.apk`। ফোনে কপি করে ইনস্টল করুন ("Unknown sources" অনুমতি দিতে হতে পারে)।
5. অথবা USB ডিবাগিং চালু করে ফোন যুক্ত করুন এবং ▶ Run চাপুন।

কমান্ড লাইনে: `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`)

---

## Build & install (English)

**Requirements:** Android Studio Ladybug (2024.2) or newer, JDK 17 (bundled with Android Studio), and internet on the build computer for the first Gradle sync.

```bash
./gradlew assembleDebug          # → app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease        # → app/build/outputs/apk/release/app-release.apk (signed with debug key)
./gradlew test                   # engine unit tests
```

Install with `adb install app/build/outputs/apk/debug/app-debug.apk`, or copy the APK to the phone and open it.

Before publishing to Play Store, replace the debug signing in `app/build.gradle.kts` with your own keystore. Also review Play policies for `PACKAGE_USAGE_STATS`, `WRITE_SETTINGS` and the `specialUse` foreground service.

## Project structure

```
app/src/main/java/com/ffaibooster/
  engine/   Pure Kotlin. No Android imports, so it is unit-testable.
            PerformanceAnalyzer  – tier from measured RAM, CPU benchmark, GPU, refresh, storage, thermal
            SensitivityEngine    – one primary 0–200 profile + per-value explanations
            CalibrationEngine    – feedback → one small targeted change; oscillation damping; ±40 cap; aim diagnosis
            HudEngine            – 2/3/4-finger layouts in physical mm for this screen
            DpiEngine            – recommended density, ADB apply/restore steps
            GraphicsEngine       – graphics/FPS profiles + battery modes
            TrainingContent      – 7 practice modes, aim lessons, daily plan
            ProfileGenerator     – the 11 named setups
            AssistantEngine      – offline bilingual Q&A using scan + feedback
            Benchmark            – real ~1 s single/multi-core CPU test
  device/   Android APIs: DeviceScanner (incl. EGL GPU probe), LiveMonitor, PhoneOptimizer,
            SettingsManager (apply/restore with verification), GamingModeService (foreground service)
  data/     Store – local SharedPreferences/JSON (scan, calibration, snapshots, HUDs, profiles, sessions)
  ui/       AppViewModel, theme/components, HudPreview (drag & resize), screens/*
branding/   icon.svg, icon-512.png
docs/       USER_GUIDE, COMPATIBILITY, LIMITATIONS, TESTING
```
