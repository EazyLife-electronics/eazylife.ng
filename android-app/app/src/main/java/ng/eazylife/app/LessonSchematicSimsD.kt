package ng.eazylife.app

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/* Lessons 24–26: combinational logic, sequential logic, displays and keypads. */

private fun fxD(x: Float, d: Int = 1) = String.format(java.util.Locale.US, "%.${d}f", x)

// small gate drawer (AND = 0, OR = 1, XOR = 2) used by the adder diagrams
private fun DrawScope.gateShape(kind: Int, cx: Float, cy: Float, s: Float, color: Color) {
    val body = Path()
    if (kind == 0) {
        body.moveTo((cx - 40f) * s, (cy - 30f) * s); body.lineTo(cx * s, (cy - 30f) * s)
        body.arcTo(Rect((cx - 30f) * s, (cy - 30f) * s, (cx + 30f) * s, (cy + 30f) * s), -90f, 180f, false)
        body.lineTo((cx - 40f) * s, (cy + 30f) * s); body.close()
    } else {
        body.moveTo((cx - 40f) * s, (cy - 30f) * s)
        body.quadraticBezierTo((cx + 10f) * s, (cy - 30f) * s, (cx + 40f) * s, cy * s)
        body.quadraticBezierTo((cx + 10f) * s, (cy + 30f) * s, (cx - 40f) * s, (cy + 30f) * s)
        body.quadraticBezierTo((cx - 20f) * s, cy * s, (cx - 40f) * s, (cy - 30f) * s)
        body.close()
    }
    drawPath(body, Color.White)
    drawPath(body, color, style = Stroke(3.5f * s, join = StrokeJoin.Round))
    if (kind == 2) {
        val extra = Path().apply { moveTo((cx - 48f) * s, (cy - 30f) * s); quadraticBezierTo((cx - 28f) * s, cy * s, (cx - 48f) * s, (cy + 30f) * s) }
        drawPath(extra, color, style = Stroke(3.5f * s, cap = StrokeCap.Round))
    }
}

private fun lv(on: Boolean) = if (on) Live else PartInk

private fun DrawScope.badge(s: Float, x: Float, y: Float, name: String, on: Boolean) {
    drawCircle(if (on) Live else Color(0xFFE2E8F0), 16f * s, Offset(x * s, y * s))
    drawCircle(PartInk, 16f * s, Offset(x * s, y * s), style = Stroke(3f * s))
    lbl(if (on) "1" else "0", x * s, (y + 5f) * s, 14f * s, PartInk)
    lbl(name, (x - 28f) * s, (y + 5f) * s, 12f * s, ToolInk)
}

private fun DrawScope.lamp(s: Float, x: Float, y: Float, name: String, on: Boolean) {
    if (on) for (i in 3 downTo 1) drawCircle(Color(0xFFFACC15).copy(alpha = 0.16f), (12f + i * 8f) * s, Offset(x * s, y * s))
    drawCircle(if (on) Color(0xFFFACC15) else Color(0xFFE2E8F0), 16f * s, Offset(x * s, y * s))
    drawCircle(PartInk, 16f * s, Offset(x * s, y * s), style = Stroke(3f * s))
    lbl(if (on) "1" else "0", x * s, (y + 5f) * s, 14f * s, PartInk)
    lbl(name, x * s, (y - 24f) * s, 10f * s, ToolMuted)
}

// =============================================================== Module 24: Boolean minimisation and adders

private fun covers(pat: IntArray, m: Int): Boolean {
    for (v in 0..2) {
        val bit = (m shr (2 - v)) and 1
        if (pat[v] != 2 && pat[v] != bit) return false
    }
    return true
}

private fun coveredBy(pat: IntArray): List<Int> = (0..7).filter { covers(pat, it) }

private fun primeImplicants(ones: List<Int>): List<IntArray> {
    val valid = ArrayList<IntArray>()
    for (a in 0..2) for (b in 0..2) for (c in 0..2) {
        val pat = intArrayOf(a, b, c)
        val cov = coveredBy(pat)
        if (cov.isNotEmpty() && cov.all { it in ones }) valid.add(pat)
    }
    return valid.filter { p ->
        val cp = coveredBy(p)
        valid.none { q -> q !== p && coveredBy(q).size > cp.size && cp.all { covers(q, it) } }
    }
}

private fun minimalCover(ones: List<Int>): List<IntArray> {
    if (ones.isEmpty() || ones.size == 8) return emptyList()
    val pr = primeImplicants(ones)
    var best: List<IntArray> = emptyList()
    var bestScore = Int.MAX_VALUE
    for (mask in 1 until (1 shl pr.size)) {
        val chosen = pr.indices.filter { (mask shr it) and 1 == 1 }.map { pr[it] }
        if (ones.all { m -> chosen.any { covers(it, m) } }) {
            val score = chosen.size * 100 + chosen.sumOf { p -> p.count { it != 2 } }
            if (score < bestScore) { bestScore = score; best = chosen }
        }
    }
    return best
}

