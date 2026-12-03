package ng.eazylife.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private data class TrackedOrder(
    val code: String,
    val status: String,
    val customerName: String,
    val address: String,
    val total: Double,
    val items: List<String>,
    val cancelReason: String,
    val cancelNote: String,
    val deliveryId: String
)

private data class TrackedDelivery(
    val status: String,
    val riderName: String,
    val deliveryType: String,
    val checkpoint: String
)

private fun moneyNaira(value: Double): String =
    "₦" + NumberFormat.getNumberInstance(Locale("en", "NG")).format(value)

@Composable
private fun TrackingOrderSkeleton() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Spacer(Modifier.fillMaxWidth(0.42f).height(18.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)))
            Spacer(Modifier.fillMaxWidth(0.28f).height(12.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)))
            Spacer(Modifier.fillMaxWidth().height(12.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)))
            Spacer(Modifier.fillMaxWidth(0.68f).height(12.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)))
        }
    }
}

@Composable
private fun TrackingSavedOrdersSkeleton() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        repeat(2) { TrackingOrderSkeleton() }
    }
}

@Composable
fun TrackingScreen(padding: androidx.compose.foundation.layout.PaddingValues) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var phoneConfirmation by rememberSaveable { mutableStateOf("") }
    var order by remember { mutableStateOf<TrackedOrder?>(null) }
    var delivery by remember { mutableStateOf<TrackedDelivery?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var searched by rememberSaveable { mutableStateOf(false) }
    var savedOrders by remember { mutableStateOf<List<TrackedOrder>>(emptyList()) }
    var loadingSaved by remember { mutableStateOf(false) }

    suspend fun lookupOrder(requestedCode: String = code, fromDevice: Boolean = false) {
        val normalized = requestedCode.trim().uppercase()
        if (normalized.isBlank()) {
            error = "Enter your tracking code."
            return
        }
        if (!fromDevice && phoneConfirmation.filter { it.isDigit() }.length != 6) {
            error = "Enter the last 6 digits of the phone number used for this order."
            return
        }
        loading = true
        error = null
        searched = true
        order = null
        delivery = null
        try {
            FirebaseClient.initialize(context.applicationContext)
            val db = FirebaseClient.firestore()
            val snapshot = db.collection("orders").document(normalized).get().await()
            if (!snapshot.exists()) {
                error = "We couldn't verify this tracking request. Check the code and phone digits, then try again."
            } else if (!fromDevice) {
                val enteredDigits = phoneConfirmation.filter { it.isDigit() }.takeLast(6)
                val storedDigits = snapshot.get("phone")?.toString().orEmpty().filter { it.isDigit() }.takeLast(6)
                if (enteredDigits.length != 6 || storedDigits.length != 6 || enteredDigits != storedDigits) {
                    error = "We couldn't verify this tracking request. Check the code and phone digits, then try again."
                } else {
                    // Manual tracking must not add someone else's order to this device's saved list.
                    order = snapshot.toTrackedOrder()
                    val deliveryId = snapshot.getString("deliveryId")
                    if (!deliveryId.isNullOrBlank() && snapshot.getString("status") != "cancelled") {
                        val deliverySnapshot = db.collection("deliveries").document(deliveryId).get().await()
                        if (deliverySnapshot.exists()) delivery = deliverySnapshot.toTrackedDelivery()
                    }
                }
            } else {
                order = snapshot.toTrackedOrder()
                val deliveryId = snapshot.getString("deliveryId")
                if (!deliveryId.isNullOrBlank() && snapshot.getString("status") != "cancelled") {
                    val deliverySnapshot = db.collection("deliveries").document(deliveryId).get().await()
                    if (deliverySnapshot.exists()) delivery = deliverySnapshot.toTrackedDelivery()
                }
            }
        } catch (e: Exception) {
            error = e.localizedMessage ?: "We couldn't retrieve this order. Please try again."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        loadingSaved = true
        try {
            FirebaseClient.initialize(context.applicationContext)
            val db = FirebaseClient.firestore()
            savedOrders = GuestOrderStore.getAll(context.applicationContext).mapNotNull { savedCode ->
                try {
                    val savedSnapshot = db.collection("orders").document(savedCode).get().await()
                    if (savedSnapshot.exists()) savedSnapshot.toTrackedOrder() else null
                } catch (_: Exception) { null }
            }
        } finally { loadingSaved = false }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(18.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Track your order", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Text("Enter the tracking code from your order confirmation. No account is required.")
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' }.take(16) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Tracking code") },
            placeholder = { Text("EZ-XXXXXXXXXX") }
        )
        OutlinedTextField(
            value = phoneConfirmation,
            onValueChange = { phoneConfirmation = it.filter { ch -> ch.isDigit() }.take(6) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Last 6 digits of order phone number") },
            placeholder = { Text("123456") }
        )
        Text("Manual lookups require phone confirmation. Orders saved on this device open directly.", style = MaterialTheme.typography.bodySmall)
        Button(onClick = { scope.launch { lookupOrder() } }, enabled = !loading && code.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(if (loading) "Looking up…" else "Track order")
        }
        if (loading) TrackingOrderSkeleton()
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Text("Your orders on this device", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (loadingSaved) TrackingSavedOrdersSkeleton()
        else if (savedOrders.isEmpty()) Text("Orders placed on this device will appear here automatically.")
        else savedOrders.forEach { saved ->
            Card(modifier = Modifier.fillMaxWidth().clickable { code = saved.code; scope.launch { lookupOrder(saved.code, true) } }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(saved.code, fontWeight = FontWeight.ExtraBold)
                        Text(statusLabel(saved.status), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Text(saved.items.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                    Text(moneyNaira(saved.total), fontWeight = FontWeight.Bold)
                }
            }
        }
        order?.let { result ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(result.code, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("Order status", fontWeight = FontWeight.Bold)
                    Text(statusLabel(result.status), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    if (result.status.equals("cancelled", true)) {
                        Text("This order was cancelled.")
                        val reason = when (result.cancelReason) {
                            "out_of_stock" -> "Out of stock"
                            "payment_failed" -> "Payment could not be confirmed"
                            "other" -> result.cancelNote
                            else -> ""
                        }
                        if (reason.isNotBlank()) Text(reason)
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (listOf("confirmed", "shipped", "delivered").contains(result.status.lowercase())) "Order confirmed" else "Awaiting admin review")
                            Text(if (result.status == "delivered") "Delivered" else " ")
                        }
                    }
                    Text("Items", fontWeight = FontWeight.Bold)
                    result.items.forEach { Text("• $it") }
                    Text("Delivery address: ${result.address.ifBlank { "Not provided" }}")
                    Text("Order total: ${moneyNaira(result.total)}", fontWeight = FontWeight.ExtraBold)
                    delivery?.let { d ->
                        Spacer(Modifier.height(4.dp))
                        Text("Delivery progress", fontWeight = FontWeight.Bold)
                        Text(statusLabel(d.status))
                        if (d.riderName.isNotBlank()) Text("Rider: ${d.riderName}")
                        if (d.deliveryType.isNotBlank()) Text("Delivery type: ${d.deliveryType}")
                        if (d.checkpoint.isNotBlank()) Text("Last seen: ${d.checkpoint}")
                    }
                }
            }
        }
    }
}

private fun DocumentSnapshot.toTrackedOrder(): TrackedOrder {
    val itemLines = (get("items") as? List<*>)?.mapNotNull { raw ->
        val item = raw as? Map<*, *> ?: return@mapNotNull null
        val name = item["name"]?.toString().orEmpty()
        val variant = item["variant"]?.toString().orEmpty()
        val quantity = (item["quantity"] as? Number)?.toInt() ?: 0
        if (name.isBlank()) null else "${name}${if (variant.isNotBlank()) " ($variant)" else ""} × $quantity"
    } ?: emptyList()
    return TrackedOrder(
        code = getString("trackingCode") ?: id,
        status = getString("status") ?: "new",
        customerName = getString("customerName").orEmpty(),
        address = getString("address").orEmpty(),
        total = (get("total") as? Number)?.toDouble() ?: 0.0,
        items = itemLines,
        cancelReason = getString("cancelReason").orEmpty(),
        cancelNote = getString("cancelCustomerNote").orEmpty(),
        deliveryId = getString("deliveryId").orEmpty()
    )
}

private fun DocumentSnapshot.toTrackedDelivery() = TrackedDelivery(
    status = getString("status").orEmpty(),
    riderName = getString("assignedToName").orEmpty(),
    deliveryType = getString("deliveryType").orEmpty(),
    checkpoint = getString("lastCheckpointName").orEmpty()
)

private fun statusLabel(status: String): String = when (status.lowercase()) {
    "new" -> "Order placed"
    "confirmed" -> "Confirmed"
    "shipped" -> "Shipped"
    "delivered" -> "Delivered"
    "cancelled" -> "Cancelled"
    "assigned" -> "Preparing"
    "picked_up" -> "Picked up"
    "in_transit" -> "On the way"
    "checkpoint" -> "On the way"
    "failed" -> "Delivery attempt unsuccessful"
    "returned" -> "Returned"
    else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
}
