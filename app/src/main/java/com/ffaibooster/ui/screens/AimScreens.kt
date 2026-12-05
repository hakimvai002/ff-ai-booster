package com.ffaibooster.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ffaibooster.engine.*
import com.ffaibooster.ui.*
import java.text.DateFormat
import java.util.Date

// ============================ SENSITIVITY ============================
@Composable
fun SensitivityScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Best Sensitivity", "সেরা সেনসিটিভিটি")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    val s = vm.scan!!
    val l = vm.activeLayout
    val sens = vm.sens(l)!!
    val offsets = vm.offsets(l)
    val ex = SensitivityEngine.explain(SensitivityEngine.Inputs(s, vm.perf!!, l), sens, offsets)

    Text(vm.t("MY PHONE'S BEST SENSITIVITY", "আমার ফোনের সেরা সেনসিটিভিটি"), fontWeight = FontWeight.Black, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FingerLayout.values().forEach { fl -> FilterChip(selected = fl == l, onClick = { vm.selectLayout(fl) }, label = { Text(vm.t(fl.label)) }) }
    }
    GCard(highlight = true) {
        ex.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                row.forEach { BigValue("${it.value}", vm.t(it.key.label)) }
            }
        }
        if (offsets.isNotEmpty()) Hint(vm.t("Includes your calibration changes: ", "আপনার ক্যালিব্রেশন পরিবর্তন যুক্ত: ") + offsets.entries.joinToString { "${vm.t(it.key.label)} ${if (it.value > 0) "+" else ""}${it.value}" })
        Hint(vm.t("Free Fire scale 0–200. If your game shows 0–100, divide each value by 2.", "Free Fire স্কেল ০–২০০। আপনার গেমে ০–১০০ হলে প্রতিটি মান ২ দিয়ে ভাগ করুন।"))
    }
    ex.forEach { v ->
        GCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(vm.t(v.key.label), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${v.value}", fontWeight = FontWeight.Black, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
            }
            KV(vm.t("Why this value", "কেন এই মান"), "", vm.t(v.why))
            KV(vm.t("What it helps control", "কী নিয়ন্ত্রণে সাহায্য করে"), "", vm.t(v.helps))
            KV(vm.t("How to test it", "কীভাবে টেস্ট করবেন"), "", vm.t(v.howToTest))
            KV(vm.t("Needs adjustment?", "সমন্বয় লাগবে?"), "", vm.t(v.needsAdjust))
        }
    }
    GCard {
        SectionTitle(vm.t("How to apply in Free Fire", "Free Fire-এ কীভাবে প্রয়োগ করবেন"))
        Body(vm.t("Free Fire → Settings → Sensitivity → set each slider to the number above → close settings (it saves automatically).",
            "Free Fire → সেটিংস → সেনসিটিভিটি → প্রতিটি স্লাইডার উপরের সংখ্যায় দিন → সেটিংস বন্ধ করুন (নিজে সেভ হয়)।"))
        Hint(vm.t("This app cannot change game settings for you — that would require modifying the game.", "এই অ্যাপ গেমের সেটিং নিজে বদলাতে পারে না — তার জন্য গেম পরিবর্তন করতে হতো।"))
        val ctx = LocalContext.current
        OutlinedButton(onClick = {
            val text = "FF AI BOOSTER – ${s.model} (${l.label.en})\n" + ex.joinToString("\n") { "${it.key.label.en}: ${it.value}" }
            (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("sensitivity", text))
            Toast.makeText(ctx, vm.t("Copied", "কপি হয়েছে"), Toast.LENGTH_SHORT).show()
        }) { Text(vm.t("Copy values", "মান কপি করুন")) }
        PrimaryButton(vm.t("TEST & CALIBRATE", "টেস্ট ও ক্যালিব্রেট")) { vm.go(Screen.CALIBRATION) }
    }
    Hint(vm.t("No sensitivity value guarantees headshots or suits every player. Your feedback in Calibration is what personalises it.",
        "কোনো সেনসিটিভিটি হেডশট নিশ্চিত করে না বা সবার জন্য উপযুক্ত নয়। ক্যালিব্রেশনে আপনার ফিডব্যাকই এটিকে ব্যক্তিগত করে।"))
}

