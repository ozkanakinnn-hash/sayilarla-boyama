package akin.tual.ui

import akin.tual.resources.Res
import akin.tual.resources.figtree_regular
import akin.tual.resources.figtree_semibold
import akin.tual.resources.gabarito_bold
import akin.tual.resources.gabarito_semibold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font

/** Arayüz renkleri. Zemin nötr, tek vurgu lacivert: renk resimlere kalır. */
class Palette(val bg: Color, val card: Color, val soft: Color, val ink: Color, val muted: Color, val line: Color, val accent: Color, val onAccent: Color, val accentSoft: Color, val dark: Boolean)

val LightPalette = Palette(Color.White, Color.White, Color(0xFFF1F2F7), Color(0xFF1B1A22), Color(0xFF64636F), Color(0xFFE3E4EC), Color(0xFF2B3FD0), Color.White, Color(0xFFE9ECFB), false)
val DarkPalette = Palette(Color(0xFF14141A), Color(0xFF22222B), Color(0xFF1C1C24), Color(0xFFF2F2F7), Color(0xFFA9A8B6), Color(0xFF33333F), Color(0xFF95A3FF), Color(0xFF10122B), Color(0xFF2A2D4A), true)

class Type(title: FontFamily, body: FontFamily) {
  val h1 = TextStyle(fontFamily = title, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp)
  val h2 = TextStyle(fontFamily = title, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 27.sp)
  val number = TextStyle(fontFamily = title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
  val body = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 23.sp)
  val label = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp)
  val button = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp)
  val small = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 15.sp)
}

val LocalPalette = staticCompositionLocalOf { LightPalette }
val LocalType = staticCompositionLocalOf<Type> { error("TualTheme yok") }

@Composable fun TualTheme(dark: Boolean, content: @Composable () -> Unit) {
  val title = FontFamily(Font(Res.font.gabarito_bold, FontWeight.Bold), Font(Res.font.gabarito_semibold, FontWeight.SemiBold))
  val body = FontFamily(Font(Res.font.figtree_regular, FontWeight.Normal), Font(Res.font.figtree_semibold, FontWeight.SemiBold))
  CompositionLocalProvider(LocalPalette provides if (dark) DarkPalette else LightPalette, LocalType provides Type(title, body), content = content)
}
