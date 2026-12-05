# FF AI BOOSTER — User Guide / ব্যবহার নির্দেশিকা

Tap **বাং / EN** at the top of any screen to switch language. Tap ☀/☾ on the dashboard to switch theme.

## 1. Get your setup (1 minute)
1. Open the app and tap **GENERATE MY BEST FREE FIRE SETTINGS**.
2. The scan reads your phone and runs a short CPU test (~5 s). Keep the phone cool and off the charger for the most accurate result.
3. You land on **YOUR PHONE'S BEST FREE FIRE CONFIGURATION**, a list of 20 items. Each item has a value, a reason, the expected benefit, compatibility and how to apply it.
4. Choose your finger layout at the top (2/3/4-finger). The AI preselects one for your screen size, and the whole configuration follows your choice.

## 2. Put it into Free Fire (manual — the app never modifies the game)
- **Sensitivity:** Free Fire → Settings → Sensitivity. Enter each number. If your game shows 0–100 instead of 0–200, halve each value. Use **Copy values** to keep them handy.
- **HUD / Joystick / Fire Button:** Free Fire → Settings → Controls → Custom HUD. Match each button's position (% from left, % from top) and size to the preview. The in-game size % shown here is approximate, so match the circle on screen.
- **Graphics/FPS:** Free Fire → Settings → Basic.
- **DPI:** only if the app recommends a change. Follow the ADB steps on the Smart DPI screen. Restore with `adb shell wm density reset`.

## 3. Test and calibrate (the step that makes it personal / ব্যক্তিগত করার মূল ধাপ)
1. In Training Ground, do 20 drag shots at a dummy 5–10 m away.
2. Open **Calibration**, choose the sight you used and what happened most (above the head, below, too fast…).
3. The app changes only the relevant value by a small step and explains what changed. Enter the new value in Free Fire and test again.
4. Every change saves your previous configuration. **Restore this** brings any earlier one back, and **Reset to AI recommendation** clears calibration.

When you keep alternating "above" and "below", the step size shrinks automatically. That means you're close; practise consistency instead.

## 4. Train
**AI Headshot Assistant** shows today's plan, seven practice modes (each with what to do, button, finger movement, duration, mistakes, how to measure) and aim lessons. Tap **Log a session** to record minutes, and optionally shots, headshots and a consistency rating. Progress shows only the numbers you enter.

## 5. Phone tools
- **Phone Optimizer:** safe actions only. Each shows SUCCESS / FAILED / NOT SUPPORTED / PERMISSION REQUIRED / MANUAL ACTION REQUIRED with what was measured.
- **Ultimate Gaming Mode:** DND (priority), longer screen timeout, brightness for your battery plan, and a live temperature/RAM notification. It restores everything when turned off, or 60 s after Free Fire closes if Usage Access is granted.
- **Battery Optimizer:** recommends a mode from live battery and temperature, and can apply brightness.
- **Smart ON/OFF Settings:** current vs recommended for each setting, with Apply and Restore where Android allows. Calls, Wi-Fi, data and security are never changed.
- **Live Performance:** real-time RAM, battery, temperature, thermal headroom and CPU clocks. Record a baseline to compare before and after.
- **My Gaming Profile:** save, rename, edit, compare, restore and delete profiles, plus the 11 AI-generated setups.
- **AI Gaming Assistant:** ask in English or Bengali. Answers use your scan and feedback, offline.
- **Privacy & Data:** what is stored and why, plus **Delete all my data**.

## Permissions (all optional, asked only when needed)
| Permission | Used for |
|---|---|
| Usage Access | Listing recently used apps; auto-restore when Free Fire closes |
| Modify system settings | Brightness, screen timeout, auto-rotate (on Apply only) |
| Do Not Disturb access | Silencing notifications in Gaming Mode |
| Notifications | Gaming Mode status/temperature notification |

**Honest note:** no setting guarantees headshots. The app gives a well-reasoned starting point for *your* phone, then practice and calibration do the rest.
