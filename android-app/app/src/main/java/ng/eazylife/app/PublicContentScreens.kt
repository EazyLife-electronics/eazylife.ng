package ng.eazylife.app

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

private val ContentInk = Color(0xFF19332F)
private val ContentMuted = Color(0xFF647873)
private val ContentTeal = Color(0xFF087F72)
private val ContentPale = Color(0xFFE5F7F2)

private data class PublicProject(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val description: String,
    val coverImage: String,
    val images: List<String>,
    val materials: List<String>,
    val process: String,
    val outcome: String,
    val videoUrl: String
)

private data class PublicReview(
    val id: String,
    val name: String,
    val title: String,
    val stars: Int,
    val summary: String,
    val text: String,
    val categories: List<String>,
    val coverImage: String,
    val images: List<String>,
    val projectTitle: String,
    val projectDescription: String,
    val projectMaterials: List<String>,
    val projectProcess: String,
    val projectOutcome: String
)

private fun DocumentSnapshot.toPublicProject() = PublicProject(
    id = id,
    title = getString("title").orEmpty().ifBlank { "Engineering project" },
    category = getString("category").orEmpty().ifBlank { "Engineering project" },
    summary = getString("summary").orEmpty(),
    description = getString("description").orEmpty(),
    coverImage = getString("coverImage").orEmpty(),
    images = (get("images") as? List<*>)?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) } ?: emptyList(),
    materials = (get("materials") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList(),
    process = getString("process").orEmpty(),
    outcome = getString("outcome").orEmpty(),
    videoUrl = getString("videoUrl").orEmpty()
)

private fun DocumentSnapshot.toPublicReview(): PublicReview {
    val project = get("project") as? Map<*, *> ?: emptyMap<Any, Any>()
    return PublicReview(
        id = id,
        name = getString("name").orEmpty().ifBlank { "Customer" },
        title = getString("title").orEmpty(),
        stars = (get("stars") as? Number)?.toInt()?.coerceIn(0, 5) ?: 0,
        summary = getString("summary").orEmpty().ifBlank { getString("text").orEmpty() },
        text = getString("text").orEmpty(),
        categories = (get("categories") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList(),
        coverImage = getString("coverImage").orEmpty(),
        images = (get("images") as? List<*>)?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) } ?: emptyList(),
        projectTitle = project["title"]?.toString().orEmpty(),
        projectDescription = project["description"]?.toString().orEmpty(),
        projectMaterials = (project["materials"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList(),
        projectProcess = project["process"]?.toString().orEmpty(),
        projectOutcome = project["outcome"]?.toString().orEmpty()
    )
}

private object PublicContentCache {
    data class ProjectsSnapshot(val items: List<PublicProject>, val savedAt: Long)
    data class ReviewsSnapshot(val items: List<PublicReview>, val savedAt: Long)
    @Volatile var projects: ProjectsSnapshot? = null
    @Volatile var reviews: ReviewsSnapshot? = null
    const val FRESH_FOR_MS = 120_000L
}

@Composable
private fun PublicCardSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(155.dp).background(Color(0xFFE8EFED), RoundedCornerShape(13.dp)))
        Box(Modifier.fillMaxWidth(0.36f).height(10.dp).background(Color(0xFFE8EFED), RoundedCornerShape(8.dp)))
        Box(Modifier.fillMaxWidth(0.78f).height(17.dp).background(Color(0xFFE8EFED), RoundedCornerShape(8.dp)))
        Box(Modifier.fillMaxWidth().height(12.dp).background(Color(0xFFE8EFED), RoundedCornerShape(8.dp)))
        Box(Modifier.fillMaxWidth(0.62f).height(12.dp).background(Color(0xFFE8EFED), RoundedCornerShape(8.dp)))
    }
}

@Composable
private fun PublicListSkeleton() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(3) { PublicCardSkeleton() }
    }
}