// ============================ CALIBRATION (sections 7 + 29D) ============================
@Composable
fun CalibrationScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Headshot Calibration", "হেডশট ক্যালিব্রেশন")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    val l = vm.activeLayout
    var ctxSel by remember { mutableStateOf(AimContext.NO_SCOPE) }
    var fbSel by remember { mutableStateOf<AimFeedback?>(null) }

    GCard {
        SectionTitle(vm.t("Step 1 — Test", "ধাপ ১ — টেস্ট"))
        Body(vm.t("Set your current ${l.label.en} sensitivity and HUD in Free Fire, go to Training Ground and do 20 drag shots at a dummy 5–10 m away.",
            "Free Fire-এ বর্তমান ${l.label.bn} সেনসিটিভিটি ও HUD সেট করে ট্রেনিং গ্রাউন্ডে ৫–১০ মিটার দূরের ডামিতে ২০টি ড্র্যাগ শট দিন।"))
        vm.sens(l)?.let { s -> Hint(SensKey.values().joinToString(" · ") { "${vm.t(it.label)} ${s[it]}" }) }
    }
    GCard {
        SectionTitle(vm.t("Step 2 — Which sight were you using?", "ধাপ ২ — কোন সাইট ব্যবহার করছিলেন?"))
        FlowRowCompat(AimContext.values().toList()) { c -> FilterChip(selected = c == ctxSel, onClick = { ctxSel = c }, label = { Text(vm.t(c.label)) }) }
        SectionTitle(vm.t("Step 3 — What happened most often?", "ধাপ ৩ — বেশিরভাগ সময় কী হয়েছে?"))
        AimFeedback.values().forEach { f ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                RadioButton(selected = fbSel == f, onClick = { fbSel = f })
                Text(vm.t(f.label))
            }
        }
        PrimaryButton(vm.t("ADJUST MY SETTINGS", "আমার সেটিংস সমন্বয় করুন"), enabled = fbSel != null) { vm.submitFeedback(fbSel!!, ctxSel); fbSel = null }
        Hint(vm.t("Only the relevant setting changes, by a small step. Your previous configuration is saved automatically.",
            "শুধু সংশ্লিষ্ট সেটিং অল্প বদলায়। আগের কনফিগারেশন স্বয়ংক্রিয়ভাবে সেভ হয়।"))
    }
    vm.lastAdjustment?.let { a ->
        GCard(highlight = true) {
            SectionTitle(vm.t("What changed and why", "কী বদলেছে ও কেন"))
            Body(vm.t(a.explanation))
            a.sensChanges.filterValues { it != 0 }.forEach { (k, d) -> KV(vm.t(k.label), (if (d > 0) "+" else "") + d + " → ${vm.sens(l)!![k]}") }
            a.buttonChanges.forEach { KV(vm.t("Fire Button", "ফায়ার বাটন"), vm.t("moved/resized — see HUD", "সরানো/বড় — HUD দেখুন")) }
            Hint(vm.t("Update Free Fire with the new value, then test again.", "Free Fire-এ নতুন মান দিয়ে আবার টেস্ট করুন।"))
        }
    }
    GCard {
        SectionTitle(vm.t("Aim diagnosis", "এইম ডায়াগনসিস"))
        CalibrationEngine.diagnose(vm.feedback()).forEach { Body("• " + vm.t(it)) }
    }
    val snaps = vm.store.snapshots(l).also { vm.version }.reversed()
    GCard {
        SectionTitle(vm.t("Previous configurations", "আগের কনফিগারেশন"))
        if (snaps.isEmpty()) Hint(vm.t("None yet.", "এখনও নেই।"))
        val base = vm.baseSens(l)!!
        snaps.take(6).forEach { sn ->
            val prev = SensitivityEngine.applyOffsets(base, sn.offsets)
            val cur = vm.sens(l)!!
            Column {
                Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(sn.time)) + " — " + sn.reason, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Hint(SensKey.values().filter { prev[it] != cur[it] }.joinToString { "${vm.t(it.label)}: ${prev[it]} (now ${cur[it]})" }.ifBlank { vm.t("Same sensitivity as now", "এখনকার মতোই") })
                TextButton(onClick = { vm.restoreSnapshot(sn) }) { Text(vm.t("Restore this", "এটি রিস্টোর করুন")) }
            }
        }
        OutlinedButton(onClick = { vm.resetCalibration() }) { Text(vm.t("Reset to AI recommendation", "AI সুপারিশে রিসেট")) }
    }
}

