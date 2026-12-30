package ng.eazylife.app

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import coil.compose.AsyncImage
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.text.NumberFormat
import java.util.Locale

private data class ShopVariant(
    val id: String,
    val price: Double,
    val promoPrice: Double,
    val label: String,
    val image: String,
    val images: List<String> = emptyList(),
    val spinUrl: String = "",
    val modelUrl: String = "",
    val deliveryFee: Double?,
    val deliveryRoute: String
) {
    val sellingPrice: Double get() = if (promoPrice > 0) promoPrice else price
}

private data class ShopProduct(
    val id: String,
    val name: String,
    val category: String,
    val brand: String,
    val description: String,
    val image: String,
    val images: List<String> = emptyList(),
    val variants: List<ShopVariant>
) {
    val startingPrice: Double get() = variants.map { it.sellingPrice }.filter { it > 0 }.minOrNull() ?: 0.0
}

private data class ShopCartLine(
    val product: ShopProduct,
    val variant: ShopVariant,
    val quantity: Int
) {
    val key: String get() = "${product.id}::${variant.id}"
    val lineTotal: Double get() = variant.sellingPrice * quantity
}

// Shared across tab changes: ShopScreen is removed from composition when another tab opens.
object GuestOrderStore {
    private const val PREFS = "eazylife_guest_orders"
    private const val KEY = "tracking_codes_v1"
    fun add(context: Context, code: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val codes = try {
            val json = JSONArray(prefs.getString(KEY, "[]") ?: "[]")
            (0 until json.length()).mapNotNull { json.optString(it).takeIf { v -> v.isNotBlank() } }.toMutableList()
        } catch (_: Exception) { mutableListOf() }
        codes.remove(code.uppercase())
        codes.add(0, code.uppercase())
        val saved = JSONArray()
        codes.take(50).forEach { saved.put(it) }
        prefs.edit().putString(KEY, saved.toString()).apply()
    }
    fun getAll(context: Context): List<String> = try {
        val json = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]")
        (0 until json.length()).mapNotNull { json.optString(it).takeIf { v -> v.isNotBlank() } }
    } catch (_: Exception) { emptyList() }
}

private object ShopDataCache {
    data class Snapshot(
        val products: List<ShopProduct>,
        val deliveryFeePerItem: Double,
        val deliveryDiscountRate: Double,
        val savedAt: Long
    )
    @Volatile var snapshot: Snapshot? = null
    const val FRESH_FOR_MS = 120_000L
}

private object ShopCartStore {
    private const val PREFS = "eazylife_guest_shop"
    private const val CART_KEY = "cart_v1"
    private var restored = false
    val lines = mutableStateListOf<ShopCartLine>()

    @Synchronized
    fun restore(context: Context) {
        if (restored) return
        restored = true
        try {
            val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(CART_KEY, null)
                ?: return
            val saved = JSONArray(raw)
            for (i in 0 until saved.length()) {
                val row = saved.optJSONObject(i) ?: continue
                val productJson = row.optJSONObject("product") ?: continue
                val variantJson = row.optJSONObject("variant") ?: continue
                val product = ShopProduct(
                    id = productJson.optString("id"),
                    name = productJson.optString("name"),
                    category = productJson.optString("category"),
                    brand = productJson.optString("brand"),
                    description = productJson.optString("description"),
                    image = productJson.optString("image"),
                    variants = emptyList()
                )
                val fee = if (variantJson.isNull("deliveryFee")) null else variantJson.optDouble("deliveryFee")
                val variant = ShopVariant(
                    id = variantJson.optString("id"),
                    price = variantJson.optDouble("price"),
                    promoPrice = variantJson.optDouble("promoPrice"),
                    label = variantJson.optString("label"),
                    image = variantJson.optString("image"),
                    deliveryFee = fee,
                    deliveryRoute = variantJson.optString("deliveryRoute", "general")
                )
                val quantity = row.optInt("quantity", 1).coerceAtLeast(1)
                if (product.id.isNotBlank() && variant.id.isNotBlank()) {
                    lines.add(ShopCartLine(product, variant, quantity))
                }
            }
        } catch (_: Exception) {
            // Ignore an unreadable old cart rather than preventing the shop from opening.
            lines.clear()
        }
    }

