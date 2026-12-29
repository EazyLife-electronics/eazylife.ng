package ng.eazylife.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import androidx.compose.material.icons.filled.Phone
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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

private val Teal = Color(0xFF00A991)
private val TealDark = Color(0xFF087F72)
private val Lime = Color(0xFF8DC63F)
private val Ink = Color(0xFF19332F)
private val Muted = Color(0xFF647873)
private val Canvas = Color(0xFFF5FBF9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    val tabs = listOf(
        AppTab("Home", Icons.Default.Home),
        AppTab("Shop", Icons.Default.ShoppingBag),
        AppTab("STEM", Icons.Default.Memory),
        AppTab("Projects", Icons.Default.Terminal),
        AppTab("Track", Icons.Default.LocalShipping)
    )

    MaterialTheme(
        colorScheme = androidx.compose.material3.lightColorScheme(
            primary = TealDark,
            secondary = Lime,
            background = Canvas,
            surface = Color.White,
            onPrimary = Color.White,
            onSurface = Ink
        )
    ) {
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
            containerColor = Canvas,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Brush.linearGradient(listOf(Teal, Lime))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.White)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("EazyLife", fontWeight = FontWeight.ExtraBold, color = Ink, fontSize = 19.sp)
                                Text("ROBOTS • ELECTRONICS • STEM", fontSize = 8.sp, color = Muted, letterSpacing = 1.sp)
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { selectedExtra = "account" }) {
                            Icon(Icons.Default.AccountCircle, contentDescription = "Your account", tint = TealDark, modifier = Modifier.size(28.dp))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedExtra = null; selectedTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 10.sp) }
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
                colors = CardDefaults.cardColors(containerColor = TealDark)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF087F72), Color(0xFF00B09B), Color(0xFF5DAB53))))
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("BUILD • LEARN • INNOVATE", color = Color.White.copy(alpha = .85f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text("Ideas become\nworking solutions.", color = Color.White, fontSize = 29.sp, lineHeight = 35.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Your gateway to electronics, robotics and practical STEM.", color = Color.White.copy(alpha = .92f), fontSize = 14.sp)
                        Button(
                            onClick = { selectTab(1) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = TealDark)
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
                Text("What would you like to do?", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Explore our products, learning tools and engineering work.", color = Muted, fontSize = 13.sp)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureCard("Shop", "Components & tools", Icons.Default.ShoppingBag, Modifier.weight(1f)) { selectTab(1) }
                FeatureCard("STEM Lab", "Learn by building", Icons.Default.Memory, Modifier.weight(1f)) { selectTab(2) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureCard("Projects", "Our engineering work", Icons.Default.Terminal, Modifier.weight(1f)) { selectTab(3) }
                FeatureCard("Get in touch", "Services & enquiries", Icons.Default.Phone, Modifier.weight(1f)) {
                    openPage("services")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureCard("Reviews", "Customer experiences", Icons.Default.Star, Modifier.weight(1f)) { openPage("reviews") }
                FeatureCard("Our services", "Engineering & training", Icons.Default.Code, Modifier.weight(1f)) { openPage("services") }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Engineering made accessible", color = TealDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Practical STEM education, electronics supply and custom prototyping.", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text("EazyLife Robotics & Electronics Solutions • Ibadan, Nigeria", color = Muted, fontSize = 12.sp)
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
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE5F7F2)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = TealDark)
            }
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun DestinationScreen(
    padding: PaddingValues,
    title: String,
    description: String,
    action: String,
    url: String,
    icon: ImageVector
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFFE1F6F0)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = TealDark, modifier = Modifier.size(30.dp)) }
        Text(title, color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text(description, color = Muted, fontSize = 15.sp, lineHeight = 23.sp)
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Connected to EazyLife", color = TealDark, fontWeight = FontWeight.Bold)
                Text("This section opens the existing EazyLife service while its native app experience is being developed.", color = Muted, fontSize = 13.sp, lineHeight = 20.sp)
                Button(onClick = { openUrl(context, url) }, modifier = Modifier.fillMaxWidth()) {
                    Text(action)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.ArrowOutward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AccountScreen(padding: PaddingValues) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Your EazyLife", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text("Account sign-in and order history will be added after the native Firebase authentication and App Check setup is validated.", color = Muted, fontSize = 14.sp, lineHeight = 22.sp)
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("EazyLife website", color = Ink, fontWeight = FontWeight.Bold)
                Text("Manage existing account activity through the current secure website.", color = Muted, fontSize = 13.sp)
                Button(onClick = { openUrl(context, "https://eazylife.ng") }) { Text("Open EazyLife") }
            }
        }
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}
