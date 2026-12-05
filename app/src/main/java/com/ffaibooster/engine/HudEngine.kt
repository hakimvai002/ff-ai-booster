package com.ffaibooster.engine

import kotlin.math.roundToInt

/**
 * Computes screen-size-based starting HUD layouts. Positions are fractions of the
 * landscape screen (0,0 = top-left). Sizes are physical diameters in mm so the same
 * layout feels the same on a 6.1" and a 6.9" phone.
 *
 * Free Fire's in-game Custom HUD must be edited by hand (the game has no public import
 * API), so the UI shows these as a reference overlay + step list.
 */
object HudEngine {

    /** Thumb pad reach: roughly 16–22 mm comfortable target. Scales mildly with screen height. */
    private fun base(scan: DeviceScan): Float = (scan.heightMm * 0.24).toFloat().coerceIn(15f, 22f)

    // Keep buttons away from rounded corners / gesture areas: margin ≈ 6 mm.
    private fun mx(scan: DeviceScan, mm: Double) = (mm / scan.widthMm).toFloat()
    private fun my(scan: DeviceScan, mm: Double) = (mm / scan.heightMm).toFloat()

    fun generate(scan: DeviceScan, layout: FingerLayout, style: SensitivityEngine.Style = SensitivityEngine.Style.BALANCED): HudLayout {
        val b = base(scan)
        val edgeX = mx(scan, 6.0)
        val joySize = (b * 1.35f).coerceIn(20f, 30f)
        val joyX = edgeX + mx(scan, joySize / 2.0 + 6.0)
        val joyY = 1f - my(scan, joySize / 2.0 + 9.0)

        val dragBias = if (style == SensitivityEngine.Style.DRAG_HEADSHOT) 0.04f else 0f
        val fireSize = when (layout) {
            FingerLayout.TWO -> b * 1.15f
            FingerLayout.THREE -> b * 1.05f
            FingerLayout.FOUR -> b * 1.0f
        }.let { if (style == SensitivityEngine.Style.DRAG_HEADSHOT) it + 1.5f else it }

        val lt = Txt("Left thumb", "বাম বুড়ো আঙুল")
        val rt = Txt("Right thumb", "ডান বুড়ো আঙুল")
        val li = Txt("Left index finger", "বাম তর্জনী")
        val ri = Txt("Right index finger", "ডান তর্জনী")

        val joystick = HudButton("joystick", Txt("Joystick", "জয়স্টিক"), joyX, joyY, joySize, lt,
            Txt("Placed where the left thumb rests naturally, ${"%.0f".format(joySize)} mm wide so forward-diagonal moves don't slide off.", "বাম বুড়ো আঙুলের স্বাভাবিক জায়গায়, ${"%.0f".format(joySize)} মিমি চওড়া যাতে কোণাকুণি নড়ায় আঙুল পিছলে না যায়।"),
            Txt("Movement, strafing, sprint.", "চলাফেরা, স্ট্রেফ, স্প্রিন্ট।"))

        val buttons = when (layout) {
            FingerLayout.TWO -> listOf(
                joystick,
                HudButton("fire", Txt("Fire (right)", "ফায়ার (ডান)"), 0.80f, 0.64f + dragBias, fireSize, rt,
                    Txt("Low and inside the right thumb's arc so you can press and drag upward in one motion.", "ডান বুড়ো আঙুলের নাগালের মধ্যে নিচে, যাতে চেপে এক টানে উপরে ড্র্যাগ করা যায়।"),
                    Txt("Firing + drag headshot.", "ফায়ার + ড্র্যাগ হেডশট।")),
                HudButton("fire_left", Txt("Fire (left)", "ফায়ার (বাম)"), 0.20f, 0.42f, b * 0.85f, lt,
                    Txt("Small backup fire for when the right thumb is aiming.", "ডান আঙুল এইম করার সময় ব্যাকআপ ফায়ার।"),
                    Txt("Firing while turning.", "ঘুরতে ঘুরতে ফায়ার।")),
                HudButton("scope", Txt("Scope", "স্কোপ"), 0.91f, 0.42f, b * 0.8f, rt, Txt("Above Fire, a short thumb hop away.", "ফায়ারের উপরে, অল্প দূরে।"), Txt("Aim down sights.", "এইম ডাউন সাইট।")),
                HudButton("jump", Txt("Jump", "জাম্প"), 0.93f, 0.66f, b * 0.8f, rt, Txt("Right edge so a thumb roll from Fire reaches it.", "ডান কিনারে, ফায়ার থেকে আঙুল গড়িয়ে পৌঁছায়।"), Txt("Jump-shots.", "জাম্প-শট।")),
                HudButton("crouch", Txt("Crouch", "ক্রাউচ"), 0.86f, 0.86f, b * 0.75f, rt, Txt("Below Fire for quick crouch-spray.", "ফায়ারের নিচে, দ্রুত ক্রাউচ-স্প্রের জন্য।"), Txt("Crouch peeks.", "ক্রাউচ পিক।")),
                HudButton("gloo", Txt("Gloo Wall", "গ্লু ওয়াল"), 0.68f, 0.86f, b * 0.8f, rt, Txt("Bottom-centre-right; reachable without leaving the fire zone.", "নিচে ডান-মাঝে; ফায়ার জোন না ছেড়েই পৌঁছানো যায়।"), Txt("Instant cover.", "তাৎক্ষণিক কভার।")),
                HudButton("reload", Txt("Reload", "রিলোড"), 0.66f, 0.66f, b * 0.65f, rt, Txt("Left of Fire, used between fights.", "ফায়ারের বামে, ফাইটের ফাঁকে।"), Txt("Reload.", "রিলোড।")),
                HudButton("weapon", Txt("Weapon switch", "অস্ত্র বদল"), 0.50f, 0.90f, b * 0.9f, rt, Txt("Bottom centre, out of the drag path.", "নিচে মাঝে, ড্র্যাগের পথে নয়।"), Txt("Swap guns.", "অস্ত্র বদল।")),
            )
            FingerLayout.THREE -> listOf(
                joystick,
                HudButton("fire_left", Txt("Fire (left index)", "ফায়ার (বাম তর্জনী)"), mx(scan, 18.0), my(scan, 18.0), fireSize, li,
                    Txt("Top-left corner for the left index finger, freeing the right thumb to aim and drag continuously.", "উপরে-বামে বাম তর্জনীর জন্য, যাতে ডান আঙুল একটানা এইম ও ড্র্যাগ করতে পারে।"),
                    Txt("Fire while aiming — the core of 3-finger play.", "এইম করতে করতে ফায়ার — ৩-আঙুলের মূল কৌশল।")),
                HudButton("fire", Txt("Fire (right)", "ফায়ার (ডান)"), 0.82f, 0.66f + dragBias, b * 0.95f, rt, Txt("Backup fire for the right thumb.", "ডান আঙুলের ব্যাকআপ ফায়ার।"), Txt("Drag headshot.", "ড্র্যাগ হেডশট।")),
                HudButton("scope", Txt("Scope", "স্কোপ"), 0.91f, 0.44f, b * 0.8f, rt, Txt("Close to the aim area.", "এইম এলাকার কাছে।"), Txt("ADS.", "এইম ডাউন।")),
                HudButton("jump", Txt("Jump", "জাম্প"), 0.93f, 0.68f, b * 0.8f, rt, Txt("Right edge.", "ডান কিনারে।"), Txt("Jump-shots.", "জাম্প-শট।")),
                HudButton("crouch", Txt("Crouch", "ক্রাউচ"), 0.87f, 0.87f, b * 0.75f, rt, Txt("Below Fire.", "ফায়ারের নিচে।"), Txt("Crouch spray.", "ক্রাউচ স্প্রে।")),
                HudButton("gloo", Txt("Gloo Wall", "গ্লু ওয়াল"), mx(scan, 18.0) + 0.10f, my(scan, 16.0), b * 0.8f, li, Txt("Next to left fire — index finger rolls over to it.", "বাম ফায়ারের পাশে — তর্জনী গড়িয়ে পৌঁছায়।"), Txt("Fast walls mid-fight.", "ফাইটের মধ্যে দ্রুত ওয়াল।")),
                HudButton("reload", Txt("Reload", "রিলোড"), 0.68f, 0.68f, b * 0.65f, rt, Txt("Left of Fire.", "ফায়ারের বামে।"), Txt("Reload.", "রিলোড।")),
                HudButton("weapon", Txt("Weapon switch", "অস্ত্র বদল"), 0.50f, 0.90f, b * 0.9f, rt, Txt("Bottom centre.", "নিচে মাঝে।"), Txt("Swap guns.", "অস্ত্র বদল।")),
            )
            FingerLayout.FOUR -> listOf(
                joystick,
                HudButton("fire_left", Txt("Fire (left index)", "ফায়ার (বাম তর্জনী)"), mx(scan, 18.0), my(scan, 18.0), fireSize, li, Txt("Top-left for the left index.", "উপরে-বামে বাম তর্জনীর জন্য।"), Txt("Fire while aiming.", "এইম করতে করতে ফায়ার।")),
                HudButton("fire", Txt("Fire (right)", "ফায়ার (ডান)"), 0.80f, 0.68f + dragBias, b * 0.9f, rt, Txt("Backup fire.", "ব্যাকআপ ফায়ার।"), Txt("Drag headshot.", "ড্র্যাগ হেডশট।")),
                HudButton("scope", Txt("Scope", "স্কোপ"), 1f - mx(scan, 18.0), my(scan, 18.0), b * 0.85f, ri, Txt("Top-right for the right index so the thumb never leaves aim.", "উপরে-ডানে ডান তর্জনীর জন্য, যাতে বুড়ো আঙুল এইম ছাড়ে না।"), Txt("Scope while tracking.", "ট্র্যাক করতে করতে স্কোপ।")),
                HudButton("jump", Txt("Jump", "জাম্প"), 1f - mx(scan, 18.0) - 0.10f, my(scan, 16.0), b * 0.8f, ri, Txt("Right index — jump without stopping aim.", "ডান তর্জনী — এইম না থামিয়ে জাম্প।"), Txt("Jump-shots.", "জাম্প-শট।")),
                HudButton("crouch", Txt("Crouch", "ক্রাউচ"), 1f - mx(scan, 18.0), my(scan, 18.0) + 0.20f, b * 0.75f, ri, Txt("Under Scope for the right index.", "স্কোপের নিচে, ডান তর্জনীর জন্য।"), Txt("Crouch peeks.", "ক্রাউচ পিক।")),
                HudButton("gloo", Txt("Gloo Wall", "গ্লু ওয়াল"), mx(scan, 18.0) + 0.10f, my(scan, 16.0), b * 0.8f, li, Txt("Next to left fire.", "বাম ফায়ারের পাশে।"), Txt("Fast walls.", "দ্রুত ওয়াল।")),
                HudButton("reload", Txt("Reload", "রিলোড"), 0.68f, 0.70f, b * 0.65f, rt, Txt("Left of right Fire.", "ডান ফায়ারের বামে।"), Txt("Reload.", "রিলোড।")),
                HudButton("weapon", Txt("Weapon switch", "অস্ত্র বদল"), 0.50f, 0.90f, b * 0.9f, rt, Txt("Bottom centre.", "নিচে মাঝে।"), Txt("Swap guns.", "অস্ত্র বদল।")),
            )
        }
        return HudLayout("AI ${layout.label.en}", layout, buttons.map { clampInside(scan, it) })
    }

