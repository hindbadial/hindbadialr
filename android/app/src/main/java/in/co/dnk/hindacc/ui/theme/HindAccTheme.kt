package `in`.co.dnk.hindacc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import `in`.co.dnk.hindacc.model.AppFontScale

data class HindAccColors(
    val drBg: Color,
    val drText: Color,
    val crBg: Color,
    val crText: Color,
    val indigoBg: Color,
    val indigoText: Color,
    val emeraldBg: Color,
    val emeraldText: Color,
    val amberBg: Color,
    val amberText: Color,
    val tealBg: Color,
    val tealText: Color,
    val surfaceMuted: Color
)

private val LightExtra = HindAccColors(
    drBg = Color(0xFFDBEAFE),
    drText = Color(0xFF1E40AF),
    crBg = Color(0xFFFFE4E6),
    crText = Color(0xFFBE123C),
    indigoBg = Color(0xFFE0E7FF),
    indigoText = Color(0xFF4338CA),
    emeraldBg = Color(0xFFD1FAE5),
    emeraldText = Color(0xFF047857),
    amberBg = Color(0xFFFEF3C7),
    amberText = Color(0xFFB45309),
    tealBg = Color(0xFFCCFBF1),
    tealText = Color(0xFF0F766E),
    surfaceMuted = Color(0xFFF1F5F9)
)

private val DarkExtra = HindAccColors(
    drBg = Color(0x333B82F6),
    drText = Color(0xFF93C5FD),
    crBg = Color(0x33F43F5E),
    crText = Color(0xFFFDA4AF),
    indigoBg = Color(0x386366F1),
    indigoText = Color(0xFFA5B4FC),
    emeraldBg = Color(0x2E10B981),
    emeraldText = Color(0xFF6EE7B7),
    amberBg = Color(0x2EF59E0B),
    amberText = Color(0xFFFCD34D),
    tealBg = Color(0x2E14B8A6),
    tealText = Color(0xFF5EEAD4),
    surfaceMuted = Color(0xFF19243D)
)

val LocalHindColors = staticCompositionLocalOf { LightExtra }

private val LightScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    background = Color(0xFFF3F5FA),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE9EDF5),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),
    onPrimary = Color.White,
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131C31),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF19243D),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF24324D),
    error = Color(0xFFF87171)
)

val MonoFont = FontFamily.Monospace

@Composable
fun HindAccTheme(
    darkTheme: Boolean,
    fontScale: AppFontScale,
    content: @Composable () -> Unit
) {
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * fontScale.scale
    )
    val extras = if (darkTheme) DarkExtra else LightExtra

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalHindColors provides extras
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = Typography(),
            content = content
        )
    }
}
