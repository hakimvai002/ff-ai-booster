package com.ffaibooster.engine

/**
 * Turns one piece of player feedback into ONE small, targeted change.
 * - Only the sensitivity used in the reported context is changed (plus at most one related value).
 * - Step size halves if the player is oscillating (above → below → above).
 * - Steps are capped so total drift from the AI baseline stays within ±40.
 */
object CalibrationEngine {

    const val BASE_STEP = 6
    const val MAX_TOTAL_OFFSET = 40

    fun adjust(
        fb: AimFeedback,
        ctx: AimContext,
        history: List<FeedbackEntry>,
        currentOffsets: Map<SensKey, Int>,
        layout: FingerLayout,
    ): Adjustment {
        val key = ctx.key
        val step = stepFor(fb, ctx, history)
        val ctxName = ctx.label

        fun clampDelta(k: SensKey, d: Int): Int {
            val cur = currentOffsets[k] ?: 0
            val next = (cur + d).coerceIn(-MAX_TOTAL_OFFSET, MAX_TOTAL_OFFSET)
            return next - cur
        }

        return when (fb) {
            AimFeedback.ABOVE_HEAD -> {
                val d = clampDelta(key, -step)
                Adjustment(mapOf(key to d), emptyList(), Txt(
                    "Your ${ctxName.en} aim overshoots the head, so ${key.label.en} was lowered by ${-d}. Also try a shorter, slower upward drag — stop the moment the crosshair reaches the head.",
                    "${ctxName.bn}-এ এইম মাথার উপরে যাচ্ছে, তাই ${key.label.bn} ${-d} কমানো হলো। উপরের ড্র্যাগ একটু ছোট ও ধীর করুন — মাথায় পৌঁছালেই থামুন।"))
            }
            AimFeedback.BELOW_HEAD -> {
                val d = clampDelta(key, step)
                Adjustment(mapOf(key to d), emptyList(), Txt(
                    "Your ${ctxName.en} aim stops below the head, so ${key.label.en} was raised by $d. Start the drag from chest height, not the stomach.",
                    "${ctxName.bn}-এ এইম মাথার নিচে থামছে, তাই ${key.label.bn} $d বাড়ানো হলো। পেট নয়, বুক থেকে ড্র্যাগ শুরু করুন।"))
            }
            AimFeedback.TOO_FAST -> {
                val d = clampDelta(key, -step)
                Adjustment(mapOf(key to d), emptyList(), Txt(
                    "${key.label.en} lowered by ${-d} because the camera feels too fast with ${ctxName.en}.",
                    "${ctxName.bn}-এ ক্যামেরা খুব দ্রুত লাগছে, তাই ${key.label.bn} ${-d} কমানো হলো।"))
            }
            AimFeedback.TOO_SLOW -> {
                val d = clampDelta(key, step)
                Adjustment(mapOf(key to d), emptyList(), Txt(
                    "${key.label.en} raised by $d because the camera feels too slow with ${ctxName.en}.",
                    "${ctxName.bn}-এ ক্যামেরা ধীর লাগছে, তাই ${key.label.bn} $d বাড়ানো হলো।"))
            }
            AimFeedback.UNSTABLE -> {
                val d = clampDelta(key, -(step / 2).coerceAtLeast(3))
                Adjustment(mapOf(key to d), emptyList(), Txt(
                    "Shaky aim usually means the value is slightly high for your thumb. ${key.label.en} lowered by ${-d}. Also rest your thumb flat on the screen rather than using the fingertip.",
                    "কাঁপা এইম মানে মান একটু বেশি। ${key.label.bn} ${-d} কমানো হলো। আঙুলের ডগা নয়, চ্যাপ্টা করে স্ক্রিনে রাখুন।"))
            }
            AimFeedback.CLOSE_RANGE_HARD -> {
                val d = clampDelta(SensKey.GENERAL, step)
                Adjustment(mapOf(SensKey.GENERAL to d), emptyList(), Txt(
                    "Close range needs fast turning, so General was raised by $d. Scopes were not changed.",
                    "ক্লোজ রেঞ্জে দ্রুত ঘুরতে হয়, তাই জেনারেল $d বাড়ানো হলো। স্কোপ বদলানো হয়নি।"))
            }
            AimFeedback.LONG_RANGE_HARD -> {
                val k = if (ctx == AimContext.SNIPER) SensKey.SNIPER else SensKey.SCOPE_4X
                val d = clampDelta(k, -step)
                Adjustment(mapOf(k to d), emptyList(), Txt(
                    "Long range needs fine control, so ${k.label.en} was lowered by ${-d}. Close-range values were not changed.",
                    "লং রেঞ্জে সূক্ষ্ম নিয়ন্ত্রণ দরকার, তাই ${k.label.bn} ${-d} কমানো হলো। ক্লোজ-রেঞ্জ মান বদলানো হয়নি।"))
            }
            AimFeedback.FIRE_UNCOMFORTABLE -> Adjustment(emptyMap(),
                listOf(ButtonChange("fire", dx = -0.02f, dy = 0.02f, dSizeMm = 1.0f)), Txt(
                    "Fire Button moved slightly toward the centre and down, and made 1 mm larger, so your thumb reaches it without stretching. Sensitivity was not changed.",
                    "ফায়ার বাটন একটু ভিতরে ও নিচে সরানো হয়েছে এবং ১ মিমি বড় করা হয়েছে, যাতে আঙুল টান না দিয়ে পৌঁছায়। সেনসিটিভিটি বদলানো হয়নি।"))
            AimFeedback.DRAG_DIFFICULT -> {
                // Two parts: give the drag more room (fire button lower) and a small General bump.
                val d = clampDelta(SensKey.GENERAL, (step / 2).coerceAtLeast(3))
                Adjustment(mapOf(SensKey.GENERAL to d),
                    listOf(ButtonChange("fire", dy = 0.03f)), Txt(
                        "Fire Button moved lower to leave more room for the upward drag, and General raised by $d so a shorter drag reaches the head.",
                        "উপরে ড্র্যাগের জায়গা বাড়াতে ফায়ার বাটন নিচে সরানো হলো, আর জেনারেল $d বাড়ানো হলো যাতে ছোট ড্র্যাগেই মাথায় পৌঁছায়।"))
            }
        }.let { adj ->
            if (adj.sensChanges.values.all { it == 0 } && adj.buttonChanges.isEmpty()) adj.copy(explanation = Txt(
                "No change: this setting has already moved ${MAX_TOTAL_OFFSET} points from the AI baseline. Focus on drag technique practice before changing it further.",
                "পরিবর্তন নেই: এই সেটিং ইতিমধ্যে বেসলাইন থেকে $MAX_TOTAL_OFFSET পয়েন্ট সরেছে। আরও বদলানোর আগে ড্র্যাগ টেকনিক প্র্যাকটিস করুন।"))
            else adj
        }
    }

