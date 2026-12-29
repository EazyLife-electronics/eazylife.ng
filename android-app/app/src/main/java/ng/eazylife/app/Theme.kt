package ng.eazylife.app

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) { SYSTEM("System default"), LIGHT("Light"), DARK("Dark") }

/** Theme-aware colours for text, cards and page backgrounds. Diagrams keep their own fixed colours. */
object Brand {
    var dark by mutableStateOf(false)
        internal set

    private fun pick(light: Long, night: Long) = Color(if (dark) night else light)

    val canvas get() = pick(0xFFF5FBF9, 0xFF0E1615)
    val surface get() = pick(0xFFFFFFFF, 0xFF18231F)
    val ink get() = pick(0xFF1A2E2B, 0xFFE8F2EF)
    val muted get() = pick(0xFF647873, 0xFF9DB3AD)
    val teal get() = pick(0xFF007A6B, 0xFF4FD6C0)
    val pale get() = pick(0xFFE5F7F2, 0xFF1F3631)
    val skeleton get() = pick(0xFFE8EFED, 0xFF26332F)
    val correct get() = pick(0xFFD7F5E6, 0xFF1D4434)
    val wrong get() = pick(0xFFFDE2E2, 0xFF4A2527)
    val note get() = pick(0xFFFFF4D6, 0xFF403519)
}

/** Light "drawing paper" behind circuit diagrams, so they stay readable in dark mode. */
fun Modifier.paper(): Modifier = background(Color(0xFFF7FAF9), RoundedCornerShape(12.dp))

object ThemeStore {
    private const val FILE = "eazylife_settings"
    private const val KEY = "theme_mode"

    fun load(context: Context): ThemeMode {
        val saved = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
        return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM
    }

    fun save(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
    }
}

@Composable
fun EazyTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    Brand.dark = dark

    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFF4FD6C0),
            onPrimary = Color(0xFF00201B),
            primaryContainer = Color(0xFF00574C),
            onPrimaryContainer = Color(0xFFB8F1E5),
            secondary = Color(0xFF8DC63F),
            secondaryContainer = Color(0xFF1F3631),
            onSecondaryContainer = Color(0xFFCDEBE4),
            background = Brand.canvas,
            onBackground = Brand.ink,
            surface = Brand.surface,
            onSurface = Brand.ink,
            surfaceVariant = Color(0xFF22302C),
            onSurfaceVariant = Brand.muted,
            surfaceContainer = Brand.surface,
            surfaceContainerLow = Brand.surface,
            surfaceContainerHigh = Color(0xFF22302C),
            surfaceContainerHighest = Color(0xFF26332F),
            outline = Color(0xFF52685F)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF007A6B),
            secondary = Color(0xFF8DC63F),
            background = Brand.canvas,
            surface = Color.White,
            onPrimary = Color.White,
            onSurface = Brand.ink
        )
    }

    val activity = LocalContext.current as? Activity
    val barColor = Brand.canvas.toArgb()
    SideEffect {
        val window = activity?.window ?: return@SideEffect
        @Suppress("DEPRECATION")
        window.statusBarColor = barColor
        @Suppress("DEPRECATION")
        window.navigationBarColor = barColor
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(colorScheme = scheme, content = content)
}
