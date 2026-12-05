package com.ffaibooster.engine

/** Generates the 11 named setups (section 12) and the one primary configuration. */
object ProfileGenerator {

    data class Setup(
        val id: String,
        val name: Txt,
        val layout: FingerLayout,
        val style: SensitivityEngine.Style,
        val graphics: GraphicsEngine.Profile,
        val description: Txt,
    )

    fun allSetups(perf: PerfAnalysis): List<Setup> {
        val g = when (perf.tier) {
            PerfTier.LOW -> GraphicsEngine.Profile.LOW_END
            PerfTier.MID -> GraphicsEngine.Profile.SMOOTH
            PerfTier.HIGH -> GraphicsEngine.Profile.BALANCED
            PerfTier.GAMING -> GraphicsEngine.Profile.HIGH_PERF
        }

        return listOf(
            Setup("best2", Txt("Best 2-Finger Setup", "সেরা ২-আঙুল সেটআপ"), FingerLayout.TWO, SensitivityEngine.Style.BALANCED, g, Txt("Thumbs only — easiest to learn.", "শুধু বুড়ো আঙুল — শেখা সহজ।")),
            Setup("best3", Txt("Best 3-Finger Setup", "সেরা ৩-আঙুল সেটআপ"), FingerLayout.THREE, SensitivityEngine.Style.BALANCED, g, Txt("Left index fires so the right thumb aims freely.", "বাম তর্জনী ফায়ার করে, ডান আঙুল মুক্তভাবে এইম করে।")),
            Setup("best4", Txt("Best 4-Finger Setup", "সেরা ৪-আঙুল সেটআপ"), FingerLayout.FOUR, SensitivityEngine.Style.BALANCED, g, Txt("Both index fingers handle actions; most control, hardest to learn.", "দুই তর্জনী অ্যাকশন সামলায়; সবচেয়ে নিয়ন্ত্রণ, শেখা কঠিন।")),
            Setup("drag", Txt("Drag Headshot Setup", "ড্র্যাগ হেডশট সেটআপ"), FingerLayout.TWO, SensitivityEngine.Style.DRAG_HEADSHOT, g, Txt("Higher General and a lower, larger Fire Button for upward drags.", "বেশি জেনারেল আর নিচে বড় ফায়ার বাটন — উপরে ড্র্যাগের জন্য।")),
            Setup("close", Txt("Close-Range Setup", "ক্লোজ-রেঞ্জ সেটআপ"), FingerLayout.THREE, SensitivityEngine.Style.CLOSE_RANGE, g, Txt("Faster turning for rush gameplay.", "রাশ খেলার জন্য দ্রুত ঘোরা।")),
            Setup("long", Txt("Long-Range Setup", "লং-রেঞ্জ সেটআপ"), FingerLayout.THREE, SensitivityEngine.Style.LONG_RANGE, g, Txt("Lower scope values for stable distance shots.", "দূরের শটে স্থিরতার জন্য কম স্কোপ মান।")),
            Setup("balanced", Txt("Balanced Gameplay", "ব্যালান্সড গেমপ্লে"), FingerLayout.TWO, SensitivityEngine.Style.BALANCED, GraphicsEngine.Profile.BALANCED, Txt("All-round default.", "সব কিছুর জন্য ডিফল্ট।")),
            Setup("lowend", Txt("Low-End Phone Setup", "লো-এন্ড ফোন সেটআপ"), FingerLayout.TWO, SensitivityEngine.Style.BALANCED, GraphicsEngine.Profile.LOW_END, Txt("Smooth graphics, normal FPS.", "স্মুথ গ্রাফিক্স, নরমাল FPS।")),
            Setup("highperf", Txt("High-Performance Setup", "হাই-পারফরম্যান্স সেটআপ"), FingerLayout.THREE, SensitivityEngine.Style.ADVANCED, GraphicsEngine.Profile.HIGH_PERF, Txt("Highest FPS the game offers.", "গেমে থাকা সর্বোচ্চ FPS।")),
            Setup("beginner", Txt("Beginner Setup", "বিগিনার সেটআপ"), FingerLayout.TWO, SensitivityEngine.Style.BEGINNER, g, Txt("Slower sensitivity that is easier to control.", "ধীর সেনসিটিভিটি, নিয়ন্ত্রণ সহজ।")),
            Setup("advanced", Txt("Advanced Player Setup", "অ্যাডভান্সড প্লেয়ার সেটআপ"), FingerLayout.FOUR, SensitivityEngine.Style.ADVANCED, g, Txt("Faster values for experienced claw players.", "অভিজ্ঞ ক্ল প্লেয়ারদের জন্য দ্রুত মান।")),
        )
    }

    /** Which finger layout the AI recommends when the user hasn't chosen one. */
    fun recommendedLayout(scan: DeviceScan): FingerLayout = when {
        scan.diagonalIn >= 6.6 -> FingerLayout.THREE // big screens: index finger reaches top corners comfortably
        else -> FingerLayout.TWO
    }
}
