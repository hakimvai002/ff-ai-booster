# Compatibility report

Min Android 7.0 (API 24), target Android 15 (API 35). No root required on any device.

## Feature availability by Android version
| Feature | API 24–28 (7–9) | API 29 (10) | API 30 (11) | API 31+ (12+) |
|---|---|---|---|---|
| Device/display/RAM/storage scan | ✅ | ✅ | ✅ | ✅ |
| Security patch | ✅ | ✅ | ✅ | ✅ |
| SoC model name | Not Available | Not Available | Not Available | ✅ |
| Thermal status | Not Available | ✅ | ✅ | ✅ |
| Thermal headroom (Live) | Not Available | Not Available | ✅ | ✅ |
| Supported refresh rates | ✅ | ✅ | ✅ | ✅ |
| GPU name (EGL probe) | ✅ | ✅ | ✅ | ✅ |
| Notification permission prompt | n/a | n/a | n/a | API 33+ |
| Gaming Mode foreground service | ✅ | ✅ | ✅ | ✅ (specialUse type on 14+) |

## Varies by manufacturer (cannot be guaranteed)
| Item | Notes |
|---|---|
| CPU max/current clock (`/sys/.../cpufreq`) | Readable on many Xiaomi/Redmi/Realme/Infinix/Tecno phones; often blocked on newer Samsung/Pixel → shown as Not Available |
| `/proc/cpuinfo` "Hardware" | Missing on most Android 9+ ARM64 kernels → falls back to `Build.HARDWARE` |
| Battery temperature | Reported by almost all phones; a few report 0 → shown as Not Available |
| Brightness/timeout writes | Some MIUI/HyperOS and ColorOS builds ignore or reset them → result shows FAILED (verified by re-reading) |
| `killBackgroundProcesses` | Allowed everywhere, but modern Android/OEM memory managers often show little measurable change; the app reports the measured delta honestly |
| DPI via `adb shell wm density` | Works on stock/Samsung/Motorola/OnePlus; some Xiaomi and Vivo builds reset it after reboot or need "USB debugging (Security settings)" enabled |
| OEM game launchers | Detected & opened if installed: Samsung Game Launcher, Xiaomi Game Turbo, Realme/OPPO Game Space, Vivo, OnePlus Games, Infinix/Tecno, Moto Gametime, ASUS |

## Brands
Samsung, Xiaomi, Redmi, POCO, Realme, OPPO, Vivo, Infinix, Tecno, Motorola, OnePlus and other Android manufacturers all use the same public APIs above. Features adapt automatically: an inaccessible value is labelled *Not Available* with the reason, and a blocked action reports NOT SUPPORTED or MANUAL ACTION REQUIRED with a settings shortcut.

## Screen sizes
HUD layouts are computed in physical millimetres from the measured screen. They are clamped so every button stays on-screen, including 16:9 phones, 20:9 phones and small 5" screens. Tablets work, though Free Fire HUD advice is tuned for phones.
