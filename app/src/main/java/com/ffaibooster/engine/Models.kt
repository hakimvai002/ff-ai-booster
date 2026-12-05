package com.ffaibooster.engine

/**
 * Pure-Kotlin data models (no Android imports) so the recommendation engine
 * can be unit-tested on the JVM.
 */

/** Bilingual text: English + Bengali. */
data class Txt(val en: String, val bn: String) {
    fun get(bengali: Boolean) = if (bengali) bn else en
}

/** A value that was either measured on the device or is not accessible. */
sealed class Measured<out T> {
    data class Value<T>(val v: T) : Measured<T>()
    data class NotAvailable(val reason: String) : Measured<Nothing>()

    fun orNull(): T? = (this as? Value<T>)?.v
}

fun <T> T?.measured(reason: String): Measured<T> =
    if (this == null) Measured.NotAvailable(reason) else Measured.Value(this)

data class DeviceScan(
    val timestamp: Long,
    // Device
    val brand: String,
    val manufacturer: String,
    val model: String,
    val device: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: Measured<String>,
    // Display (landscape-normalised: widthPx >= heightPx)
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val stableDensityDpi: Int,
    val xdpi: Float,
    val ydpi: Float,
    val refreshRateHz: Float,
    val supportedRefreshRates: List<Float>,
    // Hardware
    val socModel: Measured<String>,
    val cpuHardware: Measured<String>,
    val cpuCores: Int,
    val cpuAbi: String,
    val cpuMaxFreqMHz: Measured<Int>,
    val gpuRenderer: Measured<String>,
    val gpuVendor: Measured<String>,
    val totalRamMb: Long,
    val availRamMb: Long,
    val lowRamDevice: Boolean,
    val totalStorageMb: Long,
    val availStorageMb: Long,
    val batteryPct: Measured<Int>,
    val batteryTempC: Measured<Float>,
    val batteryStatus: Measured<String>,
    val batteryHealth: Measured<String>,
    val thermalStatus: Measured<Int>, // 0 none .. 6 shutdown (PowerManager constants)
    // Gaming
    val freeFireInstalled: Boolean,
    val freeFireMaxInstalled: Boolean,
    val freeFireVersion: Measured<String>,
    val powerSaveMode: Boolean,
    val benchmarkScore: Measured<Int>, // measured CPU score from in-app micro benchmark
    val benchmarkGpuNote: String = "",
    val touchSamplingRate: Measured<Int> = Measured.NotAvailable("Android does not expose touch sampling rate to apps"),
) {
    val physicalWidthIn: Double get() = widthPx / xdpiSafe()
    val physicalHeightIn: Double get() = heightPx / ydpiSafe()
    val diagonalIn: Double get() = kotlin.math.sqrt(physicalWidthIn * physicalWidthIn + physicalHeightIn * physicalHeightIn)
    val widthMm: Double get() = physicalWidthIn * 25.4
    val heightMm: Double get() = physicalHeightIn * 25.4
    val aspectRatio: Double get() = widthPx.toDouble() / heightPx.toDouble()
    val totalRamGb: Double get() = totalRamMb / 1024.0
    val maxRefresh: Float get() = (supportedRefreshRates + refreshRateHz).maxOrNull() ?: 60f

    // xdpi/ydpi are sometimes reported wrongly by OEMs; fall back to densityDpi if implausible.
    private fun xdpiSafe(): Double = if (xdpi in 100f..800f && kotlin.math.abs(xdpi - densityDpi) < densityDpi * 0.6) xdpi.toDouble() else densityDpi.toDouble()
    private fun ydpiSafe(): Double = if (ydpi in 100f..800f && kotlin.math.abs(ydpi - densityDpi) < densityDpi * 0.6) ydpi.toDouble() else densityDpi.toDouble()

    fun aspectLabel(): String {
        val r = aspectRatio
        return when {
            r >= 2.3 -> "21:9"
            r >= 2.15 -> "20:9"
            r >= 2.05 -> "19.5:9"
            r >= 1.95 -> "18:9"
            r >= 1.7 -> "16:9"
            else -> String.format("%.2f:1", r)
        }
    }
}

enum class PerfTier(val label: Txt) {
    LOW(Txt("Low-End", "লো-এন্ড")),
    MID(Txt("Mid-Range", "মিড-রেঞ্জ")),
    HIGH(Txt("High-End", "হাই-এন্ড")),
    GAMING(Txt("Gaming Phone", "গেমিং ফোন")),
}

data class PerfAnalysis(
    val tier: PerfTier,
    val score: Int, // 0..100
    val factors: List<Pair<Txt, Int>>, // factor + points contributed
    val warnings: List<Txt>,
)

enum class FingerLayout(val fingers: Int, val label: Txt) {
    TWO(2, Txt("2-Finger", "২-আঙুল")),
    THREE(3, Txt("3-Finger", "৩-আঙুল")),
    FOUR(4, Txt("4-Finger", "৪-আঙুল")),
}