private fun termText(p: IntArray): String {
    val sb = StringBuilder()
    for (v in 0..2) if (p[v] != 2) { sb.append("ABC"[v]); if (p[v] == 0) sb.append('′') }
    return if (sb.isEmpty()) "1" else sb.toString()
}

@Composable
internal fun CombinationalSim() {
    val f = remember { mutableStateListOf(false, true, false, true, false, false, true, true) } // minterms 1,3,6,7
    val ones = f.indices.filter { f[it] }
    val cover = remember(ones) { minimalCover(ones) }
    val expr = when {
        ones.isEmpty() -> "0"
        ones.size == 8 -> "1"
        else -> cover.joinToString(" + ") { termText(it) }
    }
    val gray = intArrayOf(0, 1, 3, 2)
    val colors = listOf(Color(0xFF007A6B), Color(0xFFF59E0B), Color(0xFF2563EB), Color(0xFFDC2626))

    Text("Tap a cell in the K-map to flip an output, then watch the expression simplify.", color = Brand.muted, fontSize = 12.sp)
    Canvas(
        Modifier.fillMaxWidth().paper().aspectRatio(620f / 250f).pointerInput(Unit) {
            detectTapGestures { p ->
                val sc = size.width / 620f
                val x = p.x / sc
                val y = p.y / sc
                if (x in 80f..340f && y in 70f..190f) {
                    val col = ((x - 80f) / 65f).toInt().coerceIn(0, 3)
                    val row = ((y - 70f) / 60f).toInt().coerceIn(0, 1)
                    val m = row * 4 + gray[col]
                    f[m] = !f[m]
                }
            }
        }
    ) {
        val s = size.width / 620f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        lbl("K-map for F(A, B, C)", 210f * s, 24f * s, 12f * s, ToolInk)
        val colLabels = listOf("00", "01", "11", "10")
        for (c in 0..3) lbl(colLabels[c], (80f + c * 65f + 32f) * s, 62f * s, 11f * s, ToolMuted)
        lbl("BC →", 40f * s, 62f * s, 10f * s); lbl("A = 0", 52f * s, 106f * s, 11f * s, ToolMuted); lbl("A = 1", 52f * s, 166f * s, 11f * s, ToolMuted)
        for (r in 0..1) for (c in 0..3) {
            val m = r * 4 + gray[c]
            drawRect(Color.White, o(80f + c * 65f, 70f + r * 60f), Size(65f * s, 60f * s))
            cover.forEachIndexed { gi, p -> if (covers(p, m)) drawRect(colors[gi % 4].copy(alpha = 0.22f), o(80f + c * 65f, 70f + r * 60f), Size(65f * s, 60f * s)) }
            drawRect(Color(0xFF9CA3AF), o(80f + c * 65f, 70f + r * 60f), Size(65f * s, 60f * s), style = Stroke(1.5f * s))
            lbl(if (f[m]) "1" else "0", (80f + c * 65f + 32f) * s, (70f + r * 60f + 38f) * s, 22f * s, if (f[m]) ToolInk else Color(0xFFB8C4C1))
            lbl("m$m", (80f + c * 65f + 12f) * s, (70f + r * 60f + 14f) * s, 8f * s, Color(0xFF9CA3AF))
        }
        // truth table
        lbl("A B C | F", 470f * s, 62f * s, 11f * s, ToolMuted)
        for (m in 0..7) {
            val y = 80f + m * 16f
            if (f[m]) drawRoundRect(Color(0xFFD7F5E6), o(412f, y - 11f), Size(120f * s, 15f * s), CornerRadius(3f * s))
            lbl("${(m shr 2) and 1} ${(m shr 1) and 1} ${m and 1} | ${if (f[m]) 1 else 0}", 470f * s, y * s, 11f * s, ToolInk)
        }
        cover.forEachIndexed { gi, p -> lbl("group ${gi + 1}: ${termText(p)}", (90f + (gi % 2) * 150f) * s, (210f + (gi / 2) * 18f) * s, 11f * s, colors[gi % 4], Paint.Align.LEFT) }
    }
    SchTiles("Minterms (F = 1)" to if (ones.isEmpty()) "none" else ones.joinToString(","), "Simplified F" to expr, "Groups" to "${cover.size}")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { for (i in 0..7) f[i] = false }) { Text("All 0") }
        TextButton(onClick = { for (i in 0..7) f[i] = true }) { Text("All 1") }
        TextButton(onClick = { for (i in 0..7) f[i] = i in listOf(1, 3, 6, 7) }) { Text("Example") }
    }
    HintText("Each group of 1, 2 or 4 neighbouring 1s (edges wrap around) drops the variables that change inside it. Bigger groups mean fewer literals and so fewer gates. ′ means NOT. This tool finds a minimal sum-of-products cover for three variables.")

    // -------- adders
    var full by remember { mutableStateOf(0) }
    var a by remember { mutableStateOf(1) }
    var b by remember { mutableStateOf(1) }
    var cin by remember { mutableStateOf(0) }
    val av = a == 1; val bv = b == 1; val cv = cin == 1
    val s1 = av != bv; val c1 = av && bv
    val sum = if (full == 0) s1 else (s1 != cv)
    val c2 = s1 && cv
    val carry = if (full == 0) c1 else (c1 || c2)
    Text("Adder circuits built from gates", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    SchChips(listOf("Half adder", "Full adder"), full) { full = it }
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 250f)) {
        val s = size.width / 620f
        if (full == 0) {
            badge(s, 50f, 54f, "A", av); badge(s, 50f, 176f, "B", bv)
            wire(s, lv(av), 66f, 54f, 226f, 54f); wire(s, lv(av), 140f, 54f, 140f, 144f, 230f, 144f)
            wire(s, lv(bv), 66f, 176f, 230f, 176f); wire(s, lv(bv), 170f, 176f, 170f, 86f, 226f, 86f)
            gateShape(2, 270f, 70f, s, PartInk); gateShape(0, 270f, 160f, s, PartInk)
            lbl("XOR", 270f * s, 118f * s, 10f * s); lbl("AND", 270f * s, 208f * s, 10f * s)
            wire(s, lv(sum), 310f, 70f, 440f, 70f); wire(s, lv(carry), 300f, 160f, 440f, 160f)
            lamp(s, 460f, 70f, "SUM", sum); lamp(s, 460f, 160f, "CARRY", carry)
            lbl("Sum = A ⊕ B", 540f * s, 74f * s, 11f * s, ToolMuted); lbl("Carry = A · B", 540f * s, 164f * s, 11f * s, ToolMuted)
        } else {
            badge(s, 40f, 50f, "A", av); badge(s, 40f, 100f, "B", bv); badge(s, 40f, 200f, "Cin", cv)
            wire(s, lv(av), 56f, 50f, 100f, 50f, 100f, 62f, 130f, 62f); wire(s, lv(bv), 56f, 100f, 100f, 100f, 100f, 98f, 130f, 98f)
            symBlock(s, 130f, 40f, 80f, 80f, "HA"); lbl("S", 198f * s, 66f * s, 10f * s); lbl("C", 198f * s, 102f * s, 10f * s)
            wire(s, lv(s1), 210f, 62f, 250f, 62f, 250f, 132f, 290f, 132f)
            wire(s, lv(cv), 56f, 200f, 260f, 200f, 260f, 168f, 290f, 168f)
            symBlock(s, 290f, 110f, 80f, 80f, "HA"); lbl("S", 358f * s, 136f * s, 10f * s); lbl("C", 358f * s, 172f * s, 10f * s)
            wire(s, lv(sum), 370f, 132f, 560f, 132f)
            wire(s, lv(c1), 210f, 98f, 420f, 98f, 420f, 169f, 440f, 169f)
            wire(s, lv(c2), 370f, 168f, 395f, 168f, 395f, 201f, 440f, 201f)
            gateShape(1, 480f, 185f, s, PartInk); lbl("OR", 480f * s, 232f * s, 10f * s)
            wire(s, lv(carry), 520f, 185f, 560f, 185f)
            lamp(s, 585f, 132f, "SUM", sum); lamp(s, 585f, 185f, "Cout", carry)
        }
    }
    val total = (if (av) 1 else 0) + (if (bv) 1 else 0) + (if (full == 1 && cv) 1 else 0)
    SchTiles("Inputs added" to "$total", "Sum bit" to if (sum) "1" else "0", "Carry out" to if (carry) "1" else "0")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = av, onClick = { a = 1 - a }, label = { Text("A = $a") })
        FilterChip(selected = bv, onClick = { b = 1 - b }, label = { Text("B = $b") })
        if (full == 1) FilterChip(selected = cv, onClick = { cin = 1 - cin }, label = { Text("Cin = $cin") })
    }
    HintText(if (full == 0) "A half adder adds two bits: the XOR gate makes the sum bit and the AND gate makes the carry. It cannot accept a carry from a previous stage." else "A full adder adds A + B + carry-in. It is two half adders plus an OR gate for the two possible carries. Chain full adders to add multi-bit numbers.")
}

