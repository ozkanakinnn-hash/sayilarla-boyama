package akin.tual

import akin.tual.model.Level
import akin.tual.model.Progress
import akin.tual.model.Settings
import akin.tual.model.ThemeMode
import akin.tual.model.UserState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** App Store için ham ekranlar (1320x2868). Yalnız SHOTS verilince çalışır; çerçeve ve başlık: `arac/magaza.py`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w440dp-h956dp-xxhdpi")
class StoreShotsTest : ScreenBase() {
  private fun level(no: Int) = Level.parse(no, File(levelDir, "B%02d.tual".format(no)).readBytes())
  /** `part` kadarı boyanmış sıra. Portrede yüz tamam olsun diye yüzden dışa doğru, ötekilerde renk renk. */
  private fun order(no: Int, part: Float): List<Int> {
    val l = level(no); val r = Random(no); val key = l.regions.map { it.color }.distinct().associateWith { r.nextInt() }
    val sorted = if (no == 50) l.regions.sortedBy { (it.label - Offset(624f, 600f)).getDistance() } else l.regions.sortedBy { key[it.color] }
    return sorted.map { it.index }.take((l.regions.size * part).toInt())
  }
  private fun user(lang: String, dark: Boolean, done: IntRange, vararg open: Pair<Int, List<Int>>) = UserState(
    tutorialDone = true, freeTipDone = true, bareTipDone = true, last = open.lastOrNull()?.first ?: done.last, hints = 8, rated = true,
    levels = done.associateWith { Progress(count = 999, doneAt = 1000L + it, finishes = 1) } + open.associate { (n, o) -> n to Progress(count = o.size) },
    days = (platform.day - 11..platform.day).toSet(), daily = (platform.day - 11 until platform.day).toSet(), settings = Settings(theme = if (dark) ThemeMode.DARK else ThemeMode.LIGHT, lang = lang))
  private fun zoom(times: Int) = repeat(times) {
    rule.onNodeWithTag("canvas").performTouchInput { val c = center; down(0, c - Offset(60f, 60f)); down(1, c + Offset(60f, 60f)); for (i in 1..10) { updatePointerTo(0, c - Offset(60f + i * 7, 60f + i * 7)); updatePointerTo(1, c + Offset(60f + i * 7, 60f + i * 7)); move() }; up(0); up(1) }
  }
  private fun paint(lang: String, no: Int, part: Float, dark: Boolean, zoom: Int, name: String) {
    val o = order(no, part); start(user(lang, dark, 1 until no, no to o), mapOf(no to o)); tap("play"); waitSession(); zoom(zoom); shot("$name-$lang")
  }
  private fun home(lang: String, tab: String, name: String, dark: Boolean) {
    val o = order(26, .55f); start(user(lang, dark, 1..25, 26 to o), mapOf(26 to o)); tap("tab_$tab"); rule.waitForIdle(); rule.waitUntil(20_000) { app.previews.isNotEmpty() }; shot("$name-$lang")
  }
  private fun finish(lang: String) {
    val l = level(50); val end = l.regions.maxBy { it.radius }   // en büyük parça sona kalır, seçili renk de onun rengidir
    val o = l.regions.filter { it != end }.sortedBy { it.color == end.color }.map { it.index }
    start(user(lang, false, 1..49, 50 to o), mapOf(50 to o)); tap("play"); waitSession(); touch(end.label); rule.waitForIdle()
    check(app.session!!.done) { "son parça boyanmadı: ${app.session!!.order.size}/${l.regions.size}" }
    rule.waitUntil(60_000) { app.screen is Screen.Finish }; shot("5-bitis-$lang")
  }
  private fun only() = assumeTrue(shots != null)

  @Test fun `Türkçe boyama`() { only(); paint("tr", 50, .5f, false, 0, "1-boyama") }
  @Test fun `İngilizce boyama`() { only(); paint("en", 50, .5f, false, 0, "1-boyama") }
  @Test fun `Türkçe yakın`() { only(); paint("tr", 37, .6f, false, 1, "2-yakin") }
  @Test fun `İngilizce yakın`() { only(); paint("en", 37, .6f, false, 1, "2-yakin") }
  @Test fun `Türkçe bölümler`() { only(); home("tr", "levels", "3-bolumler", false) }
  @Test fun `İngilizce bölümler`() { only(); home("en", "levels", "3-bolumler", false) }
  @Test fun `Türkçe günün resmi`() { only(); home("tr", "daily", "4-gun", true) }
  @Test fun `İngilizce günün resmi`() { only(); home("en", "daily", "4-gun", true) }
  @Test fun `Türkçe bitiş`() { only(); finish("tr") }
  @Test fun `İngilizce bitiş`() { only(); finish("en") }
  @Test fun `Türkçe galeri`() { only(); home("tr", "gallery", "6-galeri", false) }
  @Test fun `İngilizce galeri`() { only(); home("en", "gallery", "6-galeri", false) }
}