    fun save(context: Context) {
        val saved = JSONArray()
        lines.forEach { line ->
            val product = JSONObject().apply {
                put("id", line.product.id)
                put("name", line.product.name)
                put("category", line.product.category)
                put("brand", line.product.brand)
                put("description", line.product.description)
                put("image", line.product.image)
            }
            val variant = JSONObject().apply {
                put("id", line.variant.id)
                put("price", line.variant.price)
                put("promoPrice", line.variant.promoPrice)
                put("label", line.variant.label)
                put("image", line.variant.image)
                put("deliveryFee", line.variant.deliveryFee ?: JSONObject.NULL)
                put("deliveryRoute", line.variant.deliveryRoute)
            }
            saved.put(JSONObject().apply {
                put("product", product)
                put("variant", variant)
                put("quantity", line.quantity)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(CART_KEY, saved.toString()).apply()
    }

    fun clear(context: Context) {
        lines.clear()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(CART_KEY).apply()
    }
}

private fun DocumentSnapshot.toShopProduct(): ShopProduct {
    val rawVariants = get("variants") as? List<*> ?: emptyList<Any>()
    val variants = rawVariants.mapIndexedNotNull { index, raw ->
        val map = raw as? Map<*, *> ?: return@mapIndexedNotNull null
        val processor = map["processor"]?.toString().orEmpty()
        val ram = map["ram"]?.toString().orEmpty()
        val rom = map["rom"]?.toString().orEmpty()
        val color = map["color"]?.toString().orEmpty()
        val label = listOf(processor, ram, rom, color).filter { it.isNotBlank() }.joinToString(" / ")
            .ifBlank { "Option ${index + 1}" }
        ShopVariant(
            id = map["id"]?.toString().orEmpty(),
            price = (map["price"] as? Number)?.toDouble() ?: 0.0,
            promoPrice = (map["promoPrice"] as? Number)?.toDouble() ?: 0.0,
            label = label,
            image = map["image"]?.toString().orEmpty(),
            images = ((map["images"] as? List<*>)?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) } ?: emptyList()).distinct(),
            spinUrl = map["spinUrl"]?.toString().orEmpty(),
            modelUrl = map["modelUrl"]?.toString().orEmpty(),
            deliveryFee = (map["deliveryFee"] as? Number)?.toDouble(),
            deliveryRoute = map["deliveryRoute"]?.toString()?.takeIf { it == "separate" } ?: "general"
        )
    }
    return ShopProduct(
        id = id,
        name = getString("name").orEmpty(),
        category = getString("category").orEmpty(),
        brand = getString("brand").orEmpty(),
        description = getString("description").orEmpty(),
        image = variants.firstOrNull { it.image.isNotBlank() }?.image.orEmpty(),
        images = (variants.firstOrNull { it.images.isNotEmpty() }?.let { listOf(it.image) + it.images } ?: variants.map { it.image }).filter { it.isNotBlank() }.distinct(),
        variants = variants
    )
}

private fun naira(value: Double): String =
    "₦" + NumberFormat.getNumberInstance(Locale("en", "NG")).format(value)

private fun makeTrackingCode(): String {
    val alphabet = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    val random = SecureRandom()
    return "EZ-" + (1..10).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
}

private fun cascadingDeliveryFee(fees: List<Double>, rate: Double): Double {
    if (fees.isEmpty()) return 0.0
    var total = fees.first()
    fees.drop(1).forEach { fee -> total = (total + fee) * (1.0 - rate) }
    return kotlin.math.round(total)
}

@Composable
private fun ShopSkeletonList() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        repeat(4) {
            Column(
                modifier = Modifier.fillMaxWidth().background(Brand.surface, RoundedCornerShape(16.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(Modifier.fillMaxWidth().height(142.dp).background(Brand.skeleton, RoundedCornerShape(12.dp)))
                Box(Modifier.fillMaxWidth(0.42f).height(11.dp).background(Brand.skeleton, RoundedCornerShape(8.dp)))
                Box(Modifier.fillMaxWidth(0.76f).height(17.dp).background(Brand.skeleton, RoundedCornerShape(8.dp)))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).height(13.dp).background(Brand.skeleton, RoundedCornerShape(8.dp)))
                    Box(Modifier.weight(0.55f).height(13.dp).background(Brand.skeleton, RoundedCornerShape(8.dp)))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(padding: PaddingValues) {
    var products by remember { mutableStateOf(ShopDataCache.snapshot?.products ?: emptyList()) }
    var search by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var selectedProduct by remember { mutableStateOf<ShopProduct?>(null) }
    var showCart by rememberSaveable { mutableStateOf(false) }
    var loading by remember { mutableStateOf(ShopDataCache.snapshot == null) }
    var placingOrder by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var orderError by remember { mutableStateOf<String?>(null) }
    var trackingSent by remember { mutableStateOf<String?>(null) }
    var sort by rememberSaveable { mutableStateOf("Name") }
    val clipboard = LocalClipboardManager.current
    var customerName by rememberSaveable { mutableStateOf("") }
    var customerPhone by rememberSaveable { mutableStateOf("") }
    var customerAddress by rememberSaveable { mutableStateOf("") }
    var deliveryFeePerItem by remember { mutableStateOf(ShopDataCache.snapshot?.deliveryFeePerItem ?: 750.0) }
    var deliveryDiscountRate by remember { mutableStateOf(ShopDataCache.snapshot?.deliveryDiscountRate ?: 0.10) }
    val cart = ShopCartStore.lines
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {
        ShopCartStore.restore(context.applicationContext)
    }

    LaunchedEffect(reload) {
        val cached = ShopDataCache.snapshot
        if (cached != null) {
            products = cached.products
            deliveryFeePerItem = cached.deliveryFeePerItem
            deliveryDiscountRate = cached.deliveryDiscountRate
        }
        val cacheIsFresh = cached != null &&
            System.currentTimeMillis() - cached.savedAt < ShopDataCache.FRESH_FOR_MS
        if (cacheIsFresh && reload == 0) {
            loading = false
            error = null
            return@LaunchedEffect
        }
        // Keep the last usable catalogue visible during refresh; show loading only on first load.
        loading = products.isEmpty()
        error = null
        try {
            FirebaseClient.initialize(context.applicationContext)
            val db = FirebaseClient.firestore()
            val snapshot = db.collection("products").get().await()
            val freshProducts = snapshot.documents.map { it.toShopProduct() }.sortedBy { it.name.lowercase() }
            val settings = db.collection("settings").document("site").get().await()
            val freshFee = (settings.get("deliveryFeePerItem") as? Number)?.toDouble() ?: 750.0
            val freshDiscount = ((settings.get("deliveryDiscountPercent") as? Number)?.toDouble() ?: 10.0) / 100.0
            if (freshProducts != products) products = freshProducts
            if (freshFee != deliveryFeePerItem) deliveryFeePerItem = freshFee
            if (freshDiscount != deliveryDiscountRate) deliveryDiscountRate = freshDiscount
            // Bring saved cart lines up to today's prices.
            cart.indices.forEach { i ->
                val line = cart[i]
                val product = freshProducts.firstOrNull { it.id == line.product.id }
                val variant = product?.variants?.firstOrNull { it.id == line.variant.id }
                if (product != null && variant != null) cart[i] = ShopCartLine(product, variant, line.quantity)
            }
            ShopCartStore.save(context.applicationContext)
            ShopDataCache.snapshot = ShopDataCache.Snapshot(
                freshProducts, freshFee, freshDiscount, System.currentTimeMillis()
            )
        } catch (e: Exception) {
            error = e.localizedMessage ?: "Unable to refresh the catalogue."
        } finally {
            loading = false
        }
    }

    val categories = listOf("All") + products.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val filtered = products.filter { product ->
        val term = search.trim().lowercase()
        (selectedCategory == "All" || product.category == selectedCategory) &&
            (term.isBlank() || product.name.lowercase().contains(term) ||
                product.brand.lowercase().contains(term) || product.category.lowercase().contains(term) ||
                product.description.lowercase().contains(term))
    }.let { list ->
        // Products without a price go last when sorting by price.
        when (sort) {
            "Price: low" -> list.sortedBy { if (it.startingPrice > 0) it.startingPrice else Double.MAX_VALUE }
            "Price: high" -> list.sortedByDescending { it.startingPrice }
            else -> list
        }
    }
    val subtotal = cart.sumOf { it.lineTotal }
    val generalFees = mutableListOf<Double>()
    val separateFees = mutableMapOf<String, MutableList<Double>>()
    cart.forEach { line ->
        repeat(line.quantity) {
            val fee = line.variant.deliveryFee ?: deliveryFeePerItem
            if (line.variant.deliveryFee == null || line.variant.deliveryRoute != "separate") {
                generalFees.add(fee)
            } else {
                separateFees.getOrPut(line.key) { mutableListOf() }.add(fee)
            }
        }
    }
    val deliveryFee = cascadingDeliveryFee(generalFees, deliveryDiscountRate) +
        separateFees.values.sumOf { cascadingDeliveryFee(it, deliveryDiscountRate) }
    val total = subtotal + deliveryFee

    fun changeQuantity(product: ShopProduct, variant: ShopVariant, delta: Int) {
        val index = cart.indexOfFirst { it.product.id == product.id && it.variant.id == variant.id }
        if (index < 0) {
            if (delta > 0) cart.add(ShopCartLine(product, variant, delta))
        } else {
            val quantity = cart[index].quantity + delta
            if (quantity > 0) cart[index] = cart[index].copy(quantity = quantity) else cart.removeAt(index)
        }
        ShopCartStore.save(context.applicationContext)
    }

    BackHandler(enabled = showCart) { if (!placingOrder) showCart = false }

    if (showCart) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Your order request", Modifier.weight(1f), color = Brand.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    TextButton(enabled = !placingOrder, onClick = { showCart = false }) { Text("Back to shop") }
                }
            }
            if (cart.isEmpty()) {
                item { Text("Your request list is empty. Choose products from the shop to add them.", color = Brand.muted) }
            } else {
                items(cart, key = { it.key }) { line ->
                    Card(colors = CardDefaults.cardColors(containerColor = Brand.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(line.product.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(line.variant.label, color = Brand.muted, fontSize = 12.sp)
                                Text(naira(line.lineTotal), color = Brand.teal, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            QuantityStepper(line.quantity, !placingOrder) { changeQuantity(line.product, line.variant, it) }
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Subtotal: ${naira(subtotal)}", fontSize = 13.sp)
                        Text("Estimated delivery: ${naira(deliveryFee)}", fontSize = 13.sp)
                        Text("Estimated total: ${naira(total)}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        OutlinedTextField(customerName, { customerName = it }, Modifier.fillMaxWidth(), enabled = !placingOrder, label = { Text("Full name") }, singleLine = true)
                        OutlinedTextField(customerPhone, { customerPhone = it }, Modifier.fillMaxWidth(), enabled = !placingOrder, label = { Text("Phone number") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                        OutlinedTextField(customerAddress, { customerAddress = it }, Modifier.fillMaxWidth(), enabled = !placingOrder, label = { Text("Delivery address") }, minLines = 2)
                        Text("Submitting sends a request to EazyLife for admin review. It does not reserve stock or confirm fulfilment.", fontSize = 12.sp, color = Brand.muted)
                        orderError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !placingOrder,
                            onClick = {
                                if (customerName.isBlank() || customerPhone.trim().length < 6 || customerAddress.isBlank()) {
                                    orderError = "Please enter your name, phone number and delivery address."
                                } else {
                                    orderError = null
                                    placingOrder = true
                                }
                            }
                        ) { Text(if (placingOrder) "Submitting…" else "Submit request") }
                    }
                }
            }
        }
    } else Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text("EazyLife Shop", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, color = Brand.ink)
                Text("Browse components, tools and electronics. No account required.", color = Brand.muted, fontSize = 13.sp)
            }
            Button(onClick = { showCart = true }) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null)
                Text(" ${cart.sumOf { it.quantity }}")
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search products, brands or categories") }
        )
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Sort", color = Brand.muted, fontSize = 12.sp)
            listOf("Name", "Price: low", "Price: high").forEach { option ->
                FilterChip(selected = sort == option, onClick = { sort = option }, label = { Text(option, fontSize = 12.sp) })
            }
        }
        if (error != null && products.isNotEmpty()) {
            TextButton(onClick = { reload++ }) { Text("Showing saved products. Tap to refresh.") }
        }
        when {
            loading -> ShopSkeletonList()
            error != null && products.isEmpty() -> Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("We couldn't load the shop", fontWeight = FontWeight.Bold)
                Text(error.orEmpty(), color = Brand.muted, fontSize = 12.sp)
                Button(onClick = { reload++ }) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Text(" Try again")
                }
            }
            filtered.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (products.isEmpty()) "No products are published yet." else "No matching products found.")
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { product ->
                    ShopProductCard(
                        product = product,
                        quantityInCart = cart.filter { it.product.id == product.id }.sumOf { it.quantity },
                        onClick = { selectedProduct = product }
                    )
                }
            }
        }
    }

    selectedProduct?.let { product ->
        ModalBottomSheet(onDismissRequest = { selectedProduct = null }, containerColor = Brand.surface) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (product.images.isNotEmpty()) {
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(product.images) { imageUrl ->
                            AsyncImage(model = imageUrl, contentDescription = product.name, modifier = Modifier.width(260.dp).height(200.dp).clip(RoundedCornerShape(14.dp)))
                        }
                    }
                } else if (product.image.isNotBlank()) {
                    AsyncImage(model = product.image, contentDescription = product.name, modifier = Modifier.fillMaxWidth().height(200.dp))
                }
                Text(product.name, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                Text(listOf(product.brand, product.category).filter { it.isNotBlank() }.joinToString(" • "), color = Brand.teal, fontSize = 12.sp)
                if (product.description.isNotBlank()) Text(product.description, fontSize = 14.sp)
                product.variants.forEach { variant ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(variant.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(if (variant.sellingPrice > 0) naira(variant.sellingPrice) else "Contact for price", color = Brand.teal, fontWeight = FontWeight.Bold)
                        }
                        val quantity = cart.firstOrNull { it.product.id == product.id && it.variant.id == variant.id }?.quantity ?: 0
                        if (variant.spinUrl.isNotBlank() || variant.modelUrl.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (variant.spinUrl.isNotBlank()) TextButton(onClick = {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://eazylife.ng/product-media.html?spin=" + Uri.encode(variant.spinUrl))))
                                }) { Text("360°") }
                                if (variant.modelUrl.isNotBlank()) TextButton(onClick = {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://eazylife.ng/product-media.html?model=" + Uri.encode(variant.modelUrl))))
                                }) { Text("3D model") }
                            }
                        }
                        when {
                            variant.sellingPrice <= 0 -> TextButton(onClick = {
                                val message = "Hello EazyLife, what is the price of ${product.name} (${variant.label})?"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/2347051548082?text=" + Uri.encode(message))))
                            }) { Text("Ask price") }
                            quantity == 0 -> Button(onClick = { changeQuantity(product, variant, 1) }) { Text("Add") }
                            else -> QuantityStepper(quantity, true) { changeQuantity(product, variant, it) }
                        }
                    }
                }
                if (cart.isNotEmpty()) {
                    Button(modifier = Modifier.fillMaxWidth(), onClick = { selectedProduct = null; showCart = true }) {
                        Text("View request (${cart.sumOf { it.quantity }})")
                    }
                }
            }
        }
    }

    trackingSent?.let { code ->
        AlertDialog(
            onDismissRequest = { trackingSent = null },
            title = { Text("Request submitted") },
            text = { Text("Your tracking code is $code. It is also saved for the Track tab.") },
            confirmButton = { TextButton(onClick = { trackingSent = null }) { Text("Done") } },
            dismissButton = { TextButton(onClick = { clipboard.setText(AnnotatedString(code)) }) { Text("Copy code") } }
        )
    }

    LaunchedEffect(placingOrder) {
        if (!placingOrder) return@LaunchedEffect
        try {
            val trackingCode = makeTrackingCode()
            val items = cart.map { line ->
                mapOf(
                    "productId" to line.product.id,
                    "variantId" to line.variant.id,
                    "name" to line.product.name,
                    "variant" to line.variant.label,
                    "upgrades" to emptyList<String>(),
                    "price" to line.variant.sellingPrice,
                    "quantity" to line.quantity
                )
            }
            FirebaseClient.firestore().collection("orders").document(trackingCode).set(
                mapOf(
                    "items" to items,
                    "customerName" to customerName.trim(),
                    "phone" to customerPhone.trim(),
                    "address" to customerAddress.trim(),
                    "subtotal" to subtotal,
                    "deliveryFee" to deliveryFee,
                    "total" to total,
                    "trackingCode" to trackingCode,
                    "status" to "new",
                    "inventoryApplied" to false,
                    "inventoryReturned" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            GuestOrderStore.add(context.applicationContext, trackingCode)
            ShopCartStore.clear(context.applicationContext)
            showCart = false
            trackingSent = trackingCode
        } catch (e: Exception) {
            orderError = e.localizedMessage ?: "We couldn't submit your request. Please try again."
        } finally {
            placingOrder = false
        }
    }

}

@Composable
private fun ShopProductCard(product: ShopProduct, quantityInCart: Int, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        color = Brand.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (product.image.isNotBlank()) {
                AsyncImage(model = product.image, contentDescription = product.name, modifier = Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)))
            } else {
                Box(Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)).background(Brand.pale), contentAlignment = Alignment.Center) {
                    Text("EL", color = Brand.teal, fontWeight = FontWeight.ExtraBold)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(listOf(product.brand, product.category).filter { it.isNotBlank() }.joinToString(" • "), color = Brand.teal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(product.name, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(if (product.startingPrice > 0) "From ${naira(product.startingPrice)}" else "Contact for price", color = Brand.ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(if (quantityInCart > 0) "In your request: $quantityInCart" else "Tap to view options and request", color = Brand.muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun QuantityStepper(quantity: Int, enabled: Boolean, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(enabled = enabled, onClick = { onChange(-1) }) { Text("−", fontSize = 20.sp) }
        Text(quantity.toString(), fontWeight = FontWeight.Bold)
        TextButton(enabled = enabled, onClick = { onChange(1) }) { Text("+", fontSize = 20.sp) }
    }
}
