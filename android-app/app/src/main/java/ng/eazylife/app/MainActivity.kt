package ng.eazylife.app

import android.os.Bundle
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HeroTeal = Color(0xFF007A6B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 26) SeasonalIconSync.schedule(this)
        FirebaseClient.initialize(applicationContext)
        setContent { EazyLifeApp() }
    }
}

private data class AppTab(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EazyLifeApp() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedExtra by rememberSaveable { mutableStateOf<String?>(null) }
    var lastBackPress by remember { mutableStateOf(0L) }
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val screenStateHolder = rememberSaveableStateHolder()
    var themeMode by remember { mutableStateOf(ThemeStore.load(context)) }
    var themeMenuOpen by remember { mutableStateOf(false) }
    val tabs = listOf(
        AppTab("Home", Icons.Default.Home),
        AppTab("Shop", Icons.Default.ShoppingBag),
        AppTab("STEM", Icons.Default.Memory),
        AppTab("Projects", Icons.Default.Terminal),
        AppTab("Track", Icons.Default.LocalShipping)
    )

    EazyTheme(themeMode) {
        BackHandler {
            when {
                selectedExtra != null -> selectedExtra = null
                selectedTab != 0 -> selectedTab = 0
                else -> {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastBackPress <= 2_000L) {
                        activity?.finish()
                    } else {
                        lastBackPress = now
                        Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        Scaffold(
            containerColor = Brand.canvas,
            topBar = {
                TopAppBar(
                    title = {
                        Image(
                            painter = painterResource(if (Brand.dark) R.drawable.brand_horizontal_dark else R.drawable.brand_horizontal),
                            contentDescription = "EazyLife",
                            modifier = Modifier.height(32.dp)
                        )
                    },
                    navigationIcon = {
                        if (selectedExtra != null) {
                            IconButton(onClick = { selectedExtra = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Brand.teal)
                            }
                        }
                    },
                    actions = {
                        Box {
                            IconButton(onClick = { themeMenuOpen = true }) {
                                Icon(
                                    if (Brand.dark) Icons.Default.DarkMode else Icons.Default.LightMode,
                                    contentDescription = "Change theme",
                                    tint = Brand.teal
                                )
                            }
                            DropdownMenu(expanded = themeMenuOpen, onDismissRequest = { themeMenuOpen = false }) {
                                ThemeMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.label) },
                                        trailingIcon = {
                                            if (mode == themeMode) Icon(Icons.Default.Check, contentDescription = "Selected", tint = Brand.teal)
                                        },
                                        onClick = {
                                            themeMode = mode
                                            ThemeStore.save(context, mode)
                                            themeMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { selectedExtra = "account" }) {
                            Icon(Icons.Default.AccountCircle, contentDescription = "Your account", tint = Brand.teal, modifier = Modifier.size(28.dp))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand.canvas)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Brand.surface) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedExtra = null; selectedTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 11.sp, maxLines = 1) }
                        )
                    }
                }
            }
        ) { padding ->
            val destinationKey = selectedExtra ?: "tab-$selectedTab"
            screenStateHolder.SaveableStateProvider(destinationKey) {
                when (selectedExtra) {
                    "reviews" -> ReviewsScreen(padding)
                    "services" -> ServicesScreen(padding) { selectedExtra = null; selectedTab = 1 }
                    "account" -> CustomerAccountScreen(padding)
                    else -> when (selectedTab) {
                        0 -> HomeScreen(padding, selectTab = { selectedExtra = null; selectedTab = it }, openPage = { selectedExtra = it })
                        1 -> ShopScreen(padding)
                        2 -> StemHomeScreen(padding, onShop = { selectedExtra = null; selectedTab = 1 })
                        3 -> ProjectsScreen(padding)
                        else -> TrackingScreen(padding)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(padding: PaddingValues, selectTab: (Int) -> Unit, openPage: (String) -> Unit) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = HeroTeal)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF007A6B), Color(0xFF00B09B), Color(0xFF5DAB53))))
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("BUILD • LEARN • INNOVATE", color = Color.White.copy(alpha = .85f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text("Ideas become\nworking solutions.", color = Color.White, fontSize = 29.sp, lineHeight = 35.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Your gateway to electronics, robotics and practical STEM.", color = Color.White.copy(alpha = .92f), fontSize = 14.sp)
                        Button(
                            onClick = { selectTab(1) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = HeroTeal)
                        ) {
                            Text("Explore EazyLife", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.ArrowOutward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("What would you like to do?", color = Brand.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Explore our products, learning tools and engineering work.", color = Brand.muted, fontSize = 13.sp)
            }
        }
        item {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureCard("Shop", "Components & tools", Icons.Default.ShoppingBag, Modifier.weight(1f).fillMaxHeight()) { selectTab(1) }
                FeatureCard("STEM Lab", "Learn by building", Icons.Default.Memory, Modifier.weight(1f).fillMaxHeight()) { selectTab(2) }
            }
        }
        item {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureCard("Projects", "Our engineering work", Icons.Default.Terminal, Modifier.weight(1f).fillMaxHeight()) { selectTab(3) }
                FeatureCard("Track order", "Check your request", Icons.Default.LocalShipping, Modifier.weight(1f).fillMaxHeight()) { selectTab(4) }
            }
        }
        item {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureCard("Reviews", "Customer experiences", Icons.Default.Star, Modifier.weight(1f).fillMaxHeight()) { openPage("reviews") }
                FeatureCard("Services", "Engineering & enquiries", Icons.Default.Code, Modifier.weight(1f).fillMaxHeight()) { openPage("services") }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Brand.surface)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Engineering made accessible", color = Brand.teal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Practical STEM education, electronics supply and custom prototyping.", color = Brand.ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text("EazyLife Robotics & Electronics Solutions • Ibadan, Nigeria", color = Brand.muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(title: String, subtitle: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Brand.pale),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Brand.teal)
            }
            Text(title, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, color = Brand.muted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}
