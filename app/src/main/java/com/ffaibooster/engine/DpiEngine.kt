package com.ffaibooster.engine

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * DPI (display density) recommendation.
 *
 * Honest facts this engine is built on:
 * - Android "DPI" here is the logical display density (`wm density`). It changes how big the
 *   Android UI is drawn. Free Fire renders its own 3D scene and HUD; density does NOT change
 *   game sensitivity, touch sampling or accuracy directly.
 * - A slightly lower density shows more content and can make Free Fire's HUD controls look a
 *   bit smaller on some phones, which some players prefer. A higher number is not "better".
 * - Changing it needs ADB (`adb shell wm density N`). Apps can't change it without root.
 */
object DpiEngine {

    private const val TARGET_SW_DP = 400 // comfortable smallest-width for gaming phones

    fun recommend(s: DeviceScan): DpiRecommendation {
        val shortPx = min(s.widthPx, s.heightPx)
        val current = s.densityDpi
        val stock = if (s.stableDensityDpi > 0) s.stableDensityDpi else current
        val curSw = (shortPx * 160.0 / current).roundToInt()
        val physical = ((s.xdpi + s.ydpi) / 2f).roundToInt()

        // Density that would give ~400 dp smallest width, rounded to 10.
        var target = ((shortPx * 160.0 / TARGET_SW_DP) / 10.0).roundToInt() * 10
        // Never go more than 15% below or 5% above stock — keeps UI usable and safe.
        target = target.coerceIn((stock * 0.85).roundToInt(), (stock * 1.05).roundToInt())
        val stockSw = (shortPx * 160.0 / stock).roundToInt()
        val keepStock = kotlin.math.abs(target - stock) <= stock * 0.04 || stockSw >= TARGET_SW_DP - 10
        val rec = if (keepStock) stock else target
        val recSw = (shortPx * 160.0 / rec).roundToInt()

        val why = if (keepStock) Txt(
            "Your stock density ($stock) already gives a ${stockSw} dp wide layout, which is in the comfortable range. Changing it would not meaningfully help gameplay, so the best value is to keep stock.",
            "আপনার স্টক ডেনসিটি ($stock) ইতিমধ্যে ${stockSw} dp লেআউট দেয়, যা আরামদায়ক। বদলালে গেমপ্লেতে তেমন লাভ নেই, তাই স্টক রাখাই সেরা।",
        ) else Txt(
            "Your stock density ($stock) gives a ${stockSw} dp layout, which makes Android UI elements large on this ${"%.1f".format(s.diagonalIn)}\" screen. $rec gives about $recSw dp — more visible space while staying within 15% of stock so text stays readable.",
            "আপনার স্টক ডেনসিটি ($stock) ${stockSw} dp লেআউট দেয়, যাতে এই ${"%.1f".format(s.diagonalIn)}\" স্ক্রিনে UI বড় দেখায়। $rec দিলে প্রায় $recSw dp — বেশি জায়গা, আবার স্টকের ১৫%-এর মধ্যে তাই লেখা পড়া যায়।",
        )
        val adv = listOf(
            Txt("More content visible on screen (menus, notifications).", "স্ক্রিনে বেশি কনটেন্ট দেখা যায়।"),
            Txt("On some phones Free Fire's HUD buttons appear slightly smaller, leaving more view area.", "কিছু ফোনে Free Fire-এর HUD বাটন একটু ছোট দেখায়, দেখার জায়গা বাড়ে।"),
        )
        val dis = listOf(
            Txt("Affects the ENTIRE Android interface — text, icons and apps get smaller.", "পুরো Android ইন্টারফেস প্রভাবিত হয় — লেখা, আইকন ছোট হয়।"),
            Txt("Some launchers/OEM skins may show layout glitches until you reset.", "কিছু লঞ্চার/স্কিনে রিসেট না করা পর্যন্ত লেআউট সমস্যা হতে পারে।"),
            Txt("It does NOT directly improve headshots or touch accuracy.", "এটি সরাসরি হেডশট বা টাচ নির্ভুলতা বাড়ায় না।"),
        )
        val compat = Txt(
            "Manual via ADB (no root). Works on Android 4.3+; some Xiaomi/Samsung builds reset it after reboot.",
            "ADB দিয়ে ম্যানুয়াল (রুট লাগবে না)। Android 4.3+-এ কাজ করে; কিছু Xiaomi/Samsung-এ রিবুটে রিসেট হয়।",
        )
        return DpiRecommendation(
            currentDpi = current, stockDpi = stock, recommendedDpi = rec, physicalDpi = physical,
            currentSmallestWidthDp = curSw, recommendedSmallestWidthDp = recSw,
            keepStock = keepStock, why = why, advantages = adv, disadvantages = dis, compatibility = compat,
            applySteps = listOf(
                "Settings → About phone → tap Build number 7 times (enables Developer options)",
                "Settings → Developer options → enable USB debugging",
                "Install Android platform-tools on a computer, connect the phone by USB, accept the prompt",
                "adb shell wm density $rec",
                "Re-open FF AI BOOSTER → Smart DPI to confirm the change was detected",
            ),
            restoreSteps = listOf(
                "adb shell wm density reset",
                "Or: Developer options → Smallest width → set back to ${stockSw} (where available)",
            ),
            changedFromStock = current != stock,
        )
    }
}
