package ng.eazylife.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.abs

/* Native port of stem-resistor-colour-code.html (4-band and 5-band calculator + reverse lookup). */

private data class BandColour(
    val name: String,
    val color: Color,
    val digit: Int? = null,
    val multiplier: Double? = null,
    val tolerance: Double? = null
)

private val bandColours = listOf(
    BandColour("Black", Color(0xFF000000), 0, 1.0),
    BandColour("Brown", Color(0xFF8B4513), 1, 10.0, 1.0),
    BandColour("Red", Color(0xFFFF0000), 2, 100.0, 2.0),
    BandColour("Orange", Color(0xFFFF8800), 3, 1_000.0),
    BandColour("Yellow", Color(0xFFFFFF00), 4, 10_000.0),
    BandColour("Green", Color(0xFF008000), 5, 100_000.0, 0.5),
    BandColour("Blue", Color(0xFF0000FF), 6, 1_000_000.0, 0.25),
    BandColour("Violet", Color(0xFF800080), 7, 10_000_000.0, 0.1),
    BandColour("Grey", Color(0xFF808080), 8, 100_000_000.0, 0.05),
    BandColour("White", Color(0xFFFFFFFF), 9, 1_000_000_000.0),
    BandColour("Gold", Color(0xFFD4AF37), null, 0.1, 5.0),
    BandColour("Silver", Color(0xFFC0C0C0), null, 0.01, 10.0),
    BandColour("No band", Color.Transparent, null, null, 20.0)
)

private enum class BandKind { DIGIT, MULTIPLIER, TOLERANCE }

private val toleranceChoices = listOf(0.05, 0.1, 0.25, 0.5, 1.0, 2.0, 5.0, 10.0, 20.0)

private fun kindsFor(count: Int) =
    if (count == 4) listOf(BandKind.DIGIT, BandKind.DIGIT, BandKind.MULTIPLIER, BandKind.TOLERANCE)
    else listOf(BandKind.DIGIT, BandKind.DIGIT, BandKind.DIGIT, BandKind.MULTIPLIER, BandKind.TOLERANCE)

private fun labelsFor(count: Int) =
    if (count == 4) listOf("Band 1 · First digit", "Band 2 · Second digit", "Band 3 · Multiplier", "Band 4 · Tolerance")
    else listOf("Band 1 · First digit", "Band 2 · Second digit", "Band 3 · Third digit", "Band 4 · Multiplier", "Band 5 · Tolerance")

private fun meaningsFor(count: Int) =
    if (count == 4) listOf("first significant digit", "second significant digit", "multiplier", "tolerance")
    else listOf("first significant digit", "second significant digit", "third significant digit", "multiplier", "tolerance")

private fun defaultBands(count: Int) =
    if (count == 4) listOf("Brown", "Black", "Red", "Gold") else listOf("Brown", "Black", "Black", "Brown", "Brown")

private fun optionsFor(kind: BandKind, index: Int, count: Int): List<BandColour> {
    val list = when (kind) {
        BandKind.DIGIT -> bandColours.filter { it.digit != null }
        BandKind.MULTIPLIER -> bandColours.filter { it.multiplier != null }
        BandKind.TOLERANCE -> bandColours.filter { it.tolerance != null && (count == 4 || it.tolerance != 20.0) }
    }
    return if (index == 0) list.filter { it.name != "Black" } else list
}

private fun toleranceText(v: Double) = if (v == 20.0) "±20% (no band)" else "±${sig(v)}%"

private fun multiplierText(m: Double) = when {
    m >= 1e9 -> "×${sig(m / 1e9)} G"
    m >= 1e6 -> "×${sig(m / 1e6)} M"
    m >= 1e3 -> "×${sig(m / 1e3)} k"
    else -> "×${sig(m)}"
}

private data class ReverseResult(val names: List<String>, val value: Double, val error: Double)