@Composable
private fun ReviewCardSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(34.dp).background(Color(0xFFE8EFED), RoundedCornerShape(17.dp)))
            Box(Modifier.fillMaxWidth(0.42f).height(13.dp).background(Color(0xFFE8EFED), RoundedCornerShape(8.dp)))
        }
        Box(Modifier.fillMaxWidth(0.32f).height(10.dp).background(Color(0xFFE8EFED), RoundedCornerShape(8.dp)))
        repeat(3) {
            Box(Modifier.fillMaxWidth(if (it == 2) 0.68f else 1f).height(12.dp).background(Color(0xFFE8EFED), RoundedCornerShape(8.dp)))
        }
    }
}

@Composable
private fun ReviewListSkeleton() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(4) { ReviewCardSkeleton() }
    }
}

@Composable
fun ProjectsScreen(padding: PaddingValues) {
    var projects by remember { mutableStateOf(PublicContentCache.projects?.items ?: emptyList()) }
    var selected by remember { mutableStateOf<PublicProject?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("All") }
    var loading by remember { mutableStateOf(PublicContentCache.projects == null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    val context = LocalContext.current

    LaunchedEffect(reload) {
        val cached = PublicContentCache.projects
        if (cached != null) projects = cached.items
        val freshCache = cached != null &&
            System.currentTimeMillis() - cached.savedAt < PublicContentCache.FRESH_FOR_MS
        if (freshCache && reload == 0) {
            loading = false
            error = null
            return@LaunchedEffect
        }
        loading = projects.isEmpty()
        error = null
        try {
            FirebaseClient.initialize(context.applicationContext)
            val snapshot = FirebaseClient.firestore().collection("projects")
                .whereEqualTo("status", "published")
                .get().await()
            val freshProjects = snapshot.documents.map { it.toPublicProject() }
                .sortedByDescending { it.title.lowercase() }
            if (freshProjects != projects) projects = freshProjects
            PublicContentCache.projects = PublicContentCache.ProjectsSnapshot(
                freshProjects, System.currentTimeMillis()
            )
        } catch (e: Exception) {
            error = e.localizedMessage ?: "Unable to refresh published projects."
        } finally { loading = false }
    }

    val categories = listOf("All") + projects.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val filtered = projects.filter {
        (category == "All" || it.category == category) &&
            (search.isBlank() || listOf(it.title, it.category, it.summary, it.description, it.process, it.outcome, it.materials.joinToString(" ")).joinToString(" ").contains(search.trim(), true))
    }

    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (selected != null) {
            val project = selected!!
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selected = null }) { Icon(Icons.Default.ArrowBack, null); Text(" All projects") }
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text(project.category.uppercase(), color = ContentTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(project.title, color = ContentInk, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                    if (project.summary.isNotBlank()) Text(project.summary, color = ContentMuted, fontSize = 14.sp)
                }
                val photos = (listOf(project.coverImage) + project.images).filter { it.isNotBlank() }.distinct()
                items(photos) { url ->
                    AsyncImage(model = url, contentDescription = project.title, modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp)))
                }
                if (project.description.isNotBlank()) item { DetailBlock("About this project", project.description) }
                if (project.materials.isNotEmpty()) item { DetailBlock("Materials & components", project.materials.joinToString(" • ")) }
                if (project.process.isNotBlank()) item { DetailBlock("How it was built", project.process) }
                if (project.outcome.isNotBlank()) item { DetailBlock("Outcome", project.outcome) }
                if (project.videoUrl.startsWith("https://") || project.videoUrl.startsWith("http://")) item {
                    Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(project.videoUrl))) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Watch project video"); Spacer(Modifier.width(8.dp)); Icon(Icons.Default.ArrowOutward, null)
                    }
                }
            }
        } else {
            Text("Engineering projects", color = ContentInk, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 12.dp))
            Text("Explore practical builds, prototypes and engineering work from EazyLife.", color = ContentMuted, fontSize = 13.sp)
            OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) }, placeholder = { Text("Search projects, topics or skills") })
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { item -> FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) }) }
            }
            when {
                loading -> PublicListSkeleton()
                error != null -> EmptyContent("Projects couldn't be loaded", error.orEmpty(), "Try again") { reload++ }
                filtered.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(if (projects.isEmpty()) "Published projects will appear here." else "No projects match your search.", color = ContentMuted) }
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filtered, key = { it.id }) { project ->
                        Card(modifier = Modifier.fillMaxWidth().clickable { selected = project }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                val image = project.coverImage.ifBlank { project.images.firstOrNull().orEmpty() }
                                if (image.isNotBlank()) AsyncImage(model = image, contentDescription = project.title, modifier = Modifier.fillMaxWidth().height(175.dp).clip(RoundedCornerShape(13.dp)))
                                Text(project.category, color = ContentTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(project.title, color = ContentInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                if (project.summary.isNotBlank()) Text(project.summary, color = ContentMuted, fontSize = 13.sp)
                                Text("Explore project  →", color = ContentTeal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewsScreen(padding: PaddingValues) {
    var reviews by remember { mutableStateOf(PublicContentCache.reviews?.items ?: emptyList()) }
    var selected by remember { mutableStateOf<PublicReview?>(null) }
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var loading by remember { mutableStateOf(PublicContentCache.reviews == null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    val context = LocalContext.current

    LaunchedEffect(reload) {
        val cached = PublicContentCache.reviews
        if (cached != null) reviews = cached.items
        val freshCache = cached != null &&
            System.currentTimeMillis() - cached.savedAt < PublicContentCache.FRESH_FOR_MS
        if (freshCache && reload == 0) {
            loading = false
            error = null
            return@LaunchedEffect
        }
        loading = reviews.isEmpty()
        error = null
        try {
            FirebaseClient.initialize(context.applicationContext)
            val snapshot = FirebaseClient.firestore().collection("reviews")
                .whereEqualTo("approved", true)
                .get().await()
            val freshReviews = snapshot.documents.map { it.toPublicReview() }
            if (freshReviews != reviews) reviews = freshReviews
            PublicContentCache.reviews = PublicContentCache.ReviewsSnapshot(
                freshReviews, System.currentTimeMillis()
            )
        } catch (e: Exception) {
            error = e.localizedMessage ?: "Unable to refresh approved reviews."
        } finally { loading = false }
    }

    val categories = listOf("All") + reviews.flatMap { it.categories }.distinct().sorted()
    val filtered = reviews.filter {
        (category == "All" || category in it.categories) &&
            (search.isBlank() || listOf(it.name, it.title, it.summary, it.text, it.categories.joinToString(" "), it.projectTitle, it.projectDescription, it.projectMaterials.joinToString(" "), it.projectProcess, it.projectOutcome).joinToString(" ").contains(search.trim(), true))
    }

    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (selected != null) {
            val review = selected!!
            TextButton(onClick = { selected = null }) { Icon(Icons.Default.ArrowBack, null); Text(" All reviews") }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("CUSTOMER EXPERIENCE", color = ContentTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(review.name, color = ContentInk, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                    if (review.title.isNotBlank()) Text(review.title, color = ContentMuted, fontSize = 13.sp)
                    Text("★".repeat(review.stars) + "☆".repeat(5 - review.stars), color = Color(0xFFE4A11B), fontSize = 19.sp)
                    if (review.categories.isNotEmpty()) Text(review.categories.joinToString(" • "), color = ContentTeal, fontSize = 11.sp)
                }
                if (review.text.isNotBlank()) item { DetailBlock("Their experience", review.text) }
                if (review.projectTitle.isNotBlank()) item { DetailBlock("Project: ${review.projectTitle}", listOf(review.projectDescription, review.projectMaterials.joinToString(" • "), review.projectProcess, review.projectOutcome).filter { it.isNotBlank() }.joinToString("\n\n")) }
                val photos = (listOf(review.coverImage) + review.images).filter { it.isNotBlank() }.distinct()
                items(photos) { url -> AsyncImage(model = url, contentDescription = "Project photograph", modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp))) }
            }
        } else {
            Text("Reviews & project stories", color = ContentInk, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 12.dp))
            Text("Experiences shared by customers, learners and project partners.", color = ContentMuted, fontSize = 13.sp)
            OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) }, placeholder = { Text("Search reviews, people or projects") })
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { item -> FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) }) }
            }
            when {
                loading -> ReviewListSkeleton()
                error != null -> EmptyContent("Reviews couldn't be loaded", error.orEmpty(), "Try again") { reload++ }
                filtered.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Approved reviews will appear here.", color = ContentMuted) }
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filtered, key = { it.id }) { review ->
                        Card(modifier = Modifier.fillMaxWidth().clickable { selected = review }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("★".repeat(review.stars) + "☆".repeat(5 - review.stars), color = Color(0xFFE4A11B), fontSize = 16.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(review.name, color = ContentInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                if (review.title.isNotBlank()) Text(review.title, color = ContentMuted, fontSize = 11.sp)
                                if (review.categories.isNotEmpty()) Text(review.categories.joinToString(" • "), color = ContentTeal, fontSize = 10.sp)
                                Text(review.summary.take(180) + if (review.summary.length > 180) "…" else "", color = ContentInk, fontSize = 13.sp)
                                Text("Read full review  →", color = ContentTeal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServicesScreen(padding: PaddingValues, onShop: () -> Unit) {
    val context = LocalContext.current
    val services = listOf(
        Triple("Developer-ready laptops", "Carefully selected UK-used laptops prepared with useful development tools for coding, electronics and engineering work.", "shop"),
        Triple("Custom prototyping", "Bring your electronics idea, research requirement or hardware challenge. We help design, build, test and refine physical prototypes.", "Hello EazyLife, I have a prototyping or electronics engineering request."),
        Triple("Electronic components", "Browse Arduino boards, sensors, modules and essential parts. Sourcing requests are welcome.", "shop"),
        Triple("Practical STEM education", "Hands-on electronics, Arduino and engineering sessions at schools and agreed venues.", "Hello EazyLife, I am interested in practical STEM training."),
        Triple("Engineering support", "Need help selecting components, integrating sensors or resolving a hardware challenge? Talk to our engineering team.", "Hello EazyLife, I need engineering support."),
        Triple("Schools & academy partnerships", "We work with schools, coding academies and organizations to deliver specialized hardware and practical engineering programmes.", "Hello EazyLife, I would like to discuss a school or academy partnership.")
    )
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("What we do", color = ContentTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Engineering, products & practical learning", color = ContentInk, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text("From custom prototypes and electronics components to developer workstations and hands-on STEM programmes.", color = ContentMuted, fontSize = 13.sp)
        }
        items(services) { service ->
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(service.first, color = ContentInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(service.second, color = ContentMuted, fontSize = 13.sp)
                    Button(onClick = {
                        if (service.third == "shop") onShop()
                        else {
                            val url = "https://wa.me/2347051548082?text=" + Uri.encode(service.third)
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    }) {
                        Text(if (service.third == "shop") "Explore the shop" else "Discuss this service")
                        Spacer(Modifier.width(6.dp)); Icon(Icons.Default.ArrowOutward, null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ContentPale)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Talk to EazyLife", color = ContentInk, fontWeight = FontWeight.Bold)
                    Text("Tell us what you're trying to build, learn or source. We'll help you discuss the next practical step.", color = ContentMuted, fontSize = 13.sp)
                    Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/2347051548082"))) }) { Text("Contact us on WhatsApp") }
                }
            }
        }
    }
}

@Composable
private fun DetailBlock(title: String, body: String) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = ContentInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(body, color = ContentMuted, fontSize = 13.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun EmptyContent(title: String, message: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Default.Refresh, null, tint = ContentTeal, modifier = Modifier.size(30.dp))
        Text(title, color = ContentInk, fontWeight = FontWeight.Bold)
        Text(message, color = ContentMuted, fontSize = 12.sp)
        Button(onClick = onAction) { Text(action) }
    }
}
