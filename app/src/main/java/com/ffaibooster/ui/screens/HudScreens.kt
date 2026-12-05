package com.ffaibooster.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ffaibooster.engine.*
import com.ffaibooster.ui.*

/** Shared editor: preview + selected-button controls. [focus] restricts which buttons are editable. */
@Composable
private fun HudEditor(vm: AppViewModel, l: FingerLayout, focus: Set<String>?, initialSel: String?) {
    val s = vm.scan!!
    val hud = vm.hud(l)!!
    var sel by remember(l) { mutableStateOf(initialSel ?: hud.buttons.first().id) }
    HudPreview(s, hud, vm.bengali, sel, { sel = it }, { id, x, y -> hud.button(id)?.let { vm.saveHud(hud.replace(it.copy(x = x, y = y))) } }, focus)
    FingerLegend(vm.bengali)
    hud.button(sel)?.let { b ->
        GCard(highlight = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(vm.t(b.name), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Tag(vm.t(b.finger), Cyan)
            }
            KV(vm.t("Position (from left, from top)", "পজিশন (বাম থেকে, উপর থেকে)"), HudEngine.posText(b))
            KV(vm.t("Size", "সাইজ"), "%.1f mm · ~%d%% in-game".format(b.sizeMm, HudEngine.approxGameSizePct(s, b)),
                vm.t("In-game % is approximate — match the circle size on your screen.", "গেমের % আনুমানিক — স্ক্রিনের বৃত্তের মাপ মিলিয়ে নিন।"))
            Slider(b.sizeMm, { vm.saveHud(hud.replace(b.copy(sizeMm = it))) }, valueRange = 8f..35f)
            KV(vm.t("Why here", "কেন এখানে"), "", vm.t(b.reason))
            KV(vm.t("Supports", "যা সহজ করে"), "", vm.t(b.supports))
        }
    }
}

// ============================ CUSTOM HUD ============================
@Composable
fun HudScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("AI Custom HUD", "AI কাস্টম HUD")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    val s = vm.scan!!
    val l = vm.activeLayout
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FingerLayout.values().forEach { fl -> FilterChip(selected = fl == l, onClick = { vm.selectLayout(fl) }, label = { Text(vm.t(fl.label)) }) }
    }
    Hint(vm.t("Preview uses your real screen: %.1f\" · %s · %d×%d. Tap a button to select it, drag to move.".format(s.diagonalIn, s.aspectLabel(), s.widthPx, s.heightPx),
        "আপনার আসল স্ক্রিন অনুযায়ী প্রিভিউ: %.1f\" · %s · %d×%d। বাটনে ট্যাপ করে সিলেক্ট, টেনে সরান।".format(s.diagonalIn, s.aspectLabel(), s.widthPx, s.heightPx)))
    HudEditor(vm, l, null, null)

    val hud = vm.hud(l)!!
    var name by remember { mutableStateOf("") }
    GCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.resetHud(l) }) { Text(vm.t("Reset to AI", "AI-তে রিসেট")) }
            OutlinedButton(onClick = { vm.saveCurrentAsProfile("${l.label.en} HUD") }) { Text(vm.t("Save as profile", "প্রোফাইলে সেভ")) }
        }
        OutlinedTextField(name, { name = it }, label = { Text(vm.t("Layout name", "লেআউটের নাম")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(enabled = name.isNotBlank(), onClick = { vm.saveNamedHud(hud, name.trim()); name = "" }) { Text(vm.t("Save layout", "লেআউট সেভ")) }
    }

    // ---- compare ----
    val saved = vm.store.savedHuds().also { vm.version }
    if (saved.isNotEmpty()) {
        SectionTitle(vm.t("Compare saved layouts", "সেভ করা লেআউট তুলনা"))
        var cmp by remember { mutableStateOf<String?>(null) }
        FlowRowCompat(saved, 2) { h -> FilterChip(selected = cmp == h.name, onClick = { cmp = h.name }, label = { Text(h.name) }) }
        saved.firstOrNull { it.name == cmp }?.let { other ->
            Hint(vm.t("Current", "বর্তমান"))
            HudPreview(s, hud, vm.bengali, null, {}, null)
            Hint(other.name + " (${vm.t(other.layout.label)})")
            HudPreview(s, other, vm.bengali, null, {}, null)
            GCard {
                other.buttons.forEach { b ->
                    val c = hud.button(b.id)
                    KV(vm.t(b.name), if (c == null) "—" else "Δ %+.0f%% → , %+.0f%% ↓ · %.1f→%.1f mm".format((b.x - c.x) * 100, (b.y - c.y) * 100, c.sizeMm, b.sizeMm))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.selectLayout(other.layout); vm.saveHud(other) }) { Text(vm.t("Use this", "এটি ব্যবহার")) }
                    OutlinedButton(onClick = { vm.deleteNamedHud(other.name); cmp = null }) { Text(vm.t("Delete", "মুছুন")) }
                }
            }
        }
    }

    SectionTitle(vm.t("All buttons", "সব বাটন"))
    GCard {
        hud.buttons.forEach { b ->
            Expandable("${vm.t(b.name)} — ${HudEngine.posText(b)} · %.0f mm".format(b.sizeMm)) {
                KV(vm.t("Finger", "আঙুল"), vm.t(b.finger))
                KV(vm.t("Why", "কেন"), "", vm.t(b.reason))
                KV(vm.t("Supports", "যা সহজ করে"), "", vm.t(b.supports))
            }
        }
    }
    GCard {
        SectionTitle(vm.t("Set it up in Free Fire (manual)", "Free Fire-এ সেটআপ (ম্যানুয়াল)"))
        HudEngine.manualSteps().forEachIndexed { i, t -> Body("${i + 1}. " + vm.t(t)) }
        Hint(vm.t("Free Fire has no official HUD import, so this app cannot change your in-game HUD automatically.",
            "Free Fire-এ অফিসিয়াল HUD ইমপোর্ট নেই, তাই এই অ্যাপ গেমের HUD নিজে বদলাতে পারে না।"))
    }
}

