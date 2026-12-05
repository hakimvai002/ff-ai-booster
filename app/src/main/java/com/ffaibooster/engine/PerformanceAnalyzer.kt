package com.ffaibooster.engine

/**
 * Classifies the device using MEASURED facts (RAM, cores, clock, in-app benchmark,
 * refresh rate, thermal state) plus GPU-family hints from the GL renderer string.
 * Brand/model alone never decides the tier.
 */
object PerformanceAnalyzer {

    private val gamingBrands = listOf("asus_rog", "rog", "nubia", "redmagic", "black shark", "blackshark", "legion", "zte nubia")

    fun analyze(s: DeviceScan): PerfAnalysis {
        val factors = mutableListOf<Pair<Txt, Int>>()
        val warnings = mutableListOf<Txt>()

        // RAM (0..20)
        val ramPts = when {
            s.totalRamGb >= 11 -> 20
            s.totalRamGb >= 7.5 -> 16
            s.totalRamGb >= 5.5 -> 12
            s.totalRamGb >= 3.5 -> 8
            s.totalRamGb >= 2.5 -> 4
            else -> 1
        }
        factors += Txt("RAM %.1f GB".format(s.totalRamGb), "র‍্যাম %.1f GB".format(s.totalRamGb)) to ramPts

        // CPU benchmark (0..35) — measured
        val bench = s.benchmarkScore.orNull()
        val benchPts = if (bench == null) {
            // fallback: cores x clock
            val mhz = s.cpuMaxFreqMHz.orNull() ?: 1800
            val est = (s.cpuCores * mhz) / 1000 // e.g. 8 * 2400 / 1000 = 19
            (est * 1.2).toInt().coerceIn(3, 30)
        } else {
            // Benchmark calibrated so that ~900 ≈ entry 2019 phone, ~4000+ ≈ 2023 flagship
            (((bench - 600).coerceAtLeast(0)) / 100.0).toInt().coerceIn(0, 35)
        }
        factors += Txt(
            if (bench != null) "Measured CPU score $bench" else "CPU cores×clock (benchmark unavailable)",
            if (bench != null) "পরিমাপিত CPU স্কোর $bench" else "CPU কোর×ক্লক (বেঞ্চমার্ক নেই)",
        ) to benchPts

        // GPU family (0..25) — from GL renderer string
        val gpu = s.gpuRenderer.orNull()?.lowercase() ?: ""
        val gpuPts = gpuPoints(gpu)
        factors += Txt(
            "GPU: ${s.gpuRenderer.orNull() ?: "not detected"}",
            "GPU: ${s.gpuRenderer.orNull() ?: "শনাক্ত হয়নি"}",
        ) to gpuPts

        // Display refresh (0..10)
        val rr = s.maxRefresh
        val rrPts = when {
            rr >= 140 -> 10
            rr >= 115 -> 8
            rr >= 85 -> 5
            else -> 1
        }
        factors += Txt("Max refresh ${rr.toInt()} Hz", "সর্বোচ্চ রিফ্রেশ ${rr.toInt()} Hz") to rrPts

        // Storage headroom (0..5)
        val freePct = if (s.totalStorageMb > 0) s.availStorageMb * 100 / s.totalStorageMb else 50
        val stPts = when {
            freePct >= 25 && s.availStorageMb > 8000 -> 5
            freePct >= 10 -> 3
            else -> 0
        }
        factors += Txt("Free storage $freePct%", "ফাঁকা স্টোরেজ $freePct%") to stPts
        if (freePct < 10) warnings += Txt(
            "Storage is under 10% free — this can cause stutter and slow loading.",
            "স্টোরেজ ১০%-এর কম ফাঁকা — গেম ল্যাগ ও ধীর লোডিং হতে পারে।"
        )

        // Thermal penalty (0..-10)
        val th = s.thermalStatus.orNull()
        val thPts = when (th) {
            null, 0 -> 0
            1 -> -2
            2 -> -5
            else -> -10
        }
        if (thPts < 0) {
            factors += Txt("Thermal throttling state $th", "থার্মাল থ্রটলিং অবস্থা $th") to thPts
            warnings += Txt("Phone is currently warm — measured performance may be lower than normal. Re-scan when cool.",
                "ফোন এখন গরম — পারফরম্যান্স কম দেখাতে পারে। ঠান্ডা হলে আবার স্ক্যান করুন।")
        }
        val temp = s.batteryTempC.orNull()
        if (temp != null && temp >= 42f) warnings += Txt(
            "Battery temperature %.1f°C is high.".format(temp), "ব্যাটারির তাপমাত্রা %.1f°C — বেশি।".format(temp))

        if (s.lowRamDevice) warnings += Txt("Android reports this as a low-RAM device.", "Android এটিকে কম-র‍্যাম ডিভাইস হিসেবে দেখায়।")
        if (s.powerSaveMode) warnings += Txt("Battery Saver is ON — it limits CPU speed during games.", "ব্যাটারি সেভার চালু — গেমে CPU গতি কমিয়ে দেয়।")

        val score = factors.sumOf { it.second }.coerceIn(0, 100)
        val brandKey = (s.brand + " " + s.model + " " + s.device).lowercase()
        val gamingBrand = gamingBrands.any { brandKey.contains(it) }

        val tier = when {
            score >= 72 && (rr >= 115 || gamingBrand) && s.totalRamGb >= 7.5 -> PerfTier.GAMING
            score >= 58 -> PerfTier.HIGH
            score >= 35 -> PerfTier.MID
            else -> PerfTier.LOW
        }
        return PerfAnalysis(tier, score, factors, warnings)
    }

    internal fun gpuPoints(gpu: String): Int {
        if (gpu.isBlank()) return 8
        Regex("adreno.*?(\\d{3})").find(gpu)?.let {
            val n = it.groupValues[1].toInt()
            return when {
                n >= 730 -> 25
                n >= 700 -> 21  // 7xx gen
                n >= 640 -> 19
                n >= 618 -> 14
                n >= 610 -> 9
                n >= 600 -> 7
                n >= 500 -> 5
                else -> 3
            }
        }
        Regex("mali-g(\\d+)").find(gpu)?.let {
            val n = it.groupValues[1].toInt()
            val mc = Regex("mc(\\d+)").find(gpu)?.groupValues?.get(1)?.toIntOrNull() ?: 1
            return when {
                n >= 710 -> 23
                n >= 610 && mc >= 4 -> 18
                n >= 610 -> 14
                n >= 77 -> 17
                n >= 76 -> 15
                n >= 68 -> 12
                n >= 57 -> 10
                n >= 52 -> 6
                else -> 4
            }
        }
        if (gpu.contains("immortalis")) return 25
        if (gpu.contains("xclipse")) return 22
        if (gpu.contains("powervr")) return 4
        if (gpu.contains("mali-t")) return 3
        return 8
    }
}
