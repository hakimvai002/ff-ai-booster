package com.ffaibooster.engine

/**
 * Graphics/FPS and battery-profile recommendations.
 * Free Fire offers Graphics: Smooth / Standard / Ultra (Max adds Ultra/HDR on some phones)
 * and a "High FPS" toggle whose availability Garena decides per device. The app cannot read
 * the game's whitelist, so FPS beyond 60 is always stated as "if the game offers it".
 */
object GraphicsEngine {

    enum class Profile(val label: Txt) {
        SMOOTH(Txt("Smooth", "স্মুথ")),
        BALANCED(Txt("Balanced", "ব্যালান্সড")),
        HIGH_PERF(Txt("High Performance", "হাই পারফরম্যান্স")),
        BATTERY(Txt("Battery Saving", "ব্যাটারি সেভিং")),
        LOW_END(Txt("Low-End Device", "লো-এন্ড ডিভাইস")),
    }

    fun primaryProfile(perf: PerfAnalysis, scan: DeviceScan): Profile {
        val batt = scan.batteryPct.orNull() ?: 100
        return when {
            batt < 20 -> Profile.BATTERY
            perf.tier == PerfTier.LOW -> Profile.LOW_END
            perf.tier == PerfTier.MID -> Profile.SMOOTH
            perf.tier == PerfTier.HIGH -> Profile.BALANCED
            else -> Profile.HIGH_PERF
        }
    }

    fun recommend(p: Profile, scan: DeviceScan): GraphicsRec {
        val rr = scan.maxRefresh.toInt()
        val highRr = rr > 61
        val fpsHigh = Txt(
            if (highRr) "Turn on High FPS. Your display supports up to $rr Hz; choose 90/120 FPS only if Free Fire lists it for your phone." else "Turn on High FPS (60). Your display is 60 Hz, so higher game FPS would not be shown.",
            if (highRr) "High FPS চালু করুন। ডিসপ্লে $rr Hz পর্যন্ত; Free Fire আপনার ফোনে 90/120 দেখালে তবেই বেছে নিন।" else "High FPS (60) চালু করুন। ডিসপ্লে 60 Hz, তাই এর বেশি FPS দেখা যাবে না।",
        )
        val fpsNormal = Txt("Keep High FPS OFF — stable 30–40 FPS feels better than an unstable 60.", "High FPS বন্ধ রাখুন — অস্থির 60-এর চেয়ে স্থির 30–40 ভালো।")
        val refresh = Txt(
            if (highRr) "Set the phone's display refresh to the highest ($rr Hz) or Adaptive in Display settings." else "Your display supports 60 Hz only.",
            if (highRr) "ডিসপ্লে সেটিংসে রিফ্রেশ রেট সর্বোচ্চ ($rr Hz) বা অ্যাডাপটিভ দিন।" else "আপনার ডিসপ্লে শুধু 60 Hz সাপোর্ট করে।",
        )
        return when (p) {
            Profile.LOW_END -> GraphicsRec("Smooth", false, fpsNormal,
                Txt("Weak GPU/RAM: Smooth graphics keeps frame time stable, which matters more for aim than visuals.", "দুর্বল GPU/RAM: স্মুথ গ্রাফিক্সে ফ্রেম স্থির থাকে, এইমের জন্য যা বেশি জরুরি।"),
                Txt("Use 60 Hz to save heat.", "তাপ কমাতে 60 Hz ব্যবহার করুন।"))
            Profile.SMOOTH -> GraphicsRec("Smooth", true, fpsHigh,
                Txt("Smooth + High FPS gives the most consistent frame rate on mid-range hardware.", "মিড-রেঞ্জে স্মুথ + High FPS সবচেয়ে স্থির ফ্রেম রেট দেয়।"), refresh)
            Profile.BALANCED -> GraphicsRec("Standard", true, fpsHigh,
                Txt("Your hardware can hold High FPS on Standard with headroom for long matches.", "আপনার হার্ডওয়্যার স্ট্যান্ডার্ডে High FPS লম্বা ম্যাচেও ধরে রাখতে পারে।"), refresh)
            Profile.HIGH_PERF -> GraphicsRec("Standard", true, fpsHigh,
                Txt("Ultra is possible, but Standard + highest FPS keeps temperature lower in long sessions and frame rate is what helps aim.", "আল্ট্রা সম্ভব, কিন্তু স্ট্যান্ডার্ড + সর্বোচ্চ FPS লম্বা সেশনে তাপ কম রাখে, আর এইমে FPS-ই কাজে লাগে।"), refresh)
            Profile.BATTERY -> GraphicsRec("Smooth", false, fpsNormal,
                Txt("Battery is low: Smooth with normal FPS can roughly extend play time.", "ব্যাটারি কম: স্মুথ ও নরমাল FPS-এ বেশি সময় খেলা যায়।"),
                Txt("Use 60 Hz to save battery.", "ব্যাটারি বাঁচাতে 60 Hz।"))
        }
    }