// ============================ JOYSTICK ============================
@Composable
fun JoystickScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Smart Joystick Customizer", "স্মার্ট জয়স্টিক কাস্টমাইজার")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    val s = vm.scan!!
    val l = vm.activeLayout
    val ai = vm.aiHud(l)!!.button("joystick")!!
    val cur = vm.hud(l)!!.button("joystick")!!
    GCard(highlight = true) {
        SectionTitle(vm.t("AI recommendation", "AI সুপারিশ"))
        KV(vm.t("Size", "সাইজ"), "%.0f mm (~%d%%)".format(ai.sizeMm, HudEngine.approxGameSizePct(s, ai)))
        KV(vm.t("Position", "পজিশন"), HudEngine.posText(ai))
        KV(vm.t("Distance from left edge", "বাম কিনারা থেকে দূরত্ব"), "%.0f mm".format(ai.x * s.widthMm - ai.sizeMm / 2))
        KV(vm.t("Distance from bottom edge", "নিচের কিনারা থেকে দূরত্ব"), "%.0f mm".format((1 - ai.y) * s.heightMm - ai.sizeMm / 2))
        KV(vm.t("Finger", "আঙুল"), vm.t(ai.finger), vm.t("Rest the thumb pad on the centre; don't lift it between moves.", "বুড়ো আঙুলের নরম অংশ মাঝখানে রাখুন; নড়াচড়ার মাঝে তুলবেন না।"))
        Body(vm.t(ai.reason))
    }
    HudEditor(vm, l, setOf("joystick"), "joystick")
    if (cur != ai) OutlinedButton(onClick = { vm.saveHud(vm.hud(l)!!.replace(ai)) }) { Text(vm.t("Reset joystick to AI", "জয়স্টিক AI-তে রিসেট")) }
    GCard {
        SectionTitle(vm.t("How position affects movement", "পজিশন কীভাবে নড়াচড়ায় প্রভাব ফেলে"))
        listOf(
            Txt("Forward: room above the stick lets you push to sprint without hitting the screen edge.", "সামনে: স্টিকের উপরে জায়গা থাকলে কিনারায় না লেগে স্প্রিন্ট করা যায়।"),
            Txt("Backward: keep ≥ 9 mm below the stick so backward pulls don't slip off the bottom edge.", "পেছনে: স্টিকের নিচে ≥ ৯ মিমি রাখুন যাতে নিচের কিনারা থেকে পিছলে না যায়।"),
            Txt("Left/right & strafing: a wider stick gives finer strafe control; too far left and right strafes feel cramped.", "ডান/বাম ও স্ট্রেফ: চওড়া স্টিকে সূক্ষ্ম স্ট্রেফ; বেশি বামে হলে ডানে স্ট্রেফ কষ্টকর।"),
            Txt("Jump + move: the joystick must stay under the left thumb while the right side handles jump.", "জাম্প + চলা: ডান দিকে জাম্পের সময় জয়স্টিক বাম আঙুলের নিচেই থাকতে হবে।"),
            Txt("Close range: fast left-right strafe matters most — avoid making the stick so big it slows direction changes.", "ক্লোজ রেঞ্জ: দ্রুত ডান-বাম স্ট্রেফ জরুরি — খুব বড় স্টিক দিক বদল ধীর করে।"),
        ).forEach { Body("• " + vm.t(it)) }
    }
    GCard {
        SectionTitle(vm.t("Manual setup", "ম্যানুয়াল সেটআপ"))
        Body(vm.t("Free Fire → Settings → Controls → Custom HUD → drag the joystick to the marked spot and set its size to match the preview. Save.",
            "Free Fire → সেটিংস → কন্ট্রোলস → কাস্টম HUD → জয়স্টিক চিহ্নিত জায়গায় টেনে আনুন, সাইজ প্রিভিউর মতো করুন। সেভ।"))
        OutlinedButton(onClick = { vm.saveCurrentAsProfile("Joystick – ${l.label.en}") }) { Text(vm.t("Save custom profile", "কাস্টম প্রোফাইল সেভ")) }
    }
}