    private fun clampInside(scan: DeviceScan, b: HudButton): HudButton {
        val rx = mx(scan, b.sizeMm / 2.0 + 3.0)
        val ry = my(scan, b.sizeMm / 2.0 + 3.0)
        return b.copy(x = b.x.coerceIn(rx, 1f - rx), y = b.y.coerceIn(ry, 1f - ry))
    }

    fun apply(layout: HudLayout, changes: List<ButtonChange>): HudLayout = changes.fold(layout) { acc, c ->
        val b = acc.button(c.id) ?: return@fold acc
        acc.replace(b.copy(
            x = (b.x + c.dx).coerceIn(0.03f, 0.97f),
            y = (b.y + c.dy).coerceIn(0.03f, 0.97f),
            sizeMm = (b.sizeMm + c.dSizeMm).coerceIn(8f, 35f),
        ))
    }

    /** Human-readable position: % from left / % from top. */
    fun posText(b: HudButton) = "${(b.x * 100).roundToInt()}% → , ${(b.y * 100).roundToInt()}% ↓"

    /**
     * Free Fire's HUD size slider is relative to each button's default size, which is not
     * published. We give an approximate % assuming a ~15 mm default on a 6.5" phone; the UI
     * tells users to match the on-screen preview circle rather than trusting the % blindly.
     */
    fun approxGameSizePct(scan: DeviceScan, b: HudButton): Int {
        val defaultMm = 15.0 * (scan.heightMm / 68.0)
        return ((b.sizeMm / defaultMm) * 100).roundToInt().coerceIn(50, 200)
    }