// =============================================================== Module 25: flip-flops, counters and shift registers

private class Tick(val inputs: Int, val q: Int)

private fun DrawScope.ffBlock(s: Float, x: Float, y: Float, w: Float, h: Float, title: String, pins: List<Pair<String, Float>>, q: Boolean) {
    drawRoundRect(Color(0xFFDDF1EA), Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s))
    drawRoundRect(PartInk, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s), style = Stroke(3f * s))
    lbl(title, (x + w / 2f) * s, (y + 16f) * s, 11f * s, ToolInk)
    pins.forEach { (name, frac) ->
        val py = y + h * frac
        if (name == "CLK") {
            val tri = Path().apply { moveTo(x * s, (py - 7f) * s); lineTo((x + 10f) * s, py * s); lineTo(x * s, (py + 7f) * s); close() }
            drawPath(tri, PartInk)
            lbl("CLK", (x + 18f) * s, (py + 4f) * s, 9f * s, ToolInk, Paint.Align.LEFT)
        } else lbl(name, (x + 8f) * s, (py + 4f) * s, 11f * s, ToolInk, Paint.Align.LEFT)
    }
    lbl("Q", (x + w - 10f) * s, (y + h * 0.3f + 4f) * s, 11f * s, ToolInk, Paint.Align.RIGHT)
    lbl("Q̄", (x + w - 10f) * s, (y + h * 0.78f + 4f) * s, 11f * s, ToolMuted, Paint.Align.RIGHT)
    drawCircle(if (q) Color(0xFFFACC15) else Color(0xFFE2E8F0), 6f * s, Offset((x + w) * s, (y + h * 0.3f) * s))
    drawCircle(PartInk, 6f * s, Offset((x + w) * s, (y + h * 0.3f) * s), style = Stroke(2f * s))
}