    // ---------------- Battery optimizer ----------------
    enum class BatteryMode(val label: Txt) {
        SAVER(Txt("Battery Saver", "ব্যাটারি সেভার")),
        GAMING(Txt("Gaming Battery Mode", "গেমিং ব্যাটারি মোড")),
        LOW_BATT(Txt("Low Battery Gaming", "লো ব্যাটারি গেমিং")),
        BALANCED(Txt("Balanced Performance", "ব্যালান্সড পারফরম্যান্স")),
        TEMP(Txt("Temperature Protection", "তাপমাত্রা সুরক্ষা")),
    }

    data class BatteryPlan(
        val mode: BatteryMode,
        val brightnessPct: Int,
        val fps: Txt,
        val graphics: String,
        val refreshHz: Int,
        val background: Txt,
        val why: Txt,
    )

    fun recommendBatteryMode(scan: DeviceScan, liveBatt: Int?, liveTemp: Float?, thermal: Int?): BatteryMode {
        val b = liveBatt ?: scan.batteryPct.orNull() ?: 100
        val t = liveTemp ?: scan.batteryTempC.orNull()
        return when {
            (t != null && t >= 41f) || (thermal ?: 0) >= 2 -> BatteryMode.TEMP
            b < 15 -> BatteryMode.LOW_BATT
            b < 35 -> BatteryMode.SAVER
            b >= 70 -> BatteryMode.GAMING
            else -> BatteryMode.BALANCED
        }
    }

    fun batteryPlan(m: BatteryMode, scan: DeviceScan): BatteryPlan {
        val maxRr = scan.maxRefresh.toInt()
        val noBg = Txt("Close other apps before playing; keep sync for messaging apps on.", "খেলার আগে অন্য অ্যাপ বন্ধ করুন; মেসেজিং অ্যাপের সিঙ্ক চালু রাখুন।")
        return when (m) {
            BatteryMode.SAVER -> BatteryPlan(m, 40, Txt("Normal FPS", "নরমাল FPS"), "Smooth", 60, noBg,
                Txt("Lower brightness and 60 Hz are the biggest battery savers on phones.", "কম ব্রাইটনেস ও 60 Hz সবচেয়ে বেশি ব্যাটারি বাঁচায়।"))
            BatteryMode.GAMING -> BatteryPlan(m, 70, Txt("High FPS", "হাই FPS"), "Standard", maxRr, noBg,
                Txt("Battery is healthy, so performance comes first.", "ব্যাটারি যথেষ্ট, তাই পারফরম্যান্স আগে।"))
            BatteryMode.LOW_BATT -> BatteryPlan(m, 30, Txt("Normal FPS", "নরমাল FPS"), "Smooth", 60, noBg,
                Txt("Under 15%: minimum drain to finish the match. Charge after.", "১৫%-এর নিচে: ম্যাচ শেষ করার জন্য সর্বনিম্ন খরচ। পরে চার্জ দিন।"))
            BatteryMode.BALANCED -> BatteryPlan(m, 55, Txt("High FPS", "হাই FPS"), "Smooth", if (maxRr >= 90) 90 else 60, noBg,
                Txt("Middle ground between smoothness and battery life.", "স্মুথনেস ও ব্যাটারির মাঝামাঝি।"))
            BatteryMode.TEMP -> BatteryPlan(m, 45, Txt("Normal FPS until cool", "ঠান্ডা না হওয়া পর্যন্ত নরমাল FPS"), "Smooth", 60,
                Txt("Remove the case, avoid playing while charging, stop if over 45°C.", "কভার খুলুন, চার্জে রেখে খেলবেন না, ৪৫°C-এর বেশি হলে থামুন।"),
                Txt("The phone is hot; Android will throttle anyway, so reduce load to keep FPS stable.", "ফোন গরম; Android এমনিতেই গতি কমাবে, তাই লোড কমিয়ে FPS স্থির রাখুন।"))
        }
    }
}
