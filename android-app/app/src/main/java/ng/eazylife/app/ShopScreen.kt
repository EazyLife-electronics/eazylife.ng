package ng.eazylife.app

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.tasks.await
import java.text.NumberFormat
import java.util.Locale

private data class ShopVariant(
    val id: String,
    val price: Double,
    val promoPrice: Double,
    val stockQty: Int,
    val inStock: Boolean,
    val label: String,
    val image: String
) {
    val sellingPrice: Double get() = if (promoPrice > 0 && promoPrice < price) promoPrice else price
}

private data class ShopProduct(
    val id: String,
    val name: String,
    val category: String,
    val brand: String,
    val description: String,
    val image: String,
    val inStock: Boolean,
    val variants: List<ShopVariant>
) {
    val available: Boolean get() = inStock && variants.any { it.inStock && it.stockQty > 0 }
    val startingPrice: Double get() = variants.filter { it.sellingPrice > 0 }.minOfOrNull { it.sellingPrice } ?: 0.0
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
            stockQty = (map["stockQty"] as? Number)?.toInt() ?: 0,
            inStock = map["inStock"] as? Boolean ?: true,
            label = label,
            image = map["image"]?.toString().orEmpty()
        )
    }
    val name = getString("name").orEmpty()
    return ShopProduct(
        id = id,
        name = name,
        category = getString("category").orEmpty(),
        brand = getString("brand").orEmpty(),
        description = getString("description").orEmpty(),
        image = variants.firstOrNull { it.image.isNotBlank() }?.image.orEmpty(),
        inStock = getBoolean("inStock") ?: variants.any { it.inStock && it.stockQty > 0 },
        variants = variants
    )
}

private fun naira(value: Double): String =
    "₦" + NumberFormat.getNumberInstance(Locale("en", "NG")).format(value)

@Composable
fun ShopScreen(padding: PaddingValues) {
    var products by remember { mutableStateOf<List<ShopProduct>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedProduct by remember { mutableStateOf<ShopProduct?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {
        FirebaseClient.initialize(context.applicationContext)
    }
    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val snapshot = FirebaseClient.firestore().collection("products").get().await()
            products = snapshot.documents.map { it.toShopProduct() }
                .filterNot { (it.category + " " + it.name).contains(Regex("phone|mobile", RegexOption.IGNORE_CASE)) }
                .sortedBy { it.name.lowercase() }
        } catch (e: Exception) {
            error = e.localizedMessage ?: "Unable to load the catalogue."
        } finally {
            loading = false
        }
    }

    val categories = listOf("All") + products.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val filtered = products.filter { product ->
        val term = search.trim().lowercase()
        (selectedCategory == "All" || product.category == selectedCategory) &&
            (term.isBlank() || product.name.lowercase().contains(term) ||
                product.brand.lowercase().contains(term) || product.category.lowercase().contains(term))
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 12.dp)) {
            Text("EazyLife Shop", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF19332F))
            Text("Browse components, tools and electronics. No account required.", color = Color(0xFF647873), fontSize = 13.sp)
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search products, brands or categories") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) }
                    )
                }
            }
        }
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("We couldn't load the shop", fontWeight = FontWeight.Bold)
                Text(error.orEmpty(), color = Color(0xFF647873), fontSize = 12.sp)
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
                    ShopProductCard(product = product, onClick = { selectedProduct = product })
                }
            }
        }
    }

    selectedProduct?.let { product ->
        AlertDialog(
            onDismissRequest = { selectedProduct = null },
            title = { Text(product.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (product.image.isNotBlank()) {
                        AsyncImage(model = product.image, contentDescription = product.name, modifier = Modifier.fillMaxWidth().height(150.dp))
                    }
                    Text(listOf(product.brand, product.category).filter { it.isNotBlank() }.joinToString(" • "), color = Color(0xFF087F72), fontSize = 12.sp)
                    if (product.description.isNotBlank()) Text(product.description, fontSize = 13.sp)
                    Text("Available options", fontWeight = FontWeight.Bold)
                    product.variants.forEach { variant ->
                        Text(
                            "${variant.label}: ${naira(variant.sellingPrice)} • ${if (variant.inStock && variant.stockQty > 0) "In stock (${variant.stockQty})" else "Out of stock"}",
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedProduct = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun ShopProductCard(product: ShopProduct, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        color = Color.White,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (product.image.isNotBlank()) {
                AsyncImage(model = product.image, contentDescription = product.name, modifier = Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)))
            } else {
                Box(Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFE5F7F2)), contentAlignment = Alignment.Center) {
                    Text("EL", color = Color(0xFF087F72), fontWeight = FontWeight.ExtraBold)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(listOf(product.brand, product.category).filter { it.isNotBlank() }.joinToString(" • "), color = Color(0xFF087F72), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(product.name, color = Color(0xFF19332F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(if (product.startingPrice > 0) "From ${naira(product.startingPrice)}" else "Contact for price", color = Color(0xFF19332F), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(if (product.available) "Tap to view options" else "Currently unavailable", color = Color(0xFF647873), fontSize = 11.sp)
            }
        }
    }
}
