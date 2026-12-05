package com.ffaibooster.engine

import kotlin.math.roundToInt

/**
 * Generates ONE primary sensitivity profile from measured screen size, refresh rate,
 * performance tier and finger layout, then layers the player's calibration offsets on top.
 *
 * These are starting points derived from rules, not guaranteed values. The calibration
 * loop (CalibrationEngine) is what makes them personal.
 */
object SensitivityEngine {

    data class Inputs(
        val scan: DeviceScan,
        val perf: PerfAnalysis,
        val layout: FingerLayout,
        val style: Style = Style.BALANCED,
    )

    enum class Style { BALANCED, DRAG_HEADSHOT, CLOSE_RANGE, LONG_RANGE, BEGINNER, ADVANCED }

    // Baseline on the 0..200 scale for a 6.5" 60 Hz mid-range phone with 2-finger controls.
    private val base = mapOf(
        SensKey.GENERAL to 120,
        SensKey.RED_DOT to 110,
        SensKey.SCOPE_2X to 100,
        SensKey.SCOPE_4X to 90,
        SensKey.SNIPER to 60,
        SensKey.FREE_LOOK to 80,
    )

    fun generate(i: Inputs): SensitivityProfile {
        val diag = i.scan.diagonalIn
        // Bigger screen = longer thumb travel for the same camera turn → raise sensitivity.
        val screenAdj = ((diag - 6.5) * 10).roundToInt().coerceIn(-15, 20)
        // Frame drops on weak phones make high sensitivity jumpy → lower a bit.
        val perfAdj = when (i.perf.tier) {
            PerfTier.LOW -> -10
            PerfTier.MID -> 0
            PerfTier.HIGH -> 5
            PerfTier.GAMING -> 8
        }
        // Higher refresh gives smoother camera updates, so fine tracking stays controllable.
        val rrAdj = when {
            i.scan.maxRefresh >= 115 -> 6
            i.scan.maxRefresh >= 85 -> 3
            else -> 0
        }
        // With only 2 thumbs, the aim thumb also fires, so a faster camera saves travel.
        val layoutAdj = when (i.layout) {
            FingerLayout.TWO -> 6
            FingerLayout.THREE -> 0
            FingerLayout.FOUR -> -6
        }
        val styleAdj: (SensKey) -> Int = { k ->
            when (i.style) {
                Style.BALANCED -> 0
                Style.DRAG_HEADSHOT -> when (k) { SensKey.GENERAL -> 12; SensKey.RED_DOT -> 8; else -> 0 }
                Style.CLOSE_RANGE -> when (k) { SensKey.GENERAL -> 10; SensKey.RED_DOT -> 6; SensKey.FREE_LOOK -> 5; else -> 0 }
                Style.LONG_RANGE -> when (k) { SensKey.SCOPE_4X -> -12; SensKey.SNIPER -> -10; SensKey.SCOPE_2X -> -6; else -> 0 }
                Style.BEGINNER -> -12
                Style.ADVANCED -> 8
            }
        }
        val values = base.mapValues { (k, b) ->
            val scopeScale = when (k) { // scopes move less with screen size; sniper least
                SensKey.GENERAL, SensKey.RED_DOT, SensKey.FREE_LOOK -> 1.0
                SensKey.SCOPE_2X -> 0.8
                SensKey.SCOPE_4X -> 0.6
                SensKey.SNIPER -> 0.4
            }
            val v = b + ((screenAdj + perfAdj + rrAdj + layoutAdj) * scopeScale).roundToInt() + styleAdj(k)
            v.coerceIn(SensitivityProfile.SENS_MIN, SensitivityProfile.SENS_MAX)
        }
        return SensitivityProfile(values)
    }

    fun applyOffsets(p: SensitivityProfile, offsets: Map<SensKey, Int>): SensitivityProfile =
        SensitivityProfile(p.values.mapValues { (k, v) -> (v + (offsets[k] ?: 0)).coerceIn(0, 200) })