private fun reverseLookup(target: Double, count: Int, tolerance: Double): ReverseResult? {
    val tolBand = bandColours.firstOrNull { it.tolerance == tolerance } ?: return null
    if (count == 5 && tolerance == 20.0) return null
    val digitCount = if (count == 4) 2 else 3
    val lo = if (digitCount == 2) 10 else 100
    val hi = if (digitCount == 2) 100 else 1000
    var bestDigits = lo
    var bestMult: BandColour? = null
    var bestErr = Double.MAX_VALUE
    for (m in bandColours.filter { it.multiplier != null }) {
        for (d in lo until hi) {
            val value = d * (m.multiplier ?: 1.0)
            val err = abs(value - target) / target
            if (err < bestErr) {
                bestErr = err; bestDigits = d; bestMult = m
            }
        }
    }
    val mult = bestMult ?: return null
    val digitNames = bestDigits.toString().map { ch -> bandColours.first { it.digit == ch.digitToInt() }.name }
    return ReverseResult(digitNames + mult.name + tolBand.name, bestDigits * (mult.multiplier ?: 1.0), bestErr)
}

@Composable
fun ResistorColourCodeScreen(padding: PaddingValues, onBack: () -> Unit) {
    var count by remember { mutableStateOf(4) }
    var bandNames by remember { mutableStateOf(defaultBands(4)) }
    var target by remember { mutableStateOf("4700") }
    var targetTolerance by remember { mutableStateOf(5.0) }
    var feedback by remember {
        mutableStateOf("Example: 4700 Ω can be represented as Yellow · Violet · Red · Gold in 4-band mode.")
    }

    val bands = bandNames.map { n -> bandColours.first { it.name == n } }
    val digitCount = if (count == 4) 2 else 3
    val digits = bands.take(digitCount).fold(0) { acc, c -> acc * 10 + (c.digit ?: 0) }
    val nominal = digits * (bands[digitCount].multiplier ?: 1.0)
    val tol = bands.last().tolerance ?: 0.0
    val minimum = nominal * (1 - tol / 100)
    val maximum = nominal * (1 + tol / 100)

    fun switchCount(n: Int) {
        count = n
        bandNames = defaultBands(n)
        targetTolerance = if (n == 4) 5.0 else 1.0
    }

    ToolScaffold(
        padding = padding,
        title = "Resistor Colour Code",
        subtitle = "Select the bands in the same order they appear on the resistor, starting from the end with the closer-spaced bands.",
        backLabel = "Engineering Tools",
        onBack = onBack
    ) {
        ToolCard("Select the colour bands") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = count == 4, onClick = { switchCount(4) }, label = { Text("4-band") })
                FilterChip(selected = count == 5, onClick = { switchCount(5) }, label = { Text("5-band") })
            }
            ResistorPreview(bands)
            val kinds = kindsFor(count)
            val labels = labelsFor(count)
            kinds.forEachIndexed { i, kind ->
                BandPicker(labels[i], bands[i], optionsFor(kind, i, count)) { name ->
                    bandNames = bandNames.toMutableList().also { it[i] = name }
                }
            }
            ResultTile("Calculated nominal resistance", formatOhms(nominal), Modifier.fillMaxWidth())
            ResultRow("Minimum" to formatOhms(minimum), "Maximum" to formatOhms(maximum))
            HintText("Tolerance: ${toleranceText(tol)} (${bands.last().name.lowercase()})")
            TextButton(onClick = { bandNames = defaultBands(count) }) { Text("Reset bands") }
        }

        ToolCard("Find bands from a resistance value", "Enter a value in ohms. The tool finds the closest representation for the selected band count.") {
            NumberField("Resistance value (Ω)", target, { target = it })
            Text("Tolerance", color = Brand.muted, fontSize = 11.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                toleranceChoices.forEach { v ->
                    FilterChip(
                        selected = targetTolerance == v,
                        onClick = { targetTolerance = v },
                        enabled = !(count == 5 && v == 20.0),
                        label = { Text("±${sig(v)}%", fontSize = 11.sp) }
                    )
                }
            }
            Button(onClick = {
                val t = target.toDoubleOrNull()
                if (t == null || t <= 0) {
                    feedback = "Enter a resistance greater than zero ohms."
                } else {
                    val res = reverseLookup(t, count, targetTolerance)
                    if (res == null) {
                        feedback = "That tolerance is not available for this band count. Choose a supported tolerance."
                    } else {
                        bandNames = res.names
                        val exact = res.error < 1e-7
                        feedback = (if (exact) "Exact colour-code match: " else "Closest standard colour-code match: ") +
                            res.names.joinToString(" · ") + " = " + formatOhms(res.value) + " " + toleranceText(targetTolerance) +
                            (if (exact) "." else ". Difference from requested value: " + String.format(Locale.US, "%.3f", res.error * 100) + "%.")
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Find colour bands") }
            HintText(feedback)
        }

        ToolCard("How to read the bands") {
            meaningsFor(count).forEachIndexed { i, m ->
                Text("Band ${i + 1}: $m.", color = Brand.ink, fontSize = 13.sp)
            }
            ResultTile("Resistance", "significant digits × multiplier", Modifier.fillMaxWidth())
            HintText("The tolerance band describes the allowed range around the nominal value.")
            Text("Worked examples", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            HintText("Brown · Black · Red · Gold → 10 × 100 = 1,000 Ω ±5%")
            HintText("Red · Violet · Black · Blue · Brown → 270 × 1,000,000 = 270 MΩ ±1%")
            HintText("Start reading from the end where the bands are grouped closer together. The tolerance band is usually separated slightly from the others.")
        }

        ToolCard("Colour code quick guide") {
            Row(Modifier.fillMaxWidth()) {
                listOf("Colour" to 1.5f, "Digit" to 0.7f, "Multiplier" to 1.1f, "Tolerance" to 1f).forEach { (t, w) ->
                    Text(t, color = Brand.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(w))
                }
            }
            bandColours.filter { it.name != "No band" }.forEach { c ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1.5f), verticalAlignment = Alignment.CenterVertically) {
                        Swatch(c)
                        Spacer(Modifier.width(8.dp))
                        Text(c.name, color = Brand.ink, fontSize = 12.sp)
                    }
                    Text(c.digit?.toString() ?: "—", color = Brand.ink, fontSize = 12.sp, modifier = Modifier.weight(0.7f))
                    Text(c.multiplier?.let { multiplierText(it) } ?: "—", color = Brand.ink, fontSize = 12.sp, modifier = Modifier.weight(1.1f))
                    Text(c.tolerance?.let { "±${sig(it)}%" } ?: "—", color = Brand.ink, fontSize = 12.sp, modifier = Modifier.weight(1f))
                }
            }
            HintText("A missing tolerance band is commonly interpreted as ±20% on a 4-band resistor. Real markings can be faded or non-standard; when accuracy matters, measure with a digital multimeter.")
        }
    }
}

