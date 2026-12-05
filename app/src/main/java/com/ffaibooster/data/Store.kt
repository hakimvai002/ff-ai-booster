package com.ffaibooster.data

import android.content.Context
import com.ffaibooster.engine.*
import org.json.JSONArray
import org.json.JSONObject

/** Saved gaming profile bundle (section 20). */
data class GamingProfile(
    val id: String,
    val name: String,
    val created: Long,
    val layout: FingerLayout,
    val sens: SensitivityProfile,
    val hud: HudLayout,
    val graphics: String,
    val highFps: Boolean,
    val dpi: Int?,
    val note: String = "",
)

/** Snapshot taken before every calibration change so the user can compare/restore. */
data class ConfigSnapshot(val time: Long, val offsets: Map<SensKey, Int>, val hud: HudLayout?, val reason: String)

/**
 * Local-only storage (SharedPreferences + JSON). The app has NO internet permission,
 * so nothing ever leaves the phone. "Delete all data" wipes everything.
 */
class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("ffai", Context.MODE_PRIVATE)

    var bengali: Boolean
        get() = p.getBoolean("bn", false)
        set(v) = p.edit().putBoolean("bn", v).apply()
    var darkTheme: Boolean
        get() = p.getBoolean("dark", true)
        set(v) = p.edit().putBoolean("dark", v).apply()
    var layout: FingerLayout?
        get() = p.getString("layout", null)?.let { FingerLayout.valueOf(it) }
        set(v) = p.edit().putString("layout", v?.name).apply()
    var onboarded: Boolean
        get() = p.getBoolean("onboarded", false)
        set(v) = p.edit().putBoolean("onboarded", v).apply()

    // ---- scan ----
    fun saveScan(s: DeviceScan) = p.edit().putString("scan", scanToJson(s).toString()).apply()
    fun loadScan(): DeviceScan? = p.getString("scan", null)?.let { runCatching { scanFromJson(JSONObject(it)) }.getOrNull() }

    // ---- calibration offsets per layout ----
    fun offsets(l: FingerLayout): Map<SensKey, Int> = p.getString("off_${l.name}", null)?.let { s ->
        val o = JSONObject(s); SensKey.values().filter { o.has(it.name) }.associateWith { o.getInt(it.name) }
    } ?: emptyMap()
    fun saveOffsets(l: FingerLayout, m: Map<SensKey, Int>) = p.edit().putString("off_${l.name}", JSONObject().apply { m.forEach { (k, v) -> put(k.name, v) } }.toString()).apply()

    // ---- current HUD per layout (user-edited) ----
    fun hud(l: FingerLayout): HudLayout? = p.getString("hud_${l.name}", null)?.let { runCatching { hudFromJson(JSONObject(it)) }.getOrNull() }
    fun saveHud(h: HudLayout) = p.edit().putString("hud_${h.layout.name}", hudToJson(h).toString()).apply()
    fun clearHud(l: FingerLayout) = p.edit().remove("hud_${l.name}").apply()

    // ---- named HUD layouts (for compare) ----
    fun savedHuds(): List<HudLayout> = arr("huds").mapNotNull { runCatching { hudFromJson(it) }.getOrNull() }
    fun addSavedHud(h: HudLayout) = putArr("huds", savedHuds().filter { it.name != h.name } + h) { hudToJson(it) }
    fun deleteSavedHud(name: String) = putArr("huds", savedHuds().filter { it.name != name }) { hudToJson(it) }

    // ---- feedback history ----
    fun feedback(): List<FeedbackEntry> = arr("fb").mapNotNull { o -> runCatching {
        FeedbackEntry(o.getLong("t"), AimFeedback.valueOf(o.getString("f")), AimContext.valueOf(o.getString("c")),
            o.optJSONObject("d")?.let { d -> SensKey.values().filter { d.has(it.name) }.associateWith { d.getInt(it.name) } } ?: emptyMap())
    }.getOrNull() }
    fun addFeedback(e: FeedbackEntry) = putArr("fb", (feedback() + e).takeLast(200)) {
        JSONObject().put("t", it.time).put("f", it.feedback.name).put("c", it.context.name)
            .put("d", JSONObject().apply { it.appliedDeltas.forEach { (k, v) -> put(k.name, v) } })
    }

    // ---- snapshots (previous configs) ----
    fun snapshots(l: FingerLayout): List<ConfigSnapshot> = arr("snap_${l.name}").mapNotNull { o -> runCatching {
        val off = o.getJSONObject("o")
        ConfigSnapshot(o.getLong("t"), SensKey.values().filter { off.has(it.name) }.associateWith { off.getInt(it.name) },
            o.optJSONObject("h")?.let { hudFromJson(it) }, o.optString("r"))
    }.getOrNull() }
    fun addSnapshot(l: FingerLayout, s: ConfigSnapshot) = putArr("snap_${l.name}", (snapshots(l) + s).takeLast(20)) {
        JSONObject().put("t", it.time).put("r", it.reason).put("o", JSONObject().apply { it.offsets.forEach { (k, v) -> put(k.name, v) } })
            .apply { it.hud?.let { h -> put("h", hudToJson(h)) } }
    }

    // ---- practice sessions ----
    fun sessions(): List<PracticeSession> = arr("sess").mapNotNull { o -> runCatching {
        PracticeSession(o.getLong("t"), o.getString("m"), o.getInt("min"),
            if (o.has("s")) o.getInt("s") else null, if (o.has("h")) o.getInt("h") else null, if (o.has("c")) o.getInt("c") else null)
    }.getOrNull() }
    fun addSession(s: PracticeSession) = putArr("sess", (sessions() + s).takeLast(500)) {
        JSONObject().put("t", it.time).put("m", it.mode).put("min", it.minutes).apply {
            it.shots?.let { v -> put("s", v) }; it.headshots?.let { v -> put("h", v) }; it.consistency?.let { v -> put("c", v) }
        }
    }

    // ---- live-monitor baseline ----
    var baseline: String?
        get() = p.getString("baseline", null)
        set(v) = p.edit().putString("baseline", v).apply()

    // ---- gaming profiles ----
    fun profiles(): List<GamingProfile> = arr("profiles").mapNotNull { o -> runCatching {
        GamingProfile(o.getString("id"), o.getString("name"), o.getLong("c"), FingerLayout.valueOf(o.getString("l")),
            SensitivityProfile(o.getJSONObject("s").let { s -> SensKey.values().filter { s.has(it.name) }.associateWith { s.getInt(it.name) } }),
            hudFromJson(o.getJSONObject("h")), o.getString("g"), o.getBoolean("f"), if (o.has("d")) o.getInt("d") else null, o.optString("n"))
    }.getOrNull() }
    fun saveProfile(g: GamingProfile) = putArr("profiles", profiles().filter { it.id != g.id } + g) {
        JSONObject().put("id", it.id).put("name", it.name).put("c", it.created).put("l", it.layout.name)
            .put("s", JSONObject().apply { it.sens.values.forEach { (k, v) -> put(k.name, v) } })
            .put("h", hudToJson(it.hud)).put("g", it.graphics).put("f", it.highFps).put("n", it.note)
            .apply { it.dpi?.let { d -> put("d", d) } }
    }
    fun deleteProfile(id: String) {
        val keep = profiles().filter { it.id != id }
        p.edit().remove("profiles").apply()
        keep.forEach { saveProfile(it) }
    }

    fun deleteAll() = p.edit().clear().apply()

    // ---- helpers ----
    private fun arr(key: String): List<JSONObject> = p.getString(key, null)?.let { s ->
        runCatching { val a = JSONArray(s); (0 until a.length()).mapNotNull { a.optJSONObject(it) } }.getOrNull()
    } ?: emptyList()
    private fun <T> putArr(key: String, items: List<T>, f: (T) -> JSONObject) =
        p.edit().putString(key, JSONArray().apply { items.forEach { put(f(it)) } }.toString()).apply()

    companion object {
        fun txtJ(t: Txt) = JSONObject().put("en", t.en).put("bn", t.bn)
        fun jTxt(o: JSONObject) = Txt(o.getString("en"), o.getString("bn"))

        fun hudToJson(h: HudLayout) = JSONObject().put("name", h.name).put("layout", h.layout.name).put("b", JSONArray().apply {
            h.buttons.forEach { b ->
                put(JSONObject().put("id", b.id).put("x", b.x.toDouble()).put("y", b.y.toDouble()).put("s", b.sizeMm.toDouble())
                    .put("n", txtJ(b.name)).put("f", txtJ(b.finger)).put("r", txtJ(b.reason)).put("m", txtJ(b.supports)))
            }
        })
        fun hudFromJson(o: JSONObject): HudLayout {
            val a = o.getJSONArray("b")
            return HudLayout(o.getString("name"), FingerLayout.valueOf(o.getString("layout")), (0 until a.length()).map {
                val b = a.getJSONObject(it)
                HudButton(b.getString("id"), jTxt(b.getJSONObject("n")), b.getDouble("x").toFloat(), b.getDouble("y").toFloat(),
                    b.getDouble("s").toFloat(), jTxt(b.getJSONObject("f")), jTxt(b.getJSONObject("r")), jTxt(b.getJSONObject("m")))
            })
        }

        private fun <T> m(o: JSONObject, k: String, v: Measured<T>) {
            when (v) { is Measured.Value -> o.put(k, v.v); is Measured.NotAvailable -> o.put("${k}_na", v.reason) }
        }
        private inline fun <reified T> rm(o: JSONObject, k: String): Measured<T> = if (o.has(k)) Measured.Value(
            when (T::class) {
                Int::class -> o.getInt(k) as T
                Float::class -> o.getDouble(k).toFloat() as T
                else -> o.getString(k) as T
            }) else Measured.NotAvailable(o.optString("${k}_na", "Not available"))

        fun scanToJson(s: DeviceScan) = JSONObject().apply {
            put("ts", s.timestamp); put("brand", s.brand); put("man", s.manufacturer); put("model", s.model); put("dev", s.device)
            put("av", s.androidVersion); put("sdk", s.sdkInt); m(this, "patch", s.securityPatch)
            put("w", s.widthPx); put("h", s.heightPx); put("dpi", s.densityDpi); put("sdpi", s.stableDensityDpi)
            put("xdpi", s.xdpi.toDouble()); put("ydpi", s.ydpi.toDouble()); put("rr", s.refreshRateHz.toDouble())
            put("rrs", JSONArray().apply { s.supportedRefreshRates.forEach { put(it.toDouble()) } })
            m(this, "soc", s.socModel); m(this, "hw", s.cpuHardware); put("cores", s.cpuCores); put("abi", s.cpuAbi)
            m(this, "freq", s.cpuMaxFreqMHz); m(this, "gpu", s.gpuRenderer); m(this, "gpuv", s.gpuVendor)
            put("ram", s.totalRamMb); put("aram", s.availRamMb); put("lowram", s.lowRamDevice)
            put("st", s.totalStorageMb); put("ast", s.availStorageMb)
            m(this, "bp", s.batteryPct); m(this, "bt", s.batteryTempC); m(this, "bs", s.batteryStatus); m(this, "bh", s.batteryHealth)
            m(this, "th", s.thermalStatus); put("ff", s.freeFireInstalled); put("ffm", s.freeFireMaxInstalled); m(this, "ffv", s.freeFireVersion)
            put("ps", s.powerSaveMode); m(this, "bench", s.benchmarkScore)
        }

        fun scanFromJson(o: JSONObject) = DeviceScan(
            o.getLong("ts"), o.getString("brand"), o.getString("man"), o.getString("model"), o.getString("dev"),
            o.getString("av"), o.getInt("sdk"), rm(o, "patch"),
            o.getInt("w"), o.getInt("h"), o.getInt("dpi"), o.getInt("sdpi"), o.getDouble("xdpi").toFloat(), o.getDouble("ydpi").toFloat(),
            o.getDouble("rr").toFloat(), o.getJSONArray("rrs").let { a -> (0 until a.length()).map { a.getDouble(it).toFloat() } },
            rm(o, "soc"), rm(o, "hw"), o.getInt("cores"), o.getString("abi"), rm(o, "freq"), rm(o, "gpu"), rm(o, "gpuv"),
            o.getLong("ram"), o.getLong("aram"), o.getBoolean("lowram"), o.getLong("st"), o.getLong("ast"),
            rm(o, "bp"), rm(o, "bt"), rm(o, "bs"), rm(o, "bh"), rm(o, "th"),
            o.getBoolean("ff"), o.getBoolean("ffm"), rm(o, "ffv"), o.getBoolean("ps"), rm(o, "bench"),
        )
    }
}
