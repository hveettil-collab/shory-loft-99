package app.marigold.demo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marigold.demo.R

/** Every colour in the app. Screens never write a hex value of their own. */
object Palette {
    val Ember = Color(0xFFD63F12)
    val Amber = Color(0xFFF58220)
    val Navy = Color(0xFF2B4A8B)
    val Ink = Color(0xFF2A2D3E)
    val InkSoft = Color(0xFF5B5F75)
    val Line = Color(0xFFEBDFDA)
    val Page = Color(0xFFFBF9F8)
    val Surface = Color.White
    val Peach = Color(0xFFFCDDD1)
    val PeachSoft = Color(0xFFFDEEE8)
    val Coral = Color(0xFFF6BFAD)
    val Lilac = Color(0xFFDDDDF2)
    val Sky = Color(0xFFD3E5EE)
    val Credit = Color(0xFF1A7F37)
    val Debit = Color(0xFFB3261E)
    val Scrim = Color(0x99201A1A)

    val Brand = Brush.verticalGradient(listOf(Color(0xFFE04E17), Color(0xFFC93A0E)))
    val TileColors = listOf(Color(0xFFF08A1C), Color(0xFFD6370F))
    val Header = Brush.verticalGradient(listOf(Peach, PeachSoft))
}

object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontFamily = Inter, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val type = Typography(
    displaySmall = style(34, 40, FontWeight.Bold),
    headlineSmall = style(24, 30, FontWeight.SemiBold),
    titleLarge = style(20, 26, FontWeight.SemiBold),
    titleMedium = style(17, 24, FontWeight.SemiBold),
    titleSmall = style(15, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(13, 18, FontWeight.Normal),
    labelLarge = style(15, 20, FontWeight.SemiBold),
    labelMedium = style(13, 17, FontWeight.Medium),
    labelSmall = style(12, 16, FontWeight.Medium),
)

private val scheme = lightColorScheme(
    primary = Palette.Ember,
    onPrimary = Color.White,
    primaryContainer = Palette.Peach,
    onPrimaryContainer = Palette.Ink,
    secondary = Palette.Navy,
    onSecondary = Color.White,
    background = Palette.Page,
    onBackground = Palette.Ink,
    surface = Palette.Surface,
    onSurface = Palette.Ink,
    onSurfaceVariant = Palette.InkSoft,
    surfaceContainerHigh = Palette.Surface,
    outline = Palette.InkSoft,
    outlineVariant = Palette.Line,
    error = Palette.Debit,
)

@Composable
fun MarigoldTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = scheme,
    typography = type,
    shapes = Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
    ),
    // Text drawn straight on the page, outside any Surface, would otherwise default to pure black.
    content = { CompositionLocalProvider(LocalContentColor provides Palette.Ink, content = content) },
)