/** Simple wrapping row (avoids experimental FlowRow API). */
@Composable
fun <T> FlowRowCompat(items: List<T>, perRow: Int = 3, item: @Composable (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.chunked(perRow).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { r.forEach { item(it) } } }
    }
}

// ============================ HEADSHOT ASSISTANT (sections 6 + 29) ============================
@Composable
fun HeadshotScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("AI Headshot Assistant", "AI হেডশট অ্যাসিস্ট্যান্ট")) {
    val fb = vm.feedback()
    val sessions = vm.sessions()
    val plan = TrainingContent.dailyPlan(
        fb.any { it.feedback == AimFeedback.CLOSE_RANGE_HARD },
        fb.any { it.feedback == AimFeedback.LONG_RANGE_HARD },
        fb.any { it.feedback == AimFeedback.DRAG_DIFFICULT || it.feedback == AimFeedback.ABOVE_HEAD || it.feedback == AimFeedback.BELOW_HEAD },
    )
    val todayStart = run { val c = java.util.Calendar.getInstance(); c.set(java.util.Calendar.HOUR_OF_DAY, 0); c.set(java.util.Calendar.MINUTE, 0); c.timeInMillis }
    val doneToday = sessions.filter { it.time >= todayStart }.map { it.mode }.toSet()

    GCard(highlight = true) {
        SectionTitle(vm.t("Today's practice plan", "আজকের অনুশীলন পরিকল্পনা"))
        plan.forEach { m -> KV((if (m.id in doneToday) "✅ " else "⬜ ") + vm.t(m.title), vm.t(m.duration)) }
        Hint(vm.t("The plan adds drills for weak points found in your Calibration feedback.", "ক্যালিব্রেশন ফিডব্যাকে পাওয়া দুর্বলতার ড্রিল প্ল্যানে যোগ হয়।"))
        vm.hud()?.button("fire")?.let { f ->
            Hint(vm.t("Recommended Fire Button: %.0f mm. Recommended General: ".format(f.sizeMm), "সুপারিশকৃত ফায়ার বাটন: %.0f মিমি। জেনারেল: ".format(f.sizeMm)) + (vm.sens()?.get(SensKey.GENERAL) ?: "-"))
        }
    }

    SectionTitle(vm.t("Practice modes", "অনুশীলন মোড"))
    var logFor by remember { mutableStateOf<PracticeMode?>(null) }
    TrainingContent.modes.forEach { m ->
        GCard {
            Text(vm.t(m.title), fontWeight = FontWeight.Bold)
            Expandable(vm.t("How to practise", "কীভাবে অনুশীলন করবেন")) {
                KV("1. " + vm.t("What to do", "কী করবেন"), "", vm.t(m.whatToDo))
                KV("2. " + vm.t("Button", "বাটন"), "", vm.t(m.button))
                KV("3. " + vm.t("Finger movement", "আঙুলের নড়াচড়া"), "", vm.t(m.fingerMove))
                KV("4. " + vm.t("How long", "কতক্ষণ"), "", vm.t(m.duration))
                KV("5. " + vm.t("Mistakes to avoid", "এড়াতে হবে"), "", vm.t(m.mistakes))
                KV("6. " + vm.t("Measure improvement", "উন্নতি মাপা"), "", vm.t(m.measure))
            }
            OutlinedButton(onClick = { logFor = m }) { Text(vm.t("Log a session", "সেশন লিখুন")) }
        }
    }

    SectionTitle(vm.t("Aim control lessons", "এইম কন্ট্রোল পাঠ"))
    GCard { TrainingContent.aimLessons.forEach { a -> Expandable(vm.t(a.title)) { Body(vm.t(a.body)) } } }

    // ---- Progress (only user-reported data) ----
    SectionTitle(vm.t("Progress", "অগ্রগতি"))
    GCard {
        if (sessions.isEmpty()) Hint(vm.t("No sessions logged yet. Stats appear only from numbers you enter — nothing is estimated.", "এখনও সেশন নেই। শুধু আপনার দেওয়া সংখ্যা থেকেই পরিসংখ্যান দেখানো হয় — কিছু অনুমান করা হয় না।"))
        else {
            val withAcc = sessions.filter { it.accuracyPct != null }
            KV(vm.t("Sessions / minutes", "সেশন / মিনিট"), "${sessions.size} / ${sessions.sumOf { it.minutes }}")
            KV(vm.t("Training completion today", "আজ সম্পন্ন"), "${plan.count { it.id in doneToday }}/${plan.size}")
            if (withAcc.size >= 2) {
                val half = withAcc.size / 2
                val early = withAcc.take(half).mapNotNull { it.accuracyPct }.average()
                val late = withAcc.drop(half).mapNotNull { it.accuracyPct }.average()
                KV(vm.t("Headshot % (earlier → recent, your reports)", "হেডশট % (আগে → সম্প্রতি, আপনার রিপোর্ট)"), "%.0f%% → %.0f%%".format(early, late),
                    valueColor = if (late >= early) Ok else Warn)
                AccuracyChart(withAcc.mapNotNull { it.accuracyPct?.toFloat() })
            } else if (withAcc.size == 1) KV(vm.t("Headshot % (reported)", "হেডশট % (রিপোর্ট)"), "%.0f%%".format(withAcc[0].accuracyPct))
            val cons = sessions.mapNotNull { it.consistency }
            if (cons.isNotEmpty()) KV(vm.t("Avg. consistency (self-rated)", "গড় ধারাবাহিকতা (নিজের রেটিং)"), "%.1f / 5".format(cons.average()))
            sessions.takeLast(5).reversed().forEach { se ->
                Hint("${DateFormat.getDateInstance(DateFormat.SHORT).format(Date(se.time))} · ${TrainingContent.modes.firstOrNull { it.id == se.mode }?.let { vm.t(it.title) } ?: se.mode} · ${se.minutes} min" +
                    (se.accuracyPct?.let { " · %d/%d (%.0f%%)".format(se.headshots, se.shots, it) } ?: ""))
            }
        }
    }

    logFor?.let { m -> LogSessionDialog(vm, m) { logFor = null } }
}