    fun manualSteps(): List<Txt> = listOf(
        Txt("Open Free Fire → Settings (gear) → Controls → Custom HUD.", "Free Fire → সেটিংস → কন্ট্রোলস → কাস্টম HUD খুলুন।"),
        Txt("Take a screenshot of this preview or keep FF AI BOOSTER's overlay open in split screen if your phone supports it.", "এই প্রিভিউর স্ক্রিনশট নিন, অথবা সম্ভব হলে স্প্লিট স্ক্রিনে রাখুন।"),
        Txt("Drag each button to the position shown (the % values are from the left edge and top edge).", "প্রতিটি বাটন দেখানো জায়গায় টানুন (% মান বাম ও উপরের কিনারা থেকে)।"),
        Txt("Select the button and use the Size slider until it matches the circle size here (approx % shown).", "বাটন সিলেক্ট করে সাইজ স্লাইডার দিয়ে এখানের বৃত্তের মাপে আনুন (আনুমানিক % দেখানো আছে)।"),
        Txt("Tap Save in Free Fire, then go to Training Ground and use Calibration here to fine-tune.", "Free Fire-এ সেভ চাপুন, তারপর ট্রেনিং গ্রাউন্ডে গিয়ে এখানে ক্যালিব্রেশন করুন।"),
    )
}