    fun explain(i: Inputs, p: SensitivityProfile, offsets: Map<SensKey, Int>): List<SensValue> {
        val d = "%.1f".format(i.scan.diagonalIn)
        val tier = i.perf.tier.label
        val cal = { k: SensKey ->
            val o = offsets[k] ?: 0
            if (o == 0) Txt("", "") else Txt(" Includes your calibration change of ${sign(o)}.", " আপনার ক্যালিব্রেশন পরিবর্তন ${sign(o)} যুক্ত।")
        }
        fun why(k: SensKey, en: String, bn: String) = Txt(
            "Based on your $d\" screen, ${tier.en} performance, ${i.scan.maxRefresh.toInt()} Hz display and ${i.layout.label.en} controls. $en${cal(k).en}",
            "আপনার $d\" স্ক্রিন, ${tier.bn} পারফরম্যান্স, ${i.scan.maxRefresh.toInt()} Hz ডিসপ্লে ও ${i.layout.label.bn} কন্ট্রোল অনুযায়ী। $bn${cal(k).bn}",
        )
        val adjustHint = Txt(
            "Test first. Only change it if the Calibration screen shows a consistent problem over 3+ rounds.",
            "আগে টেস্ট করুন। ক্যালিব্রেশনে ৩+ রাউন্ডে একই সমস্যা হলে তবেই বদলান।",
        )
        return listOf(
            SensValue(SensKey.GENERAL, p[SensKey.GENERAL],
                why(SensKey.GENERAL, "This is the main camera speed and the one drag headshots depend on most.", "এটি মূল ক্যামেরা গতি — ড্র্যাগ হেডশট এর উপর সবচেয়ে বেশি নির্ভর করে।"),
                Txt("Turning, close-range fights and the upward drag from body to head.", "ঘোরা, ক্লোজ-রেঞ্জ ফাইট এবং বডি থেকে মাথায় উপরের দিকে ড্র্যাগ।"),
                Txt("Training Ground: stand 5–8 m from a dummy, aim at the chest, then drag up in one smooth move. Repeat 20 times.", "ট্রেনিং গ্রাউন্ডে ডামি থেকে ৫–৮ মিটার দূরে বুকে এইম করে এক টানে উপরে ড্র্যাগ করুন। ২০ বার।"),
                adjustHint),
            SensValue(SensKey.RED_DOT, p[SensKey.RED_DOT],
                why(SensKey.RED_DOT, "Slightly below General so small corrections stay steady when aiming down sights.", "জেনারেলের একটু কম, যাতে এইম-ডাউন অবস্থায় ছোট সংশোধন স্থির থাকে।"),
                Txt("Close-to-mid range with SMG/AR red-dot sights.", "SMG/AR রেড ডট দিয়ে কাছ থেকে মাঝারি দূরত্ব।"),
                Txt("Track a moving dummy at 15–20 m with Red Dot for 30 seconds; the dot should stay on the upper body.", "চলমান ডামিকে ১৫–২০ মিটারে ৩০ সেকেন্ড রেড ডট দিয়ে ট্র্যাক করুন; ডট উপরের শরীরে থাকা উচিত।"),
                adjustHint),
            SensValue(SensKey.SCOPE_2X, p[SensKey.SCOPE_2X],
                why(SensKey.SCOPE_2X, "Lower than Red Dot because the zoomed view magnifies finger movement.", "রেড ডটের চেয়ে কম, কারণ জুমে আঙুলের নড়াচড়া বড় দেখায়।"),
                Txt("Mid-range spraying and recoil control.", "মাঝারি দূরত্বে স্প্রে ও রিকয়েল নিয়ন্ত্রণ।"),
                Txt("Spray 15 bullets at a 30 m target, pulling down slowly. Check whether the spread climbs over the head.", "৩০ মিটারে ১৫ গুলি স্প্রে করুন, ধীরে নিচে টেনে। স্প্রে মাথার উপরে উঠছে কিনা দেখুন।"),
                adjustHint),
            SensValue(SensKey.SCOPE_4X, p[SensKey.SCOPE_4X],
                why(SensKey.SCOPE_4X, "Lower again for stable long-range tracking.", "লং-রেঞ্জ ট্র্যাকিং স্থির রাখতে আরও কম।"),
                Txt("Long-range taps and short bursts.", "দূর থেকে ট্যাপ ও ছোট বার্স্ট।"),
                Txt("Tap-fire at a 60–80 m target. You should be able to move the crosshair one head-width without overshooting.", "৬০–৮০ মিটারে ট্যাপ করুন। ক্রসহেয়ার এক মাথা-সমান সরাতে পারলে ও ওভারশুট না হলে ঠিক আছে।"),
                adjustHint),
            SensValue(SensKey.SNIPER, p[SensKey.SNIPER],
                why(SensKey.SNIPER, "Kept lowest because 8x zoom turns tiny thumb movement into large aim movement.", "সবচেয়ে কম, কারণ ৮x জুমে সামান্য নড়াচড়াও বড় হয়ে যায়।"),
                Txt("AWM/M82B/Kar98 single shots.", "AWM/M82B/Kar98 সিঙ্গেল শট।"),
                Txt("Scope in and place the crosshair on the head of 5 dummies in a row, 3 seconds each.", "স্কোপ করে পরপর ৫টি ডামির মাথায় ৩ সেকেন্ড করে ক্রসহেয়ার রাখুন।"),
                adjustHint),
            SensValue(SensKey.FREE_LOOK, p[SensKey.FREE_LOOK],
                why(SensKey.FREE_LOOK, "Moderate value — it only moves the camera, not your aim.", "মাঝারি মান — এটি শুধু ক্যামেরা ঘোরায়, এইম নয়।"),
                Txt("Looking around while running or driving.", "দৌড়ানো বা গাড়ি চালানোর সময় চারপাশ দেখা।"),
                Txt("Drive a vehicle and use the eye button to check behind you; it should feel quick but not dizzy.", "গাড়ি চালাতে চালাতে চোখ বাটন দিয়ে পেছনে দেখুন; দ্রুত কিন্তু মাথা ঘোরানো নয় এমন লাগা উচিত।"),
                Txt("Rarely needs calibration — change only for comfort.", "সাধারণত ক্যালিব্রেশন লাগে না — আরামের জন্য বদলাতে পারেন।")),
        )
    }

    private fun sign(v: Int) = if (v > 0) "+$v" else "$v"
}
