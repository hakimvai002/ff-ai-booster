package com.ffaibooster.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ffaibooster.engine.DeviceScan
import com.ffaibooster.engine.HudLayout
import kotlin.math.roundToInt

/**
 * Scaled visual preview of the phone's landscape screen. Buttons are drawn at their
 * physical size relative to the screen. Drag to move; tap to select.
 * [focus] limits interaction (and highlights) to the given button ids.
 */
@Composable
fun HudPreview(
    scan: DeviceScan,
    hud: HudLayout,
    bengali: Boolean,
    selected: String?,
    onSelect: (String) -> Unit,
    onMove: ((id: String, x: Float, y: Float) -> Unit)?,
    focus: Set<String>? = null,
    modifier: Modifier = Modifier,
) {
    var box by remember { mutableStateOf(IntSize.Zero) }
    val ratio = (scan.widthPx.toFloat() / scan.heightPx).coerceIn(1.3f, 2.6f)
    val density = LocalDensity.current
    Box(
        modifier.fillMaxWidth().aspectRatio(ratio)
            .background(Color(0xFF1C2A1E), RoundedCornerShape(14.dp))
            .border(2.dp, Color(0xFF3A4458), RoundedCornerShape(14.dp))
            .onSizeChanged { box = it },
    ) {
        // faint "game world" horizon
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.45f).background(Color(0xFF2B4057), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)))
        Text("+", color = Color.White, fontSize = 18.sp, modifier = Modifier.align(Alignment.Center))
        if (box.width > 0) {
            val pxPerMm = box.width / scan.widthMm.toFloat()
            hud.buttons.forEach { b ->
                val d = (b.sizeMm * pxPerMm).coerceAtLeast(18f)
                val dDp = with(density) { d.toDp() }
                val active = focus == null || b.id in focus
                val isSel = b.id == selected
                var pos by remember(b.id, b.x, b.y, box) { mutableStateOf(Offset2(b.x * box.width, b.y * box.height)) }
                Box(
                    Modifier
                        .offset { IntOffset((pos.x - d / 2).roundToInt(), (pos.y - d / 2).roundToInt()) }
                        .size(dDp)
                        .background(
                            when {
                                isSel -> Neon.copy(alpha = 0.75f)
                                active -> Color.White.copy(alpha = 0.28f)
                                else -> Color.White.copy(alpha = 0.10f)
                            }, CircleShape,
                        )
                        .border(if (isSel) 2.dp else 1.dp, if (isSel) Neon2 else Color.White.copy(alpha = if (active) 0.8f else 0.3f), CircleShape)
                        .pointerInput(b.id, active) {
                            if (active) detectTapGestures { onSelect(b.id) }
                        }
                        .pointerInput(b.id, active, box) {
                            if (active && onMove != null) detectDragGestures(
                                onDragStart = { onSelect(b.id) },
                                onDragEnd = { onMove(b.id, pos.x / box.width, pos.y / box.height) },
                            ) { change, drag ->
                                change.consume()
                                pos = Offset2(
                                    (pos.x + drag.x).coerceIn(d / 2, box.width - d / 2),
                                    (pos.y + drag.y).coerceIn(d / 2, box.height - d / 2),
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(b.name.get(bengali).substringBefore(" ("), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, lineHeight = 9.sp, maxLines = 2)
                }
            }
        }
    }
}

private data class Offset2(val x: Float, val y: Float)

@Composable
fun FingerLegend(bengali: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tag(if (bengali) "সিলেক্ট = কমলা" else "Selected = orange", Neon)
        Tag(if (bengali) "টেনে সরান" else "Drag to move", Cyan)
    }
}