enum class SensKey(val label: Txt) {
    GENERAL(Txt("General", "জেনারেল")),
    RED_DOT(Txt("Red Dot", "রেড ডট")),
    SCOPE_2X(Txt("2X Scope", "২X স্কোপ")),
    SCOPE_4X(Txt("4X Scope", "৪X স্কোপ")),
    SNIPER(Txt("Sniper Scope", "স্নাইপার স্কোপ")),
    FREE_LOOK(Txt("Free Look", "ফ্রি লুক")),
}

data class SensValue(
    val key: SensKey,
    val value: Int,
    val why: Txt,
    val helps: Txt,
    val howToTest: Txt,
    val needsAdjust: Txt,
)

data class SensitivityProfile(val values: Map<SensKey, Int>) {
    operator fun get(k: SensKey) = values[k] ?: 0
    fun with(k: SensKey, v: Int) = SensitivityProfile(values + (k to v.coerceIn(SENS_MIN, SENS_MAX)))

    companion object {
        /** Free Fire's sensitivity sliders currently run 0–200 (older versions: 0–100). */
        const val SENS_MIN = 0
        const val SENS_MAX = 200
    }
}

/** HUD button: centre position as fraction of landscape screen, size as physical diameter in mm. */
data class HudButton(
    val id: String,
    val name: Txt,
    val x: Float,
    val y: Float,
    val sizeMm: Float,
    val finger: Txt,
    val reason: Txt,
    val supports: Txt,
)

data class HudLayout(
    val name: String,
    val layout: FingerLayout,
    val buttons: List<HudButton>,
) {
    fun button(id: String) = buttons.firstOrNull { it.id == id }
    fun replace(b: HudButton) = copy(buttons = buttons.map { if (it.id == b.id) b else it })
}

data class DpiRecommendation(
    val currentDpi: Int,
    val stockDpi: Int,
    val recommendedDpi: Int,
    val physicalDpi: Int,
    val currentSmallestWidthDp: Int,
    val recommendedSmallestWidthDp: Int,
    val keepStock: Boolean,
    val why: Txt,
    val advantages: List<Txt>,
    val disadvantages: List<Txt>,
    val compatibility: Txt,
    val applySteps: List<String>,
    val restoreSteps: List<String>,
    val changedFromStock: Boolean,
)

data class GraphicsRec(
    val graphics: String, // Smooth / Standard / Ultra
    val highFps: Boolean,
    val fpsNote: Txt,
    val why: Txt,
    val refreshRec: Txt,
)

enum class AimFeedback(val label: Txt) {
    ABOVE_HEAD(Txt("Aim goes above the head", "এইম মাথার উপরে চলে যায়")),
    BELOW_HEAD(Txt("Aim stays below the head", "এইম মাথার নিচে থাকে")),
    TOO_FAST(Txt("Aim moves too fast", "এইম খুব দ্রুত নড়ে")),
    TOO_SLOW(Txt("Aim moves too slowly", "এইম খুব ধীরে নড়ে")),
    FIRE_UNCOMFORTABLE(Txt("Fire Button feels uncomfortable", "ফায়ার বাটন অস্বস্তিকর")),
    DRAG_DIFFICULT(Txt("Drag is difficult", "ড্র্যাগ করা কঠিন")),
    UNSTABLE(Txt("Aim is unstable / shaky", "এইম অস্থির / কাঁপে")),
    CLOSE_RANGE_HARD(Txt("Close-range aim is difficult", "ক্লোজ-রেঞ্জ এইম কঠিন")),
    LONG_RANGE_HARD(Txt("Long-range aim is difficult", "লং-রেঞ্জ এইম কঠিন")),
}

/** Which sight the player was using when they noticed the problem. */
enum class AimContext(val label: Txt, val key: SensKey) {
    NO_SCOPE(Txt("No scope / hip-fire", "স্কোপ ছাড়া"), SensKey.GENERAL),
    RED_DOT(Txt("Red Dot", "রেড ডট"), SensKey.RED_DOT),
    X2(Txt("2X", "২X"), SensKey.SCOPE_2X),
    X4(Txt("4X", "৪X"), SensKey.SCOPE_4X),
    SNIPER(Txt("Sniper", "স্নাইপার"), SensKey.SNIPER),
}

data class Adjustment(
    val sensChanges: Map<SensKey, Int>, // delta
    val buttonChanges: List<ButtonChange>,
    val explanation: Txt,
)

data class ButtonChange(val id: String, val dx: Float = 0f, val dy: Float = 0f, val dSizeMm: Float = 0f)

data class FeedbackEntry(
    val time: Long,
    val feedback: AimFeedback,
    val context: AimContext,
    val appliedDeltas: Map<SensKey, Int>,
)

data class PracticeSession(
    val time: Long,
    val mode: String,
    val minutes: Int,
    val shots: Int?,      // user reported
    val headshots: Int?,  // user reported
    val consistency: Int?, // user self-rating 1..5
) {
    val accuracyPct: Double? get() = if (shots != null && headshots != null && shots > 0) headshots * 100.0 / shots else null
}
