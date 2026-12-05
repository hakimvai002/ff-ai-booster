package com.ffaibooster.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** JVM unit tests for the recommendation engine. Run with ./gradlew test */
class EngineTest {

    @Test fun lowEndClassified() = EngineChecks.lowEnd()
    @Test fun flagshipClassified() = EngineChecks.flagship()
    @Test fun sensitivityInRangeAndOrdered() = EngineChecks.sensOrder()
    @Test fun calibrationHalvesOnOscillation() = EngineChecks.oscillation()
    @Test fun calibrationTouchesOnlyContextKey() = EngineChecks.onlyContext()
    @Test fun hudButtonsInsideScreen() = EngineChecks.hudInside()
    @Test fun dpiNeverBelow85PctStock() = EngineChecks.dpiBounds()
}

/** Plain checks, also runnable without JUnit (see EngineMain). */
object EngineChecks {
    fun scan(ram: Long, bench: Int?, gpu: String, w: Int, h: Int, dpi: Int, rr: Float, x: Float = dpi.toFloat()) = DeviceScan(
        0, "test", "test", "T1", "t1", "14", 34, Measured.Value("2026-10-01"),
        w, h, dpi, dpi, x, x, rr, listOf(rr),
        Measured.NotAvailable("n/a"), Measured.NotAvailable("n/a"), 8, "arm64-v8a", Measured.Value(2400),
        Measured.Value(gpu), Measured.Value("Qualcomm"), ram, ram / 2, false, 128_000, 60_000,
        Measured.Value(80), Measured.Value(32f), Measured.Value("Discharging"), Measured.Value("Good"), Measured.Value(0),
        true, false, Measured.Value("1.0"), false, if (bench == null) Measured.NotAvailable("x") else Measured.Value(bench),
    )

    val low get() = scan(3 * 1024, 700, "Mali-G52 MC2", 1600, 720, 320, 60f)
    val flag get() = scan(12 * 1024, 4500, "Adreno (TM) 750", 3120, 1440, 560, 120f)

    private fun check(c: Boolean, msg: String) { if (!c) throw AssertionError(msg) }

    fun lowEnd() { val p = PerformanceAnalyzer.analyze(low); check(p.tier == PerfTier.LOW, "low got ${p.tier} ${p.score}") }
    fun flagship() { val p = PerformanceAnalyzer.analyze(flag); check(p.tier == PerfTier.GAMING || p.tier == PerfTier.HIGH, "flag got ${p.tier} ${p.score}") }

    fun sensOrder() {
        for (s in listOf(low, flag)) for (l in FingerLayout.values()) {
            val sp = SensitivityEngine.generate(SensitivityEngine.Inputs(s, PerformanceAnalyzer.analyze(s), l))
            sp.values.values.forEach { check(it in 0..200, "range $it") }
            check(sp[SensKey.GENERAL] >= sp[SensKey.SCOPE_2X] && sp[SensKey.SCOPE_2X] >= sp[SensKey.SCOPE_4X] && sp[SensKey.SCOPE_4X] >= sp[SensKey.SNIPER], "order $sp")
        }
    }

    fun oscillation() {
        val h = listOf(
            FeedbackEntry(1, AimFeedback.ABOVE_HEAD, AimContext.NO_SCOPE, emptyMap()),
            FeedbackEntry(2, AimFeedback.BELOW_HEAD, AimContext.NO_SCOPE, emptyMap()),
        )
        val step = CalibrationEngine.stepFor(AimFeedback.ABOVE_HEAD, AimContext.NO_SCOPE, h)
        check(step == CalibrationEngine.BASE_STEP / 2, "step $step")
    }

    fun onlyContext() {
        val a = CalibrationEngine.adjust(AimFeedback.ABOVE_HEAD, AimContext.X2, emptyList(), emptyMap(), FingerLayout.TWO)
        check(a.sensChanges.keys == setOf(SensKey.SCOPE_2X), "keys ${a.sensChanges}")
        check(a.sensChanges[SensKey.SCOPE_2X] == -CalibrationEngine.BASE_STEP, "delta")
        val capped = CalibrationEngine.adjust(AimFeedback.ABOVE_HEAD, AimContext.X2, emptyList(), mapOf(SensKey.SCOPE_2X to -40), FingerLayout.TWO)
        check(capped.sensChanges[SensKey.SCOPE_2X] == 0, "cap")
    }

    fun hudInside() {
        for (s in listOf(low, flag)) for (l in FingerLayout.values()) {
            HudEngine.generate(s, l).buttons.forEach { check(it.x in 0f..1f && it.y in 0f..1f && it.sizeMm in 8f..35f, "${l} ${it.id} ${it.x},${it.y} ${it.sizeMm}") }
            val ids = HudEngine.generate(s, l).buttons.map { it.id }
            for (need in listOf("joystick", "fire", "scope", "jump", "crouch", "gloo", "reload", "weapon")) check(need in ids, "$l missing $need")
        }
    }

    fun dpiBounds() {
        for (s in listOf(low, flag)) {
            val d = DpiEngine.recommend(s)
            check(d.recommendedDpi >= (d.stockDpi * 0.85).toInt() - 1 && d.recommendedDpi <= (d.stockDpi * 1.05).toInt() + 1, "dpi ${d.recommendedDpi}")
        }
    }

    fun all() = listOf(::lowEnd, ::flagship, ::sensOrder, ::oscillation, ::onlyContext, ::hudInside, ::dpiBounds).forEach { it() }
}
