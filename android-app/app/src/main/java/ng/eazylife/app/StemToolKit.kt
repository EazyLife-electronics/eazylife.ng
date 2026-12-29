package ng.eazylife.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs

/*
 * Shared building blocks for the native STEM tools and simulations.
 * Every native tool/simulation screen should reuse these so the app looks consistent.
 */

internal val ToolInk = Color(0xFF1A2E2B)
internal val ToolMuted = Color(0xFF647873)
internal val ToolTeal = Color(0xFF007A6B)
internal val ToolPale = Color(0xFFE5F7F2)

/** Round to [digits] significant digits and drop trailing zeros (4700.0 -> "4700", 0.0300 -> "0.03"). */
internal fun sig(n: Double, digits: Int = 4): String {
    if (n.isNaN() || n.isInfinite()) return "—"
    return BigDecimal(n).round(MathContext(digits)).stripTrailingZeros().toPlainString()
}

internal fun formatOhms(v: Double): String {
    val a = abs(v)
    return when {
        a >= 1e9 -> sig(v / 1e9) + " GΩ"
        a >= 1e6 -> sig(v / 1e6) + " MΩ"
        a >= 1e3 -> sig(v / 1e3) + " kΩ"
        else -> sig(v) + " Ω"
    }
}

internal fun formatAmps(v: Double): String {
    val a = abs(v)
    return when {
        a >= 1 -> sig(v) + " A"
        a >= 0.001 -> sig(v * 1000) + " mA"
        else -> sig(v * 1e6) + " µA"
    }
}

@Composable
internal fun ToolScaffold(
    padding: PaddingValues,
    title: String,
    subtitle: String,
    backLabel: String,
    onBack: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null); Text(" $backLabel") }
        Text(title, color = Brand.ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
        Text(subtitle, color = Brand.muted, fontSize = 13.sp, lineHeight = 18.sp)
        content()
    }
}

@Composable
internal fun ToolCard(title: String, description: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = Brand.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (description != null) Text(description, color = Brand.muted, fontSize = 12.sp, lineHeight = 17.sp)
            content()
        }
    }
}

@Composable
internal fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(label) },
        placeholder = placeholder?.let { hint -> @Composable { Text(hint) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

@Composable
internal fun ResultTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Brand.pale, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = Brand.muted, fontSize = 10.sp)
        Text(value, color = Brand.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun ResultRow(a: Pair<String, String>, b: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ResultTile(a.first, a.second, Modifier.weight(1f))
        ResultTile(b.first, b.second, Modifier.weight(1f))
    }
}

@Composable
internal fun HintText(text: String) {
    Text(text, color = Brand.muted, fontSize = 12.sp, lineHeight = 17.sp)
}
