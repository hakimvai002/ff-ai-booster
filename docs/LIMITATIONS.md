# Unsupported features and limitations

These are platform limits, not missing work. Each has an honest alternative in the app.

| Requested | Why it can't be done | What the app does instead |
|---|---|---|
| Apply sensitivity/HUD/graphics inside Free Fire automatically | No official import API; writing game files would mean modifying a protected game (anti-cheat risk, against the fair-play goal) | Exact values, a visual HUD preview with positions and sizes, step-by-step manual setup, Copy values |
| Change DPI from the app | Needs root or `WRITE_SECURE_SETTINGS` (ADB-granted) and affects the whole system | Recommends a value, gives ADB apply and restore commands, re-reads density to confirm a change |
| Touch sampling rate | Not exposed to apps by Android | Shown as Not Available |
| Game FPS measurement | Another app's frame rate can't be read reliably without root | Not shown rather than guessed; suggests Free Fire's own FPS display |
| System-wide CPU usage % | Blocked since Android 8 (`/proc/stat`) | Shows per-core clocks where readable, thermal status and headroom |
| Read Free Fire's supported FPS list | Garena decides per device inside the game | Recommends "highest the game offers", capped by the display's refresh rate |
| Turn off Battery Saver, set refresh rate, change animation scale | Apps are not permitted to change these | MANUAL ACTION REQUIRED with a shortcut to the exact settings page |
| Reserve 100% CPU/GPU for the game | Android doesn't allow it | Not claimed. Gaming Mode reduces interruptions and monitors heat |
| Restore degraded battery health | Physically impossible in software | Battery modes reduce drain and heat only |
| Cloud AI assistant | App is offline by design (no INTERNET permission) | Rules-based bilingual assistant that uses the scan and feedback |

## Known approximations (please calibrate on real devices)
- **Benchmark thresholds:** performance points map CPU-benchmark scores assuming ~900 for an entry 2019 phone and ~4000+ for a 2023 flagship. These cut-offs should be tuned once you have real-device results (see TESTING.md).
- **In-game HUD size %:** Free Fire's button default sizes aren't published. The % is estimated, so match the circle in the preview.
- **Sensitivity scale:** the app uses Free Fire's current 0–200 range. Older clients use 0–100, so halve the values.
- **Long training and coaching texts** are provided in both English and Bengali. Device-reported strings (model, GPU name) stay as Android reports them.
