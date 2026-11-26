@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.prince.ghanaianteacherslessonaid.ui.classroom

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prince.ghanaianteacherslessonaid.domain.logic.Calc
import com.prince.ghanaianteacherslessonaid.domain.logic.Units
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.teacher.ClassesViewModel
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.theme.PdfRed
import com.prince.ghanaianteacherslessonaid.ui.tools.*
import com.prince.ghanaianteacherslessonaid.util.ShareUtil
import com.prince.ghanaianteacherslessonaid.util.findActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

// ---------------------------------------------------------------------------------------------
// Timer
// ---------------------------------------------------------------------------------------------

private fun clock(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60)

private fun alarm(context: Context) {
    try {
        ToneGenerator(AudioManager.STREAM_ALARM, 100).startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 2500)
    } catch (_: Exception) {
    }
    try {
        val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) v?.vibrate(VibrationEffect.createOneShot(800, VibrationEffect.DEFAULT_AMPLITUDE))
        else @Suppress("DEPRECATION") v?.vibrate(800)
    } catch (_: Exception) {
    }
}

@Composable
fun TimerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var total by rememberSaveable { mutableIntStateOf(10 * 60) }
    var remaining by rememberSaveable { mutableIntStateOf(10 * 60) }
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var custom by remember { mutableStateOf("") }

    // Count down against the clock (not by counting ticks), so it stays accurate.
    LaunchedEffect(running) {
        if (running) {
            val end = System.currentTimeMillis() + remaining * 1000L
            while (running) {
                val left = Math.ceil((end - System.currentTimeMillis()) / 1000.0).toInt()
                remaining = left.coerceAtLeast(0)
                if (left <= 0) {
                    running = false
                    finished = true
                    alarm(context)
                    break
                }
                delay(200)
            }
        }
    }
    // The screen stays on while the timer runs.
    DisposableEffect(running) {
        val window = context.findActivity()?.window
        if (running) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    fun setTime(minutes: Int) {
        running = false; finished = false
        total = minutes * 60; remaining = total
    }

    ToolScaffold(title = "Classroom timer", subtitle = "Stays awake while counting", onBack = onBack) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val track = MaterialTheme.colorScheme.surfaceVariant
            val progress = if (total == 0) 0f else remaining.toFloat() / total
            val ring = if (finished) PdfRed else if (remaining <= 60 && running) Color(0xFFF2A900) else BrandBlue
            Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 18.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(track, 0f, 360f, false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(ring, -90f, 360f * progress, false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Text(
                    clock(remaining),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (finished) PdfRed else MaterialTheme.colorScheme.onSurface
                )
            }
            if (finished) Text("Time is up!", color = PdfRed, fontSize = 22.sp, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        if (running) running = false
                        else {
                            if (remaining <= 0) remaining = total
                            finished = false
                            running = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen)
                ) {
                    Icon(if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow, null)
                    HSpace(6)
                    Text(if (running) "Pause" else if (remaining == total || remaining <= 0) "Start" else "Resume")
                }
                OutlinedButton(onClick = { running = false; finished = false; remaining = total }) {
                    Icon(Icons.Filled.Refresh, null); HSpace(6); Text("Reset")
                }
            }

            SectionLabel("Quick times")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 5, 10, 15, 20, 30, 45, 60).forEach { m ->
                    FilterChip(selected = total == m * 60, onClick = { setTime(m) }, label = { Text("$m min") })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    FormField("Custom minutes", custom, { custom = it.filter(Char::isDigit).take(3) })
                }
                Button(enabled = (custom.toIntOrNull() ?: 0) in 1..600, onClick = { setTime(custom.toInt()) }) { Text("Set") }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Random picker and group maker
// ---------------------------------------------------------------------------------------------

