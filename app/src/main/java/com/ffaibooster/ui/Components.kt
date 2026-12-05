package com.ffaibooster.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ffaibooster.device.OpResult
import com.ffaibooster.device.OpStatus

// ---------------- Theme ----------------
val Neon = Color(0xFFFF6A00)
val Neon2 = Color(0xFFFFC233)
val Cyan = Color(0xFF26E0FF)
val Ok = Color(0xFF34D399)
val Warn = Color(0xFFFBBF24)
val Bad = Color(0xFFF87171)

private val DarkColors = darkColorScheme(
    primary = Neon, onPrimary = Color.Black, secondary = Cyan, onSecondary = Color.Black,
    background = Color(0xFF0B0D12), onBackground = Color(0xFFE8EAF0),
    surface = Color(0xFF151922), onSurface = Color(0xFFE8EAF0),
    surfaceVariant = Color(0xFF1E2430), onSurfaceVariant = Color(0xFFA9B0C0),
    outline = Color(0xFF2E3546),
)
private val LightColors = lightColorScheme(
    primary = Color(0xFFE25500), onPrimary = Color.White, secondary = Color(0xFF007C99), onSecondary = Color.White,
    background = Color(0xFFF5F6F9), onBackground = Color(0xFF12141A),
    surface = Color.White, onSurface = Color(0xFF12141A),
    surfaceVariant = Color(0xFFECEEF3), onSurfaceVariant = Color(0xFF545B6B),
    outline = Color(0xFFD5D9E2),
)

@Composable
fun FFTheme(dark: Boolean, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)

// ---------------- Layout pieces ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(vm: AppViewModel, title: String, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold, maxLines = 1) },
                navigationIcon = { IconButton(onClick = { vm.back() }) { Icon(Icons.Filled.ArrowBack, contentDescription = vm.t("Back", "পেছনে")) } },
                actions = { LangToggle(vm) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun LangToggle(vm: AppViewModel) {
    TextButton(onClick = { vm.setLang(!vm.bengali) }) { Text(if (vm.bengali) "EN" else "বাং", fontWeight = FontWeight.Bold) }
}

@Composable
fun GCard(modifier: Modifier = Modifier, highlight: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
    ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content) }
}

@Composable
fun SectionTitle(text: String) = Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

@Composable
fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium)

/** Label/value row with an optional small explanation beneath. */
@Composable
fun KV(label: String, value: String, note: String? = null, valueColor: Color = Color.Unspecified) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End,
                color = if (valueColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else valueColor, modifier = Modifier.weight(1f))
        }
        if (!note.isNullOrBlank()) Hint(note)
    }
}

@Composable
fun BigValue(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 30.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Hint(label)
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(56.dp)
            .background(
                if (enabled) Brush.horizontalGradient(listOf(Neon, Neon2)) else Brush.horizontalGradient(listOf(Color.Gray, Color.Gray)),
                RoundedCornerShape(14.dp),
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color.Black, fontWeight = FontWeight.Black, fontSize = 16.sp, textAlign = TextAlign.Center) }
}

@Composable
fun Tag(text: String, color: Color) {
    Box(Modifier.background(color.copy(alpha = 0.18f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

fun statusColor(s: OpStatus) = when (s) {
    OpStatus.SUCCESS -> Ok
    OpStatus.FAILED -> Bad
    OpStatus.NOT_SUPPORTED -> Color.Gray
    OpStatus.PERMISSION_REQUIRED -> Warn
    OpStatus.MANUAL_ACTION_REQUIRED -> Cyan
}

fun statusLabel(s: OpStatus, bn: Boolean) = when (s) {
    OpStatus.SUCCESS -> if (bn) "সফল" else "SUCCESS"
    OpStatus.FAILED -> if (bn) "ব্যর্থ" else "FAILED"
    OpStatus.NOT_SUPPORTED -> if (bn) "সাপোর্টেড নয়" else "NOT SUPPORTED"
    OpStatus.PERMISSION_REQUIRED -> if (bn) "অনুমতি লাগবে" else "PERMISSION REQUIRED"
    OpStatus.MANUAL_ACTION_REQUIRED -> if (bn) "নিজে করতে হবে" else "MANUAL ACTION REQUIRED"
}

@Composable
fun ResultRow(vm: AppViewModel, r: OpResult, onOpen: (android.content.Intent) -> Unit) {
    GCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(vm.t(r.title, r.titleBn), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Tag(statusLabel(r.status, vm.bengali), statusColor(r.status))
        }
        Hint(vm.t(r.detail, r.detailBn))
        r.action?.let { i -> OutlinedButton(onClick = { onOpen(i) }) { Text(vm.t("Open settings", "সেটিংস খুলুন")) } }
    }
}

/** Expandable "why" text used beside settings. */
@Composable
fun Expandable(title: String, content: @Composable ColumnScope.() -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text((if (open) "▾ " else "▸ ") + title, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { open = !open }.padding(vertical = 4.dp))
        AnimatedVisibility(open) { Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content) }
    }
}

@Composable
fun NeedScan(vm: AppViewModel) {
    GCard(highlight = true) {
        SectionTitle(vm.t("Scan needed", "স্ক্যান প্রয়োজন"))
        Body(vm.t("This feature uses your phone's real measurements. Scan first — it takes about 5 seconds.", "এই ফিচার আপনার ফোনের আসল মাপ ব্যবহার করে। আগে স্ক্যান করুন — প্রায় ৫ সেকেন্ড লাগে।"))
        PrimaryButton(vm.t("SCAN MY PHONE", "আমার ফোন স্ক্যান করুন")) { vm.go(Screen.SCAN) }
    }
}