    /** Halve the step when the player flips direction on the same key (oscillation). */
    internal fun stepFor(fb: AimFeedback, ctx: AimContext, history: List<FeedbackEntry>): Int {
        val opposite = when (fb) {
            AimFeedback.ABOVE_HEAD -> AimFeedback.BELOW_HEAD
            AimFeedback.BELOW_HEAD -> AimFeedback.ABOVE_HEAD
            AimFeedback.TOO_FAST -> AimFeedback.TOO_SLOW
            AimFeedback.TOO_SLOW -> AimFeedback.TOO_FAST
            else -> null
        }
        val recent = history.filter { it.context == ctx }.takeLast(4)
        val flips = recent.count { it.feedback == opposite }
        return when {
            flips >= 2 -> 2
            flips == 1 -> BASE_STEP / 2
            else -> BASE_STEP
        }
    }

    /** Aim diagnosis from feedback history (section 29A). */
    fun diagnose(history: List<FeedbackEntry>): List<Txt> {
        if (history.isEmpty()) return listOf(Txt("No feedback yet. Test in Training Ground and report what happens.", "এখনও কোনো ফিডব্যাক নেই। ট্রেনিং গ্রাউন্ডে টেস্ট করে জানান।"))
        val out = mutableListOf<Txt>()
        val counts = history.groupingBy { it.feedback }.eachCount()
        val above = counts[AimFeedback.ABOVE_HEAD] ?: 0
        val below = counts[AimFeedback.BELOW_HEAD] ?: 0
        if (above >= 2 && above > below) out += Txt("Pattern: overshooting ($above reports). Work on stopping the drag at the head.", "প্যাটার্ন: ওভারশুট ($above বার)। মাথায় পৌঁছে ড্র্যাগ থামানো অনুশীলন করুন।")
        if (below >= 2 && below > above) out += Txt("Pattern: undershooting ($below reports). Start drags higher (chest) and commit to the full motion.", "প্যাটার্ন: আন্ডারশুট ($below বার)। বুক থেকে ড্র্যাগ শুরু করে পুরো টান দিন।")
        if (above >= 2 && below >= 2) out += Txt("You are alternating above/below — the setting is close to right. Practise consistency rather than changing values.", "আপনি উপরে/নিচে দুটোই পাচ্ছেন — সেটিং প্রায় ঠিক। মান না বদলে ধারাবাহিকতা অনুশীলন করুন।")
        if ((counts[AimFeedback.FIRE_UNCOMFORTABLE] ?: 0) + (counts[AimFeedback.DRAG_DIFFICULT] ?: 0) >= 2)
            out += Txt("Button placement is a repeated issue — review the Fire Button screen and try the 3-finger layout.", "বাটনের জায়গা বারবার সমস্যা — ফায়ার বাটন স্ক্রিন দেখুন ও ৩-আঙুল লেআউট চেষ্টা করুন।")
        if ((counts[AimFeedback.UNSTABLE] ?: 0) >= 2) out += Txt("Repeated shaky aim — check that the phone is not throttling (Live Monitor) and that your thumb is not too dry/sweaty.", "বারবার কাঁপা এইম — ফোন থ্রটল করছে কিনা (লাইভ মনিটর) দেখুন।")
        if ((counts[AimFeedback.CLOSE_RANGE_HARD] ?: 0) >= 2) out += Txt("Close range is your weak point — prioritise the Close-Range Combat drill.", "ক্লোজ রেঞ্জ আপনার দুর্বলতা — ক্লোজ-রেঞ্জ কমব্যাট ড্রিল আগে করুন।")
        if ((counts[AimFeedback.LONG_RANGE_HARD] ?: 0) >= 2) out += Txt("Long range is your weak point — prioritise the Long-Range Aim drill.", "লং রেঞ্জ আপনার দুর্বলতা — লং-রেঞ্জ এইম ড্রিল আগে করুন।")
        if (out.isEmpty()) out += Txt("No repeated pattern yet — keep testing and reporting.", "এখনও পুনরাবৃত্ত প্যাটার্ন নেই — টেস্ট চালিয়ে যান।")
        return out
    }
}
