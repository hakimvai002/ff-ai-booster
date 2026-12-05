package com.ffaibooster.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ffaibooster.data.ConfigSnapshot
import com.ffaibooster.data.GamingProfile
import com.ffaibooster.data.Store
import com.ffaibooster.device.DeviceScanner
import com.ffaibooster.device.LiveMonitor
import com.ffaibooster.device.LiveSample
import com.ffaibooster.engine.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class Screen {
    DASHBOARD, SCAN, RESULT, SENSITIVITY, CALIBRATION, HEADSHOT, DPI, HUD, JOYSTICK, FIRE,
    GRAPHICS, OPTIMIZER, GAMING_MODE, BATTERY, SETTINGS_MGR, LIVE, PROFILES, ASSISTANT, PRIVACY
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val store = Store(app)

    var bengali by mutableStateOf(store.bengali); private set
    var dark by mutableStateOf(store.darkTheme); private set
    val backStack = mutableStateListOf(Screen.DASHBOARD)
    val screen get() = backStack.last()

    var scan by mutableStateOf(store.loadScan()); private set
    var scanning by mutableStateOf(false); private set
    var scanProgress by mutableStateOf(0); private set
    var scanStep by mutableStateOf(""); private set
    var scanError by mutableStateOf<String?>(null); private set

    var layout by mutableStateOf(store.layout); private set
    var version by mutableStateOf(0); private set // bump to recompute derived values after edits

    var live by mutableStateOf<LiveSample?>(null); private set
    private var liveJob: Job? = null

    fun t(en: String, bn: String) = if (bengali) bn else en
    fun t(x: Txt) = x.get(bengali)

    fun setLang(bn: Boolean) { bengali = bn; store.bengali = bn }
    fun setTheme(d: Boolean) { dark = d; store.darkTheme = d }

    fun go(s: Screen) { if (backStack.last() != s) backStack.add(s) }
    fun back(): Boolean = if (backStack.size > 1) { backStack.removeAt(backStack.lastIndex); true } else false
    fun home() { backStack.clear(); backStack.add(Screen.DASHBOARD) }

    // ---------- derived ----------
    val perf: PerfAnalysis? get() = scan?.let { PerformanceAnalyzer.analyze(it) }
    val activeLayout: FingerLayout get() = layout ?: scan?.let { ProfileGenerator.recommendedLayout(it) } ?: FingerLayout.TWO

    fun offsets(l: FingerLayout = activeLayout) = store.offsets(l).also { version }

    fun baseSens(l: FingerLayout = activeLayout, style: SensitivityEngine.Style = SensitivityEngine.Style.BALANCED): SensitivityProfile? {
        val s = scan ?: return null
        return SensitivityEngine.generate(SensitivityEngine.Inputs(s, PerformanceAnalyzer.analyze(s), l, style))
    }
    fun sens(l: FingerLayout = activeLayout): SensitivityProfile? = baseSens(l)?.let { SensitivityEngine.applyOffsets(it, offsets(l)) }

    fun aiHud(l: FingerLayout = activeLayout): HudLayout? = scan?.let { HudEngine.generate(it, l) }
    fun hud(l: FingerLayout = activeLayout): HudLayout? { version; return store.hud(l) ?: aiHud(l) }

    fun selectLayout(l: FingerLayout) { layout = l; store.layout = l }

    // ---------- scan ----------
    fun runScan(then: Screen? = null) {
        if (scanning) return
        scanning = true; scanError = null; scanProgress = 0
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    DeviceScanner(getApplication()).scan { st, pct ->
                        viewModelScope.launch(Dispatchers.Main) { scanStep = if (bengali) st.bn else st.en; scanProgress = pct }
                    }
                }
                store.saveScan(result); scan = result; scanProgress = 100
                if (then != null) go(then)
            } catch (e: Exception) {
                scanError = e.message ?: e.javaClass.simpleName
            } finally { scanning = false }
        }
    }

    // ---------- calibration ----------
    var lastAdjustment by mutableStateOf<Adjustment?>(null); private set

    fun submitFeedback(fb: AimFeedback, ctx: AimContext) {
        val l = activeLayout
        val cur = store.offsets(l)
        val curHud = hud(l)
        store.addSnapshot(l, ConfigSnapshot(System.currentTimeMillis(), cur, curHud, fb.label.en))
        val adj = CalibrationEngine.adjust(fb, ctx, store.feedback(), cur, l)
        val newOff = cur.toMutableMap()
        adj.sensChanges.forEach { (k, d) -> newOff[k] = (newOff[k] ?: 0) + d }
        store.saveOffsets(l, newOff)
        if (adj.buttonChanges.isNotEmpty() && curHud != null) store.saveHud(HudEngine.apply(curHud, adj.buttonChanges))
        store.addFeedback(FeedbackEntry(System.currentTimeMillis(), fb, ctx, adj.sensChanges))
        lastAdjustment = adj; version++
    }

    fun restoreSnapshot(s: ConfigSnapshot) {
        val l = activeLayout
        store.addSnapshot(l, ConfigSnapshot(System.currentTimeMillis(), store.offsets(l), hud(l), "Before restore"))
        store.saveOffsets(l, s.offsets)
        s.hud?.let { store.saveHud(it) }
        lastAdjustment = null; version++
    }

    fun resetCalibration() {
        val l = activeLayout
        store.addSnapshot(l, ConfigSnapshot(System.currentTimeMillis(), store.offsets(l), hud(l), "Before reset"))
        store.saveOffsets(l, emptyMap()); lastAdjustment = null; version++
    }

    // ---------- HUD ----------
    fun saveHud(h: HudLayout) { store.saveHud(h); version++ }
    fun resetHud(l: FingerLayout) { store.clearHud(l); version++ }
    fun saveNamedHud(h: HudLayout, name: String) { store.addSavedHud(h.copy(name = name)); version++ }
    fun deleteNamedHud(name: String) { store.deleteSavedHud(name); version++ }

    // ---------- profiles ----------
    fun saveCurrentAsProfile(name: String, l: FingerLayout = activeLayout, sensOverride: SensitivityProfile? = null, hudOverride: HudLayout? = null, gfx: GraphicsRec? = null) {
        val s = scan ?: return
        val g = gfx ?: GraphicsEngine.recommend(GraphicsEngine.primaryProfile(PerformanceAnalyzer.analyze(s), s), s)
        store.saveProfile(GamingProfile(UUID.randomUUID().toString(), name, System.currentTimeMillis(), l,
            sensOverride ?: sens(l)!!, hudOverride ?: hud(l)!!, g.graphics, g.highFps, DpiEngine.recommend(s).recommendedDpi))
        version++
    }
    fun renameProfile(p: GamingProfile, name: String) { store.saveProfile(p.copy(name = name)); version++ }
    fun deleteProfile(p: GamingProfile) { store.deleteProfile(p.id); version++ }
    /** Restore = load profile as the current configuration for its layout. */
    fun loadProfile(p: GamingProfile) {
        val base = baseSens(p.layout) ?: return
        store.addSnapshot(p.layout, ConfigSnapshot(System.currentTimeMillis(), store.offsets(p.layout), hud(p.layout), "Before loading ${p.name}"))
        store.saveOffsets(p.layout, SensKey.values().associateWith { p.sens[it] - base[it] }.filterValues { it != 0 })
        store.saveHud(p.hud); selectLayout(p.layout); version++
    }
    fun profiles() = store.profiles().also { version }

    // ---------- training ----------
    fun addSession(s: PracticeSession) { store.addSession(s); version++ }
    fun sessions() = store.sessions().also { version }
    fun feedback() = store.feedback().also { version }

    // ---------- live ----------
    fun startLive() {
        if (liveJob?.isActive == true) return
        liveJob = viewModelScope.launch {
            while (isActive) {
                live = withContext(Dispatchers.IO) { runCatching { LiveMonitor.sample(getApplication()) }.getOrNull() }
                delay(1000)
            }
        }
    }
    fun stopLive() { liveJob?.cancel(); liveJob = null }

    fun deleteAllData() {
        store.deleteAll(); scan = null; layout = null; bengali = false; dark = true; version++; home()
    }

    fun bump() { version++ }
}