// ============================ FIRE BUTTON ============================
@Composable
fun FireScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Fire Button AI Optimizer", "ফায়ার বাটন AI অপটিমাইজার")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    val s = vm.scan!!
    val l = vm.activeLayout
    val cur = vm.hud(l)!!.button("fire")!!
    val fbCount = vm.feedback().count { it.feedback == AimFeedback.FIRE_UNCOMFORTABLE || it.feedback == AimFeedback.DRAG_DIFFICULT }
    GCard(highlight = true) {
        SectionTitle(vm.t("Primary recommendation", "প্রধান সুপারিশ"))
        KV(vm.t("Size", "সাইজ"), "%.0f mm (~%d%%)".format(cur.sizeMm, HudEngine.approxGameSizePct(s, cur)))
        KV(vm.t("Position", "পজিশন"), HudEngine.posText(cur))
        KV(vm.t("Finger placement", "আঙুল রাখা"), vm.t(cur.finger), vm.t("Press with the soft pad of the thumb, not the tip.", "ডগা নয়, বুড়ো আঙুলের নরম অংশে চাপুন।"))
        KV(vm.t("Drag direction", "ড্র্যাগের দিক"), vm.t("Straight up (12 o'clock)", "সোজা উপরে (১২টার দিকে)"))
        KV(vm.t("Comfortable movement area", "আরামদায়ক নড়াচড়ার এলাকা"), "%.0f mm ↑".format(cur.y * s.heightMm - cur.sizeMm / 2),
            vm.t("Free space above the button for the upward drag.", "উপরে ড্র্যাগের জন্য বাটনের উপরের ফাঁকা জায়গা।"))
        Body(vm.t(cur.reason))
        if (fbCount > 0) Hint(vm.t("Includes $fbCount adjustment(s) from your feedback.", "আপনার ফিডব্যাক থেকে $fbCount টি সমন্বয় যুক্ত।"))
    }
    HudEditor(vm, l, setOf("fire", "fire_left"), "fire")
    OutlinedButton(onClick = { vm.aiHud(l)!!.button("fire")?.let { vm.saveHud(vm.hud(l)!!.replace(it)) } }) { Text(vm.t("Reset Fire Button to AI", "ফায়ার বাটন AI-তে রিসেট")) }
    GCard {
        SectionTitle(vm.t("Why this size and position", "কেন এই সাইজ ও পজিশন"))
        Body(vm.t("The size comes from your screen height (%.0f mm): about a quarter of it fits a thumb pad. It sits low so there is room to drag up to head level, and inside the thumb's natural arc so you don't stretch.".format(s.heightMm),
            "সাইজ আপনার স্ক্রিনের উচ্চতা (%.0f মিমি) থেকে: এর প্রায় এক-চতুর্থাংশ বুড়ো আঙুলে মানায়। নিচে রাখা হয়েছে যাতে মাথা পর্যন্ত ড্র্যাগের জায়গা থাকে।".format(s.heightMm)))
        Body(vm.t("If it feels wrong after testing, report it in Calibration — it moves/resizes the button by a small step and explains why.",
            "টেস্টের পর ঠিক না লাগলে ক্যালিব্রেশনে জানান — বাটন অল্প সরানো/বড় করে কারণ জানাবে।"))
        TextButton(onClick = { vm.go(Screen.CALIBRATION) }) { Text(vm.t("Open Calibration →", "ক্যালিব্রেশন →")) }
    }
}
