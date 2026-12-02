package app.nightnest.ui.kit

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.nightnest.R

/**
 * Moonlit watercolour: deep blue night, silver moonlight for everything you touch, pale cold paper;
 * the only warm light is the nest itself.
 * Over the night pictures text sits on dark velvet labels; in the book screens it is ink on cream paper.
 */
object C {
    val night = Color(0xFF161433)
    val night2 = Color(0xFF221E4A)
    val velvet = Color(0xE01E1A44)
    val edge = Color(0xFF463F78)
    val cream = Color(0xFFF0EAF4)
    val cream2 = Color(0xFFBDB4D2)
    val faint = Color(0xFF8A82A8)
    val moonlight = Color(0xFFD9C8F0)
    val moonDeep = Color(0xFF8E7BC4)
    val silver = Color(0xFFD4C2F5)
    /** The one warm light left: the nest and its eggs. */
    val lamp = Color(0xFFF1D296)
    val sage = Color(0xFF93A88E)
    val rose = Color(0xFFCF8F86)
    val slate = Color(0xFF6A5E99)
    val moon = Color(0xFFF7F0E6)
    // the book pages
    val paper = Color(0xFFEEE8F0)
    val paper2 = Color(0xFFE0D6E6)
    val paperEdge = Color(0xFFB7A8C6)
    val ink = Color(0xFF2A2240)
    val ink2 = Color(0xFF5E5276)
    val inkFaint = Color(0xFF928AA6)
    val scrim = Color(0xAA0C0A1E)
}

/** Kurale: a book face with a fairy-tale hand, for names and titles. */
val Display = FontFamily(Font(R.font.kurale, FontWeight.Normal))
val Serif = FontFamily(
    Font(R.font.serif_regular, FontWeight.Normal),
    Font(R.font.serif_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.serif_bold, FontWeight.Bold),
)
val Sans = FontFamily(
    Font(R.font.sans_regular, FontWeight.Normal),
    Font(R.font.sans_medium, FontWeight.Medium),
    Font(R.font.sans_bold, FontWeight.Bold),
)

object T {
    val big = TextStyle(fontFamily = Display, fontSize = 32.sp, lineHeight = 38.sp, color = C.cream)
    val title = TextStyle(fontFamily = Display, fontSize = 25.sp, lineHeight = 30.sp, color = C.cream)
    val h3 = TextStyle(fontFamily = Display, fontSize = 19.sp, lineHeight = 24.sp, color = C.cream)
    val name = TextStyle(fontFamily = Display, fontSize = 15.sp, lineHeight = 18.sp, color = C.cream)
    val body = TextStyle(fontFamily = Serif, fontSize = 17.sp, lineHeight = 24.sp, color = C.cream)
    val italic = TextStyle(fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 16.sp, lineHeight = 22.sp, color = C.cream2)
    val ui = TextStyle(fontFamily = Sans, fontSize = 15.5.sp, lineHeight = 20.sp, color = C.cream)
    val uiM = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, lineHeight = 20.sp, color = C.cream)
    val small = TextStyle(fontFamily = Sans, fontSize = 13.5.sp, lineHeight = 18.sp, color = C.cream2)
    val tiny = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 15.sp, color = C.cream2)
    val btn = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 0.3.sp)
    val clock = TextStyle(fontFamily = Display, fontSize = 64.sp, lineHeight = 70.sp, color = C.cream2)
}

/** The same styles in ink, for the cream pages of the book. */
fun TextStyle.ink(c: Color = C.ink) = copy(color = c)

@Composable
fun NestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.moonlight, onPrimary = C.night, background = C.night, surface = C.night2, onSurface = C.cream, onBackground = C.cream,
            surfaceContainerHigh = C.night2, surfaceContainerHighest = C.night2, secondaryContainer = C.moonDeep, onSecondaryContainer = C.cream,
            tertiaryContainer = C.moonDeep, primaryContainer = C.moonDeep, onPrimaryContainer = C.cream,
        ),
        content = content,
    )
}