@Composable
internal fun SequentialSim() {
    var type by remember { mutableStateOf(0) }
    var d by remember { mutableStateOf(1) }
    var t by remember { mutableStateOf(1) }
    var j by remember { mutableStateOf(1) }
    var k by remember { mutableStateOf(0) }
    var sIn by remember { mutableStateOf(1) }
    var q by remember { mutableStateOf(0) }
    var auto by remember { mutableStateOf(false) }
    var flashes by remember { mutableStateOf(0) }
    val history = remember { mutableStateListOf<Tick>() }

    fun inputsNow(): Int = when (type) { 0 -> d; 1 -> t; 2 -> j or (k shl 1); 3 -> 0; else -> sIn }
    fun tick() {
        val newQ = when (type) {
            0 -> d
            1 -> if (t == 1) q xor 1 else q
            2 -> when ((j shl 1) or k) { 0 -> q; 1 -> 0; 2 -> 1; else -> q xor 1 }
            3 -> (q + 1) and 3
            else -> ((q shl 1) or sIn) and 15
        }
        history.add(Tick(inputsNow(), newQ))
        while (history.size > 8) history.removeAt(0)
        q = newQ
        flashes++
    }
    fun reset() { q = 0; history.clear(); flashes++ }
    LaunchedEffect(auto) { while (auto) { delay(900); tick() } }

    val names = listOf("D flip-flop", "T flip-flop", "JK flip-flop", "2-bit counter", "4-bit shift register")
    SchChips(names.take(3), if (type < 3) type else -1) { type = it; reset() }
    SchChips(names.drop(3), if (type >= 3) type - 3 else -1) { type = it + 3; reset() }

    SchCanvas(620f / 215f) { s, clock ->
        val flashOn = (clock * 3f) % 1f < 0.4f
        val qb = { i: Int -> (q shr i) and 1 == 1 }
        when (type) {
            0, 1, 2 -> {
                val pins = when (type) { 0 -> listOf("D" to 0.3f, "CLK" to 0.78f); 1 -> listOf("T" to 0.3f, "CLK" to 0.78f); else -> listOf("J" to 0.22f, "CLK" to 0.52f, "K" to 0.82f) }
                ffBlock(s, 260f, 40f, 130f, 130f, names[type], pins, qb(0))
                pins.forEach { (name, frac) ->
                    val py = 40f + 130f * frac
                    if (name == "CLK") { wire(s, PartInk, 150f, py, 260f, py); lbl("clock ↑", 120f * s, (py + 4f) * s, 11f * s, ToolInk) }
                    else {
                        val v = when (name) { "D" -> d; "T" -> t; "J" -> j; else -> k } == 1
                        wire(s, lv(v), 175f, py, 260f, py); badge(s, 150f, py, name, v)
                    }
                }
                wire(s, lv(qb(0)), 390f, 40f + 130f * 0.3f, 470f, 40f + 130f * 0.3f); lamp(s, 490f, 40f + 130f * 0.3f, "Q", qb(0))
                wire(s, lv(!qb(0)), 390f, 40f + 130f * 0.78f, 470f, 40f + 130f * 0.78f); lamp(s, 490f, 40f + 130f * 0.78f, "Q̄", !qb(0))
            }
            3 -> {
                ffBlock(s, 120f, 40f, 130f, 120f, "T flip-flop 0", listOf("T" to 0.3f, "CLK" to 0.78f), qb(0))
                ffBlock(s, 330f, 40f, 130f, 120f, "T flip-flop 1", listOf("T" to 0.3f, "CLK" to 0.78f), qb(1))
                lbl("1", 100f * s, (40f + 36f + 4f) * s, 12f * s, ToolInk); wire(s, Live, 108f, 76f, 120f, 76f)
                wire(s, lv(qb(0)), 250f, 76f, 330f, 76f); lbl("Q0 → T1", 290f * s, 66f * s, 10f * s, ToolMuted)
                wire(s, PartInk, 60f, 134f, 60f, 186f, 480f, 186f); wire(s, PartInk, 60f, 134f, 120f, 134f); wire(s, PartInk, 310f, 186f, 310f, 134f, 330f, 134f)
                lbl("clock ↑ (common to both)", 270f * s, 204f * s, 10f * s, ToolMuted)
                lamp(s, 290f, 124f, "Q0", qb(0)); lamp(s, 495f, 76f, "Q1", qb(1))
                wire(s, lv(qb(1)), 460f, 76f, 478f, 76f)
            }
            else -> {
                for (i in 0..3) {
                    val x = 60f + i * 130f
                    ffBlock(s, x, 50f, 100f, 100f, "D flip-flop $i", listOf("D" to 0.3f, "CLK" to 0.78f), qb(i))
                    wire(s, PartInk, x - 12f, 188f, x - 12f, 128f, x, 128f)
                    if (i < 3) wire(s, lv(qb(i)), x + 100f, 80f, x + 130f, 80f)
                    lamp(s, x + 50f, 28f, "Q$i", qb(i))
                }
                wire(s, PartInk, 40f, 188f, 600f, 188f)
                wire(s, lv(sIn == 1), 20f, 80f, 60f, 80f); badge(s, 20f, 80f, "", sIn == 1); lbl("serial in", 22f * s, 106f * s, 10f * s, ToolMuted)
                lbl("shared clock ↑", 330f * s, 206f * s, 10f * s, ToolMuted)
            }
        }
        if (flashOn && flashes > 0) lbl("●", 600f * s, 16f * s, 14f * s, Live)
    }

    // timing diagram of the last eight clock edges
    val rows = history.toList()
    val laneNames: List<String>
    val laneVals: List<(Tick) -> Boolean>
    when (type) {
        0 -> { laneNames = listOf("D", "Q"); laneVals = listOf<(Tick) -> Boolean>({ r -> (r.inputs and 1) == 1 }, { r -> (r.q and 1) == 1 }) }
        1 -> { laneNames = listOf("T", "Q"); laneVals = listOf<(Tick) -> Boolean>({ r -> (r.inputs and 1) == 1 }, { r -> (r.q and 1) == 1 }) }
        2 -> { laneNames = listOf("J", "K", "Q"); laneVals = listOf<(Tick) -> Boolean>({ r -> (r.inputs and 1) == 1 }, { r -> (r.inputs and 2) == 2 }, { r -> (r.q and 1) == 1 }) }
        3 -> { laneNames = listOf("Q0", "Q1"); laneVals = listOf<(Tick) -> Boolean>({ r -> (r.q and 1) == 1 }, { r -> (r.q and 2) == 2 }) }
        else -> { laneNames = listOf("S in", "Q0", "Q1", "Q2", "Q3"); laneVals = listOf<(Tick) -> Boolean>({ r -> (r.inputs and 1) == 1 }, { r -> (r.q and 1) == 1 }, { r -> (r.q and 2) == 2 }, { r -> (r.q and 4) == 4 }, { r -> (r.q and 8) == 8 }) }
    }
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / (60f + laneNames.size * 34f))) {
        val s = size.width / 620f
        val x0 = 60f; val w = 540f; val per = w / 8f
        val h = 60f + laneNames.size * 34f
        drawRoundRect(Color(0xFFF1F7F5), Offset(0f, 0f), Size(620f * s, h * s), CornerRadius(10f * s))
        for (i in 0..8) l(s, Color(0xFFDCE8E4), x0 + i * per, 8f, x0 + i * per, h - 20f, 1f)
        fun lane(row: Int, name: String, value: (Int) -> Boolean, stepOffset: Float) {
            val top = 14f + row * 34f
            val hiY = top + 4f; val loY = top + 24f
            lbl(name, 28f * s, (top + 19f) * s, 11f * s, ToolInk)
            val p = Path()
            var first = true
            for (i in rows.indices) {
                val v = value(i)
                val xa = (x0 + (i + stepOffset) * per).coerceIn(x0, x0 + w)
                val xb = (x0 + (i + 1 + stepOffset) * per).coerceIn(x0, x0 + w)
                val y = (if (v) hiY else loY) * s
                if (first) { p.moveTo(xa * s, y); first = false } else p.lineTo(xa * s, y)
                p.lineTo(xb * s, y)
            }
            drawPath(p, if (name.startsWith("Q")) ToolTeal else Live, style = Stroke(3f * s, join = StrokeJoin.Round))
        }
        // clock lane
        val clkTop = 14f
        lbl("CLK", 28f * s, (clkTop + 19f) * s, 11f * s, ToolInk)
        val cp = Path()
        for (i in 0 until 8) {
            val xa = (x0 + i * per) * s; val xm = (x0 + (i + 0.5f) * per) * s; val xb = (x0 + (i + 1) * per) * s
            if (i == 0) cp.moveTo(xa, (clkTop + 24f) * s)
            cp.lineTo(xa, (clkTop + 24f) * s); cp.lineTo(xa, (clkTop + 4f) * s); cp.lineTo(xm, (clkTop + 4f) * s); cp.lineTo(xm, (clkTop + 24f) * s); cp.lineTo(xb, (clkTop + 24f) * s)
        }
        drawPath(cp, ToolInk, style = Stroke(2.5f * s, join = StrokeJoin.Round))
        laneNames.forEachIndexed { idx, n -> lane(idx + 1, n, { i -> laneVals[idx](rows[i]) }, if (n.startsWith("Q")) 0f else -0.5f) }
        if (rows.isEmpty()) lbl("Press Clock ↑ to start recording the timing diagram", 330f * s, (h / 2f) * s, 11f * s, ToolMuted)
        lbl("last 8 rising edges", 330f * s, (h - 6f) * s, 10f * s, ToolMuted)
    }

    val qText = when (type) { 3 -> "${q and 3} (binary ${(q and 3).toString(2).padStart(2, '0')})"; 4 -> (q and 15).toString(2).padStart(4, '0'); else -> "$q" }
    SchTiles("Stored value Q" to qText, "Clock edges" to "$flashes")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { tick() }) { Text("Clock ↑") }
        FilterChip(selected = auto, onClick = { auto = !auto }, label = { Text("Auto clock") })
        TextButton(onClick = { reset() }) { Text("Reset") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when (type) {
            0 -> FilterChip(selected = d == 1, onClick = { d = 1 - d }, label = { Text("D = $d") })
            1 -> FilterChip(selected = t == 1, onClick = { t = 1 - t }, label = { Text("T = $t") })
            2 -> { FilterChip(selected = j == 1, onClick = { j = 1 - j }, label = { Text("J = $j") }); FilterChip(selected = k == 1, onClick = { k = 1 - k }, label = { Text("K = $k") }) }
            4 -> FilterChip(selected = sIn == 1, onClick = { sIn = 1 - sIn }, label = { Text("Serial in = $sIn") })
            else -> Text("No data inputs: it counts every clock edge.", color = Brand.muted, fontSize = 12.sp)
        }
    }
    HintText(
        when (type) {
            0 -> "D flip-flop: on each rising clock edge Q copies D, and Q holds it until the next edge. Changing D between edges does nothing. This is one bit of memory."
            1 -> "T flip-flop: when T = 1 the output toggles on every rising edge, so it divides the clock frequency by two. When T = 0 it holds."
            2 -> "JK flip-flop: J = K = 0 holds, J = 0 K = 1 resets Q to 0, J = 1 K = 0 sets Q to 1, and J = K = 1 toggles. It has no forbidden input, unlike a basic SR latch."
            3 -> "A synchronous counter: both flip-flops see the same clock. The first toggles every edge; the second toggles only when Q0 = 1, so the pair counts 00, 01, 10, 11 and wraps."
            else -> "A shift register: each edge moves every stored bit one place along and loads the serial input into Q0. Four edges load four bits, turning serial data into parallel data."
        }
    )
}