@Composable
fun PickerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm = appViewModel("classes") { ClassesViewModel(it) }
    val classes by vm.classes.collectAsState()
    val allStudents by vm.allStudents.collectAsState()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var source by rememberSaveable { mutableStateOf("Typed names") }
    var typed by rememberSaveable { mutableStateOf("") }
    val sourceOptions = listOf("Typed names") + classes.map { it.name }
    val names: List<String> = if (source == "Typed names") {
        typed.lines().map { it.trim() }.filter { it.isNotEmpty() }
    } else {
        val c = classes.firstOrNull { it.name == source }
        allStudents.filter { it.classId == c?.id }.map { it.name }
    }

    // pick one
    var shown by remember { mutableStateOf("?") }
    var picking by remember { mutableStateOf(false) }
    val already = remember { mutableStateListOf<String>() }
    var avoidRepeats by rememberSaveable { mutableStateOf(true) }

    // groups
    var groupCount by rememberSaveable { mutableIntStateOf(4) }
    var groups by remember { mutableStateOf<List<List<String>>>(emptyList()) }

    ToolScaffold(title = "Picker and groups", subtitle = "${names.size} names", onBack = onBack) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DropdownField("Names from", sourceOptions, if (source in sourceOptions) source else "Typed names", { source = it; already.clear(); groups = emptyList() })
            if (source == "Typed names") {
                FormField("Names (one per line)", typed, { typed = it; already.clear() }, singleLine = false, minLines = 4)
            }
            SimpleTabs(listOf("Pick one", "Make groups"), tab) { tab = it }

            if (tab == 0) {
                val pool = if (avoidRepeats) names.filter { it !in already } else names
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(BrandBlue.copy(alpha = 0.10f), RoundedCornerShape(24.dp))
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(shown, fontSize = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = BrandBlue)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = avoidRepeats, onCheckedChange = { avoidRepeats = it })
                    HSpace(8)
                    Text("Do not repeat until everyone has had a turn", Modifier.weight(1f), fontSize = 13.sp)
                }
                Button(
                    enabled = names.isNotEmpty() && !picking,
                    onClick = {
                        scope.launch {
                            picking = true
                            var candidates = pool
                            if (candidates.isEmpty()) { already.clear(); candidates = names }
                            repeat(14) { i ->
                                shown = candidates[Random.nextInt(candidates.size)]
                                delay(60L + i * 18L)
                            }
                            val winner = candidates[Random.nextInt(candidates.size)]
                            shown = winner
                            if (avoidRepeats) already.add(winner)
                            picking = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Casino, null); HSpace(8); Text(if (picking) "Picking..." else "Pick a student")
                }
                if (avoidRepeats && already.isNotEmpty()) {
                    Text("Picked so far (${already.size} of ${names.size}): ${already.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { already.clear(); shown = "?" }) { Text("Start over") }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Number of groups", Modifier.weight(1f))
                    IconButton(onClick = { if (groupCount > 2) groupCount-- }) { Icon(Icons.Filled.Remove, "Fewer groups") }
                    Text("$groupCount", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    IconButton(onClick = { if (groupCount < 20) groupCount++ }) { Icon(Icons.Filled.Add, "More groups") }
                }
                Button(
                    enabled = names.size >= 2,
                    onClick = {
                        val n = groupCount.coerceAtMost(names.size)
                        val shuffled = names.shuffled()
                        groups = List(n) { g -> shuffled.filterIndexed { i, _ -> i % n == g } }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Icon(Icons.Filled.Shuffle, null); HSpace(8); Text("Make groups") }

                groups.forEachIndexed { i, members ->
                    RowCard {
                        Text("Group ${i + 1}  (${members.size})", fontWeight = FontWeight.Bold, color = BrandBlue)
                        members.forEach { Text(it) }
                    }
                }
                if (groups.isNotEmpty()) {
                    OutlinedButton(onClick = {
                        val text = groups.mapIndexed { i, g -> "Group ${i + 1}: ${g.joinToString(", ")}" }.joinToString("\n")
                        ShareUtil.shareText(context, text, whatsApp = true)
                    }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.Share, null); HSpace(8); Text("Send groups to WhatsApp") }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Scientific calculator
// ---------------------------------------------------------------------------------------------

@Composable
fun CalculatorScreen(onBack: () -> Unit) {
    var expr by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf("") }
    var degrees by rememberSaveable { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }

    fun evaluate(commit: Boolean) {
        if (expr.isBlank()) { result = ""; error = false; return }
        try {
            val r = Calc.format(Calc.evaluate(expr, degrees))
            if (r == "Error") { if (commit) { error = true; result = "Math error" } else result = "" }
            else {
                error = false
                result = r
                if (commit) {
                    history.add(0, "$expr = $r")
                    if (history.size > 8) history.removeAt(history.lastIndex)
                    expr = r
                }
            }
        } catch (e: Calc.CalcException) {
            if (commit) { error = true; result = e.message ?: "Error" } else { result = ""; error = false }
        }
    }

    fun press(key: String) {
        when (key) {
            "C" -> { expr = ""; result = ""; error = false }
            "⌫" -> { expr = expr.dropLast(1); evaluate(false) }
            "=" -> evaluate(true)
            else -> { if (error) { expr = ""; error = false }; expr += key; evaluate(false) }
        }
    }

    ToolScaffold(title = "Calculator", subtitle = if (degrees) "Degrees" else "Radians", onBack = onBack,
        actions = {
            TextButton(onClick = { degrees = !degrees; evaluate(false) }) {
                Text(if (degrees) "DEG" else "RAD", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    ) {
        Column(Modifier.padding(12.dp).verticalScroll(rememberScrollState())) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(expr.ifEmpty { "0" }, fontSize = 28.sp, maxLines = 2, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurface)
                Text(result, fontSize = 22.sp, color = if (error) PdfRed else BrandBlue, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Spacer(Modifier.height(10.dp))
            val rows = listOf(
                listOf("sin(", "cos(", "tan(", "log(", "ln("),
                listOf("√(", "^", "(", ")", "⌫"),
                listOf("7", "8", "9", "÷", "C"),
                listOf("4", "5", "6", "×", "%"),
                listOf("1", "2", "3", "-", "π"),
                listOf("0", ".", "!", "+", "=")
            )
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "-", "+", "^", "%", "!")
                        val container = when {
                            key == "=" -> BrandGreen
                            key == "C" || key == "⌫" -> PdfRed.copy(alpha = 0.85f)
                            isOp -> BrandBlue
                            key.length > 1 && key.endsWith("(") -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val textColor = if (container == MaterialTheme.colorScheme.surface || container == MaterialTheme.colorScheme.surfaceVariant)
                            MaterialTheme.colorScheme.onSurface else Color.White
                        Box(
                            Modifier
                                .weight(1f)
                                .height(54.dp)
                                .background(container, RoundedCornerShape(14.dp))
                                .clickable { press(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(key.removeSuffix("("), color = textColor, fontSize = if (key.length > 1) 15.sp else 20.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            if (history.isNotEmpty()) {
                SectionLabel("History")
                history.forEach { h ->
                    Text(h, Modifier.fillMaxWidth().clickable { expr = h.substringAfter("= ").trim() }.padding(vertical = 4.dp), fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Unit converter
// ---------------------------------------------------------------------------------------------

@Composable
fun ConverterScreen(onBack: () -> Unit) {
    var category by rememberSaveable { mutableStateOf(Units.categories.keys.first()) }
    var fromIdx by rememberSaveable { mutableIntStateOf(0) }
    var toIdx by rememberSaveable { mutableIntStateOf(1) }
    var input by rememberSaveable { mutableStateOf("1") }

    val units = Units.categories.getValue(category)
    val from = units[fromIdx.coerceIn(0, units.lastIndex)]
    val to = units[toIdx.coerceIn(0, units.lastIndex)]
    val value = input.toDoubleOrNull()
    val out = value?.let { Calc.format(Units.convert(it, from, to)) }

    ToolScaffold(title = "Unit converter", subtitle = category, onBack = onBack) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DropdownField("Measuring", Units.categories.keys.toList(), category, { category = it; fromIdx = 0; toIdx = 1 })
            FormField("Value", input, { input = it.filter { c -> c.isDigit() || c == '.' || c == '-' }.take(15) }, number = true)
            DropdownField("From", units.map { it.name }, from.name, { n -> fromIdx = units.indexOfFirst { it.name == n } })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                IconButton(onClick = { val t = fromIdx; fromIdx = toIdx; toIdx = t }) { Icon(Icons.Filled.SwapVert, "Swap units") }
            }
            DropdownField("To", units.map { it.name }, to.name, { n -> toIdx = units.indexOfFirst { it.name == n } })
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(BrandBlue.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (out != null) "$out  ${to.name.substringAfter('(', to.name).removeSuffix(")")}" else "Enter a number",
                    fontSize = 26.sp, fontWeight = FontWeight.Bold, color = BrandBlue, textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Scratchpad (whiteboard)
// ---------------------------------------------------------------------------------------------

private class Ink(val points: List<Offset>, val color: Color, val width: Float) {
    val path: Path = Path().apply {
        if (points.isNotEmpty()) {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
            if (points.size == 1) lineTo(points[0].x + 0.1f, points[0].y + 0.1f) // a dot
        }
    }
}

@Composable
fun ScratchpadScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<Ink>() }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var color by remember { mutableStateOf(Color(0xFF1F2A44)) }
    var width by remember { mutableFloatStateOf(6f) }
    var canvasSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val palette = listOf(Color(0xFF1F2A44), Color(0xFFE84A4A), BrandBlue, BrandGreen, Color(0xFFF2A900), Color(0xFF7B61FF), Color.White)

    fun share() {
        if (canvasSize.width == 0 || strokes.isEmpty()) return
        val bmp = Bitmap.createBitmap(canvasSize.width, canvasSize.height, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(android.graphics.Color.WHITE)
        strokes.forEach { ink ->
            val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                this.color = android.graphics.Color.argb((ink.color.alpha * 255).toInt(), (ink.color.red * 255).toInt(), (ink.color.green * 255).toInt(), (ink.color.blue * 255).toInt())
                style = AndroidPaint.Style.STROKE
                strokeWidth = ink.width
                strokeCap = AndroidPaint.Cap.ROUND
                strokeJoin = AndroidPaint.Join.ROUND
            }
            val path = AndroidPath()
            ink.points.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
            if (ink.points.size == 1) path.lineTo(ink.points[0].x + 0.1f, ink.points[0].y + 0.1f)
            c.drawPath(path, p)
        }
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "scratchpad.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        ShareUtil.shareFile(context, uri, "image/png", "Share drawing")
    }

    ToolScaffold(
        title = "Scratchpad",
        subtitle = "Sketch or work out a problem",
        onBack = onBack,
        actions = {
            IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) { Icon(Icons.Filled.Undo, "Undo", tint = Color.White) }
            IconButton(onClick = { strokes.clear() }) { Icon(Icons.Filled.Delete, "Clear", tint = Color.White) }
            IconButton(onClick = { share() }) { Icon(Icons.Filled.Share, "Share drawing", tint = Color.White) }
        }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            palette.forEach { c ->
                Box(
                    Modifier
                        .size(if (c == color) 34.dp else 28.dp)
                        .background(c, CircleShape)
                        .background(Color.Transparent, CircleShape)
                        .clickable { color = c }
                ) {
                    if (c == Color.White) Text("E", Modifier.align(Alignment.Center), fontSize = 12.sp, color = Color.Gray)
                }
            }
            Slider(value = width, onValueChange = { width = it }, valueRange = 2f..30f, modifier = Modifier.weight(1f))
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp)
                .background(Color.White, RoundedCornerShape(16.dp))
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(color, width) {
                        detectDragGestures(
                            onDragStart = { current = listOf(it) },
                            onDrag = { change, _ -> current = current + change.position },
                            onDragEnd = { if (current.isNotEmpty()) strokes.add(Ink(current, color, width)); current = emptyList() },
                            onDragCancel = { current = emptyList() }
                        )
                    }
            ) {
                canvasSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())
                strokes.forEach { drawPath(it.path, it.color, style = Stroke(it.width, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                if (current.size > 1) {
                    drawPath(Ink(current, color, width).path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}