@Composable
private fun AccuracyChart(values: List<Float>) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
        listOf(0f, 0.5f, 1f).forEach { f -> drawLine(grid, Offset(0f, size.height * f), Offset(size.width, size.height * f), 1f) }
        if (values.size < 2) return@Canvas
        val step = size.width / (values.size - 1)
        val pts = values.mapIndexed { i, v -> Offset(i * step, size.height * (1 - v.coerceIn(0f, 100f) / 100f)) }
        pts.zipWithNext().forEach { (a, b) -> drawLine(line, a, b, 5f) }
        pts.forEach { drawCircle(line, 6f, it) }
    }
}

@Composable
private fun LogSessionDialog(vm: AppViewModel, m: PracticeMode, onDone: () -> Unit) {
    var minutes by remember { mutableStateOf(m.minutes.toString()) }
    var shots by remember { mutableStateOf("") }
    var heads by remember { mutableStateOf("") }
    var cons by remember { mutableStateOf(3f) }
    val num = KeyboardOptions(keyboardType = KeyboardType.Number)
    val sh = shots.toIntOrNull(); val hd = heads.toIntOrNull()
    val valid = (minutes.toIntOrNull() ?: 0) > 0 && (sh == null || hd == null || hd <= sh)
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(vm.t(m.title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit) }, label = { Text(vm.t("Minutes", "মিনিট")) }, keyboardOptions = num)
                OutlinedTextField(shots, { shots = it.filter(Char::isDigit) }, label = { Text(vm.t("Shots fired (optional)", "মোট শট (ঐচ্ছিক)")) }, keyboardOptions = num)
                OutlinedTextField(heads, { heads = it.filter(Char::isDigit) }, label = { Text(vm.t("Headshots (optional)", "হেডশট (ঐচ্ছিক)")) }, keyboardOptions = num)
                Text(vm.t("How consistent did it feel? ", "কতটা ধারাবাহিক লেগেছে? ") + cons.toInt())
                Slider(cons, { cons = it }, valueRange = 1f..5f, steps = 3)
                if (sh != null && hd != null && hd > sh) Text(vm.t("Headshots can't exceed shots.", "হেডশট মোট শটের বেশি হতে পারে না।"), color = Bad)
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = {
            vm.addSession(PracticeSession(System.currentTimeMillis(), m.id, minutes.toInt(), sh, hd, cons.toInt())); onDone()
        }) { Text(vm.t("Save", "সেভ")) } },
        dismissButton = { TextButton(onClick = onDone) { Text(vm.t("Cancel", "বাতিল")) } },
    )
}