// =============================================================== Module 26: seven-segment displays, multiplexing, keypad and LCD

private val seg7Codes = intArrayOf(0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F, 0x77, 0x7C, 0x39, 0x5E, 0x79, 0x71)
private val hexChars = "0123456789AbCdEF"

private fun DrawScope.hexSegment(s: Float, cx: Float, cy: Float, horizontal: Boolean, len: Float, th: Float, color: Color) {
    val hl = len / 2f; val ht = th / 2f
    val p = Path()
    if (horizontal) {
        p.moveTo((cx - hl) * s, cy * s); p.lineTo((cx - hl + ht) * s, (cy - ht) * s); p.lineTo((cx + hl - ht) * s, (cy - ht) * s)
        p.lineTo((cx + hl) * s, cy * s); p.lineTo((cx + hl - ht) * s, (cy + ht) * s); p.lineTo((cx - hl + ht) * s, (cy + ht) * s)
    } else {
        p.moveTo(cx * s, (cy - hl) * s); p.lineTo((cx + ht) * s, (cy - hl + ht) * s); p.lineTo((cx + ht) * s, (cy + hl - ht) * s)
        p.lineTo(cx * s, (cy + hl) * s); p.lineTo((cx - ht) * s, (cy + hl - ht) * s); p.lineTo((cx - ht) * s, (cy - hl + ht) * s)
    }
    p.close()
    drawPath(p, color)
}

