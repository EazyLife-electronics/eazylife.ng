package ng.eazylife.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.pow

/* Native port of the calculators in stem-resistors-practical-circuits.html. */

private val e12 = listOf(10, 12, 15, 18, 22, 27, 33, 39, 47, 56, 68, 82)

private fun nearestE12(value: Double): Double {
    var best = 0.0
    var diff = Double.MAX_VALUE
    for (decade in -1..9) {
        for (base in e12) {
            val candidate = base * 10.0.pow(decade)
            val delta = abs(candidate - value)
            if (delta < diff || (delta == diff && candidate > best)) {
                diff = delta; best = candidate
            }
        }
    }
    return best
}

@Composable
fun PracticalResistorToolsScreen(padding: PaddingValues, onBack: () -> Unit) {
    ToolScaffold(
        padding = padding,
        title = "Practical Resistor Tools",
        subtitle = "Calculate LED series resistors, voltage dividers and resistor combinations.",
        backLabel = "Engineering Tools",
        onBack = onBack
    ) {
        LedResistorCard()
        VoltageDividerCard()
        CombineCard()
        HintText("Always check component datasheets and keep a safety margin on resistor power ratings. Calculated values are ideal estimates; measure real circuits with a multimeter.")
    }
}

@Composable
private fun LedResistorCard() {
    var supply by remember { mutableStateOf("5") }
    var forward by remember { mutableStateOf("2") }
    var current by remember { mutableStateOf("10") }
    val vs = supply.toDoubleOrNull()
    val vf = forward.toDoubleOrNull()
    val ma = current.toDoubleOrNull()

    ToolCard("LED series resistor", "Enter the supply voltage, LED forward voltage and desired current.") {
        NumberField("Supply voltage (V)", supply, { supply = it })
        NumberField("LED forward voltage (V)", forward, { forward = it })
        NumberField("Target LED current (mA)", current, { current = it })
        if (vs == null || vf == null || ma == null || vs < 0 || vf < 0 || ma <= 0) {
            HintText("Enter valid values. Supply and LED forward voltage cannot be negative; target current must be greater than zero.")
        } else if (vs <= vf) {
            HintText("Supply voltage must be greater than the LED forward voltage to leave voltage across the resistor.")
        } else {
            val i = ma / 1000
            val drop = vs - vf
            val r = drop / i
            val p = drop * i
            val standard = nearestE12(r)
            val actual = drop / standard
            val rating = when {
                p <= 0.0625 -> "0.125 W or higher"
                p <= 0.125 -> "0.25 W or higher"
                p <= 0.25 -> "0.5 W or higher"
                p <= 0.5 -> "1 W or higher"
                else -> "Select a higher-rated part"
            }
            ResultRow("Required resistance" to formatOhms(r), "Resistor power" to sig(p * 1000) + " mW")
            ResultRow("Suggested rating" to rating, "Nearest standard" to formatOhms(standard) + " (E12)")
            ResultRow("Actual current" to formatAmps(actual), "Voltage across R" to sig(drop) + " V")
            HintText("R = (Vs − Vf) ÷ I = (${sig(vs)} − ${sig(vf)}) ÷ ${sig(i)} = ${formatOhms(r)}. Resistor power ≈ ${sig(p)} W.")
            HintText("The E12 value is the nearest standard value, not a guarantee of the exact target current. Check the LED datasheet and resistor derating.")
        }
    }
}

@Composable
private fun VoltageDividerCard() {
    var vin by remember { mutableStateOf("5") }
    var r1 by remember { mutableStateOf("10000") }
    var r2 by remember { mutableStateOf("10000") }
    var load by remember { mutableStateOf("") }
    val v = vin.toDoubleOrNull()
    val a = r1.toDoubleOrNull()
    val b = r2.toDoubleOrNull()
    val hasLoad = load.isNotBlank()
    val l = load.toDoubleOrNull()

    ToolCard("Voltage divider", "Output is taken across the lower resistor R2. A connected load sits in parallel with R2.") {
        NumberField("Input voltage (V)", vin, { vin = it })
        NumberField("Upper resistor R1 (Ω)", r1, { r1 = it })
        NumberField("Lower resistor R2 (Ω)", r2, { r2 = it })
        NumberField("Load resistance (Ω), optional", load, { load = it }, placeholder = "Leave blank for no load")
        if (v == null || a == null || b == null || v < 0 || a <= 0 || b <= 0 || (hasLoad && (l == null || l <= 0))) {
            HintText("Enter a non-negative input voltage and positive resistor values. Leave load blank for an unloaded divider.")
        } else {
            val unloaded = v * b / (a + b)
            val divCurrent = v / (a + b)
            val effective = if (hasLoad && l != null) 1 / (1 / b + 1 / l) else b
            val loaded = v * effective / (a + effective)
            ResultRow("Unloaded output" to sig(unloaded) + " V", "Loaded output" to sig(loaded) + " V")
            ResultRow("Divider current" to formatAmps(divCurrent), "R2 ∥ load" to formatOhms(effective))
            HintText(
                if (!hasLoad) "Vout = Vin × R2 ÷ (R1 + R2) = ${sig(unloaded)} V. No external load specified."
                else "Effective lower resistor = R2 ∥ RL = ${formatOhms(effective)}. Loaded Vout = ${sig(loaded)} V; unloaded Vout = ${sig(unloaded)} V."
            )
        }
    }
}

@Composable
private fun CombineCard() {
    var r1 by remember { mutableStateOf("1000") }
    var r2 by remember { mutableStateOf("2200") }
    val a = r1.toDoubleOrNull()
    val b = r2.toDoubleOrNull()

    ToolCard("Series and parallel", "Combine two resistors to find the equivalent resistance.") {
        NumberField("R1 (Ω)", r1, { r1 = it })
        NumberField("R2 (Ω)", r2, { r2 = it })
        if (a == null || b == null || a <= 0 || b <= 0) {
            HintText("Enter two positive resistor values.")
        } else {
            ResultRow("Series (R1 + R2)" to formatOhms(a + b), "Parallel" to formatOhms(a * b / (a + b)))
            HintText("Parallel resistance is always lower than the smallest branch.")
        }
    }
}