@Composable
private fun Swatch(c: BandColour) {
    Box(
        Modifier
            .size(18.dp)
            .background(c.color, CircleShape)
            .border(1.dp, Color(0xFFB8C4C1), CircleShape)
    )
}

@Composable
private fun ResistorPreview(bands: List<BandColour>) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(Modifier.width(30.dp).height(4.dp).background(Color(0xFF9AA5A3)))
        Row(
            Modifier
                .width(220.dp)
                .height(62.dp)
                .background(Color(0xFFE8D3A9), RoundedCornerShape(18.dp))
                .padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bands.forEach { c ->
                Box(Modifier.width(12.dp).fillMaxHeight().background(c.color))
            }
        }
        Box(Modifier.width(30.dp).height(4.dp).background(Color(0xFF9AA5A3)))
    }
}

@Composable
private fun BandPicker(label: String, selected: BandColour, options: List<BandColour>, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Brand.muted, fontSize = 11.sp)
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Swatch(selected)
                Spacer(Modifier.width(10.dp))
                Text(selected.name, color = Brand.ink, modifier = Modifier.weight(1f))
                Icon(Icons.Default.KeyboardArrowDown, null, tint = Brand.muted)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { c ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Swatch(c)
                                Spacer(Modifier.width(10.dp))
                                Text(c.name)
                            }
                        },
                        onClick = { open = false; onSelect(c.name) }
                    )
                }
            }
        }
    }
}