// ============================ SMART DPI ============================
@Composable
fun DpiScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Smart DPI", "স্মার্ট DPI")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    // Re-read live density so a change made via ADB is detected without re-scanning.
    val ctx = LocalContext.current
    val live = remember { com.ffaibooster.device.DisplayInfo.read(ctx) }
    val s = vm.scan!!.copy(densityDpi = live.densityDpi, stableDensityDpi = live.stableDensityDpi)
    val d = DpiEngine.recommend(s)

    Text(vm.t("MY PHONE'S BEST DPI", "আমার ফোনের সেরা DPI"), fontWeight = FontWeight.Black, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
    GCard(highlight = true) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            BigValue("${d.currentDpi}", vm.t("Current", "বর্তমান"))
            BigValue("${d.recommendedDpi}", vm.t("Recommended", "সুপারিশ"))
        }
        KV(vm.t("Stock (factory) DPI", "স্টক DPI"), "${d.stockDpi}")
        KV(vm.t("Physical pixel density", "ফিজিক্যাল পিক্সেল ঘনত্ব"), "${d.physicalDpi} ppi")
        KV(vm.t("Layout width", "লেআউট প্রস্থ"), "${d.currentSmallestWidthDp} dp → ${d.recommendedSmallestWidthDp} dp")
        KV(vm.t("Status", "অবস্থা"),
            when {
                d.changedFromStock && d.currentDpi == d.recommendedDpi -> vm.t("Changed — confirmed by Android ✓", "পরিবর্তিত — Android নিশ্চিত করেছে ✓")
                d.changedFromStock -> vm.t("Changed from stock (confirmed by Android)", "স্টক থেকে পরিবর্তিত (Android নিশ্চিত)")
                else -> vm.t("Stock (not changed)", "স্টক (বদলানো হয়নি)")
            })
        Body(vm.t(d.why))
    }
    GCard {
        SectionTitle(vm.t("Advantages", "সুবিধা")); d.advantages.forEach { Body("✓ " + vm.t(it)) }
        SectionTitle(vm.t("Disadvantages", "অসুবিধা")); d.disadvantages.forEach { Body("✗ " + vm.t(it)) }
        KV(vm.t("Compatibility", "সামঞ্জস্য"), "", vm.t(d.compatibility))
    }
    GCard {
        Text("⚠ " + vm.t("Changing display density affects the ENTIRE Android interface. A higher number does not improve headshots.",
            "ডিসপ্লে ডেনসিটি বদলালে পুরো Android ইন্টারফেস বদলায়। বড় সংখ্যা হেডশট বাড়ায় না।"), color = Warn, fontWeight = FontWeight.SemiBold)
        if (d.keepStock && !d.changedFromStock) Body(vm.t("Recommendation: no change needed on this phone.", "সুপারিশ: এই ফোনে বদলানোর দরকার নেই।"))
        else {
            SectionTitle(vm.t("How to apply (ADB, no root)", "কীভাবে প্রয়োগ (ADB, রুট ছাড়া)"))
            d.applySteps.forEachIndexed { i, st -> Text("${i + 1}. $st", fontFamily = if (st.startsWith("adb")) FontFamily.Monospace else null, fontSize = 13.sp) }
        }
        SectionTitle(vm.t("How to restore", "কীভাবে রিস্টোর"))
        d.restoreSteps.forEach { Text("• $it", fontFamily = if (it.startsWith("adb")) FontFamily.Monospace else null, fontSize = 13.sp) }
        Hint(vm.t("Apps cannot change DPI without root, so FF AI BOOSTER only reads it and confirms changes made by you.",
            "রুট ছাড়া অ্যাপ DPI বদলাতে পারে না, তাই FF AI BOOSTER শুধু পড়ে ও আপনার করা পরিবর্তন নিশ্চিত করে।"))
    }
}