private fun DrawScope.sevenSeg(s: Float, x: Float, y: Float, w: Float, h: Float, mask: Int, onColor: Color, offColor: Color, th: Float = 12f) {
    val hl = w - th * 0.4f
    val vl = h / 2f - th * 0.45f
    fun c(bit: Int) = if ((mask shr bit) and 1 == 1) onColor else offColor
    val xl = x + th / 2f; val xr = x + w - th / 2f; val xm = x + w / 2f
    val yt = y + th / 2f; val ym = y + h / 2f; val yb = y + h - th / 2f
    hexSegment(s, xm, yt, true, hl, th, c(0))
    hexSegment(s, xr, (yt + ym) / 2f, false, vl, th, c(1))
    hexSegment(s, xr, (ym + yb) / 2f, false, vl, th, c(2))
    hexSegment(s, xm, yb, true, hl, th, c(3))
    hexSegment(s, xl, (ym + yb) / 2f, false, vl, th, c(4))
    hexSegment(s, xl, (yt + ym) / 2f, false, vl, th, c(5))
    hexSegment(s, xm, ym, true, hl, th, c(6))
}

private val keypadChars = listOf("123A", "456B", "789C", "*0#D")

@Composable
internal fun DisplaysSim() {
    // -------- seven-segment decoding and current
    var value by remember { mutableStateOf(5f) }
    var anode by remember { mutableStateOf(0) }
    var rExp by remember { mutableStateOf(2.5f) }
    val v = value.roundToInt().coerceIn(0, 15)
    val code = seg7Codes[v]
    val litCount = Integer.bitCount(code)
    val r = Math.pow(10.0, rExp.toDouble())
    val iSeg = (5.0 - 2.0) / r * 1000.0
    val pinByte = if (anode == 1) (code.inv() and 0xFF) else code
    val segNames = "abcdefg"
    Text("Seven-segment display: which pins make which digit?", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    SchCanvas(620f / 230f) { s, clock ->
        sevenSeg(s, 60f, 30f, 90f, 160f, code, Color(0xFFEF4444), Color(0xFFEDE9E9), 16f)
        lbl("${hexChars[v]}", 105f * s, 215f * s, 14f * s, ToolInk)
        // pins table
        for (i in 0..6) {
            val on = (code shr i) and 1 == 1
            val pinHigh = if (anode == 1) !on else on
            val y = 30f + i * 24f
            lbl("${segNames[i]}", 230f * s, (y + 5f) * s, 14f * s, ToolInk)
            l(s, if (on) Live else Grey, 245f, y, 320f, y, 4f)
            drawCircle(if (on) Color(0xFFEF4444) else Color(0xFFE5E7EB), 8f * s, Offset(335f * s, y * s))
            lbl(if (pinHigh) "HIGH" else "LOW", 380f * s, (y + 4f) * s, 11f * s, if (pinHigh) Live else ToolMuted, Paint.Align.LEFT)
        }
        lbl("pin level the microcontroller must output", 450f * s, 24f * s, 10f * s, ToolMuted)
        lbl("byte (dp g f e d c b a)", 520f * s, 130f * s, 10f * s, ToolMuted)
        lbl("0x" + pinByte.toString(16).uppercase().padStart(2, '0'), 520f * s, 158f * s, 22f * s, ToolInk)
        lbl(pinByte.toString(2).padStart(8, '0'), 520f * s, 178f * s, 12f * s, ToolMuted)
        if ((clock * 2f) % 1f < 0.5f) { /* keeps the canvas animating lightly */ }
    }
    SchTiles("Segments lit" to "$litCount of 7", "Current per segment" to "${fxD(iSeg.toFloat(), 1)} mA", "Total from supply" to "${fxD((iSeg * litCount).toFloat(), 0)} mA")
    SchChips(listOf("Common cathode (1 = ON)", "Common anode (0 = ON)"), anode) { anode = it }
    SchSlider("Digit to show (0–F)", "${hexChars[v]}", value, 0f..15f, 1f) { value = it }
    SchSlider("Series resistor per segment", formatOhms(Math.pow(10.0, rExp.toDouble())), rExp, 2f..3.3f, 0.05f) { rExp = it }
    HintText(if (iSeg > 20.0) "More than 20 mA through one segment: too much for most microcontroller pins and for the LED. Use a larger resistor." else "Each segment is an LED: I = (5 V − 2 V) ÷ R. Every segment needs its own resistor, otherwise lit segments would dim each other when the count changes.")

    // -------- multiplexing
    var scan by remember { mutableStateOf(3f) }
    val steady = scan >= 30f
    Text("Multiplexing four digits with one set of segment lines", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    SchCanvas(620f / 160f) { s, clock ->
        val active = ((clock * scan * 4f).toInt()) % 4
        for (i in 0..3) {
            val on = steady || i == active
            val x = 90f + i * 110f
            drawRoundRect(Color(0xFF263238), Offset((x - 12f) * s, 10f * s), Size(94f * s, 130f * s), CornerRadius(8f * s))
            sevenSeg(s, x, 22f, 70f, 106f, seg7Codes[i + 1], if (steady) Color(0xFFEF4444).copy(alpha = 0.75f) else Color(0xFFEF4444), Color(0xFF3A4048), 11f)
            if (on && !steady) drawCircle(Live, 5f * s, Offset((x + 35f) * s, 148f * s))
            lbl("digit ${i + 1}", (x + 35f) * s, 158f * s, 9f * s, if (on) Live else ToolMuted)
        }
    }
    SchTiles("Wires needed" to "12 (not 32)", "Each digit is on" to "25 % of the time", "Peak current for equal brightness" to "${fxD((iSeg * 4).toFloat(), 0)} mA")
    SchSlider("Scan rate (full refreshes per second)", "${scan.roundToInt()} Hz", scan, 1f..120f, 1f) { scan = it }
    HintText(if (steady) "Above roughly 30–50 refreshes per second your eye cannot see the switching, so all four digits look steadily lit (persistence of vision). The sketch must keep refreshing them without long delays." else "At this slow rate you can see the digits take turns. Real displays scan far faster than the eye can follow. Each digit is only on one quarter of the time, so it needs about four times the peak current for the same brightness.")

    // -------- keypad scanning and LCD
    var pressed by remember { mutableStateOf(-1) }
    var registered by remember { mutableStateOf(false) }
    var scanRow by remember { mutableStateOf(0) }
    var lcd by remember { mutableStateOf("") }
    var lastKey by remember { mutableStateOf("-") }
    LaunchedEffect(Unit) { while (true) { delay(130); scanRow = (scanRow + 1) % 4 } }
    LaunchedEffect(scanRow, pressed) {
        if (pressed >= 0 && !registered && pressed / 4 == scanRow) {
            registered = true
            val ch = keypadChars[pressed / 4][pressed % 4]
            lastKey = ch.toString()
            if (lcd.length < 16) lcd += ch
        }
    }
    LaunchedEffect(pressed) { if (pressed >= 0) { delay(900); pressed = -1; registered = false } }
    Text("Keypad matrix scan and LCD output", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    Canvas(
        Modifier.fillMaxWidth().paper().aspectRatio(620f / 250f).pointerInput(Unit) {
            detectTapGestures { p ->
                val sc = size.width / 620f
                val x = p.x / sc; val y = p.y / sc
                if (x in 60f..260f && y in 40f..240f) {
                    val col = ((x - 60f) / 50f).toInt().coerceIn(0, 3)
                    val row = ((y - 40f) / 50f).toInt().coerceIn(0, 3)
                    if (pressed < 0) { pressed = row * 4 + col; registered = false }
                }
            }
        }
    ) {
        val s = size.width / 620f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        for (r in 0..3) for (c in 0..3) {
            val idx = r * 4 + c
            val isP = idx == pressed
            drawRoundRect(if (isP) Color(0xFFD7F5E6) else Color.White, o(60f + c * 50f + 3f, 40f + r * 50f + 3f), Size(44f * s, 44f * s), CornerRadius(8f * s))
            drawRoundRect(if (isP) ToolTeal else Color(0xFF9CA3AF), o(60f + c * 50f + 3f, 40f + r * 50f + 3f), Size(44f * s, 44f * s), CornerRadius(8f * s), style = Stroke(2f * s))
            lbl(keypadChars[r][c].toString(), (60f + c * 50f + 25f) * s, (40f + r * 50f + 32f) * s, 18f * s, ToolInk)
        }
        for (r in 0..3) {
            val driven = r == scanRow
            lbl("R${r + 1}", 40f * s, (40f + r * 50f + 29f) * s, 11f * s, if (driven) Live else ToolMuted)
            l(s, if (driven) Live else Grey, 46f, 40f + r * 50f + 25f, 60f, 40f + r * 50f + 25f, 4f)
        }
        for (c in 0..3) {
            val low = pressed >= 0 && pressed % 4 == c && pressed / 4 == scanRow
            lbl("C${c + 1}", (60f + c * 50f + 25f) * s, 32f * s, 11f * s, if (low) Red else ToolMuted)
            l(s, if (low) Red else Grey, 60f + c * 50f + 25f, 34f, 60f + c * 50f + 25f, 40f, 4f)
        }
        lbl("row driven LOW: R${scanRow + 1}", 160f * s, 22f * s, 11f * s, Live)
        // LCD 16 x 2
        drawRoundRect(Color(0xFF1E4A38), o(300f, 60f), Size(300f * s, 110f * s), CornerRadius(10f * s))
        val line1 = lcd.padEnd(16)
        val line2 = ("Key: $lastKey").padEnd(16)
        for (row in 0..1) for (col in 0 until 16) {
            val x = 308f + col * 18f
            val y = 72f + row * 46f
            drawRoundRect(Color(0xFF9EF3B5).copy(alpha = 0.10f), o(x, y), Size(16f * s, 38f * s), CornerRadius(2f * s))
            val ch = if (row == 0) line1[col] else line2[col]
            if (ch != ' ') lbl(ch.toString(), (x + 8f) * s, (y + 28f) * s, 24f * s, Color(0xFF9EF3B5))
        }
        lbl("16 × 2 character LCD", 450f * s, 190f * s, 11f * s, ToolMuted)
        lbl("tap a key", 160f * s, 244f * s, 10f * s, ToolMuted)
    }
    val rowSel = if (pressed >= 0) "row ${pressed / 4 + 1}, column ${pressed % 4 + 1}" else "none"
    SchTiles("Key detected" to if (pressed >= 0 && registered) lastKey else "-", "Pressed at" to rowSel, "Scanning" to "row ${scanRow + 1}")
    TextButton(onClick = { lcd = ""; lastKey = "-" }) { Text("Clear LCD") }
    HintText("The sketch drives one row LOW at a time and reads the four column lines. A pressed key connects its row to its column, so when its row is driven the column reads LOW: row + column identifies the key. 16 keys need only 8 pins. Column lines use pull-up resistors, and switches should be debounced.")
}
