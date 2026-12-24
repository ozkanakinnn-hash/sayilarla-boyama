package akin.tual

import akin.tual.model.Progress
import akin.tual.model.Settings
import akin.tual.model.ThemeMode
import akin.tual.model.UserState
import akin.tual.model.AppJson
import akin.tual.model.encodeOrder
import akin.tual.platform.Haptic
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Akış testleri. SHOTS=klasör verilirse her ekranın görüntüsü de yazılır. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class ScreensTest {
  @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
  private val platform = FakePlatform(); private lateinit var app: AppState
  private val shots = System.getenv("SHOTS")

  @Before fun context() = initResources()

  private fun start(u: UserState = UserState(tutorialDone = true), orders: Map<Int, List<Int>> = emptyMap()) {
    platform.files.write("user.json", AppJson.encodeToString(UserState.serializer(), u))
    orders.forEach { (n, o) -> platform.files.write("bolum-%02d.txt".format(n), encodeOrder(o)) }
    rule.runOnUiThread {
      app = AppState(platform, CoroutineScope(Dispatchers.Main.immediate), Dispatchers.Main.immediate); app.load()
      rule.activity.setContent { TualApp(app) }
    }
    rule.waitUntil(20_000) { app.infos.isNotEmpty() }; rule.waitForIdle()
  }
  private fun tap(tag: String) = rule.onNodeWithTag(tag).performClick()
  private fun waitSession() { rule.waitUntil(20_000) { app.session != null }; rule.waitForIdle() }
  private fun shot(name: String) {
    if (shots == null) return
    rule.waitForIdle(); Thread.sleep(150); rule.waitForIdle()
    rule.runOnUiThread { val v = rule.activity.window.decorView as View; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(shots).mkdirs(); File(shots, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
  }
  /** Sayfadaki noktaya ekrandan dokunur (yakınlaştırma yokken). */
  private fun touch(p: Offset) = rule.onNodeWithTag("canvas").performTouchInput {
    val l = app.session!!.level; val s = minOf(width / l.width.toFloat(), height / l.height.toFloat())
    down(Offset(width / 2f + (p.x - l.width / 2f) * s, height / 2f + (p.y - l.height / 2f) * s)); up()
  }

  @Test fun `dokununca doğru numara boyanır, yanlış numara uyarır, ilerleme saklanır`() {
    start(); tap("play"); waitSession()
    val s = app.session!!; val right = s.level.byColor[0].maxBy { it.radius }; val wrong = s.level.regions.filter { it.color != 0 }.maxBy { it.radius }
    touch(right.label); rule.waitForIdle()
    assertEquals(listOf(right.index), s.order.toList()); assertTrue(Haptic.TICK in platform.haptics)
    touch(wrong.label); rule.waitForIdle()
    assertEquals(1, s.order.size); rule.onNodeWithText(Tr.wrongNumber(wrong.color + 1)).assertIsDisplayed()
    tap("back"); rule.waitForIdle()
    assertEquals("${right.index}", platform.files.read("bolum-01.txt"))
    tap("play"); waitSession()
    assertEquals(listOf(right.index), app.session!!.order.toList())
  }

  @Test fun `son parça boyanınca resim biter, ipucu kazanılır, galeriye girer`() {
    val n = 89; start(UserState(tutorialDone = true, levels = mapOf(1 to Progress(count = n - 1))), mapOf(1 to (0 until n - 1).toList())); tap("play"); waitSession()
    val s = app.session!!; val r = s.level.regions[n - 1]; assertEquals(r.color, s.color)
    touch(r.label); rule.waitForIdle(); assertEquals(n, s.order.size); rule.waitUntil(10_000) { app.screen is Screen.Finish }; rule.waitForIdle()
    rule.onNodeWithTag("result_title").assertTextContains("Şakayık bitti"); assertEquals(5 + HINTS_PER_PICTURE, app.user.hints); assertTrue(app.isDone(1))
    tap("share"); assertNotNull(platform.shared); shot("bitis")
    if (shots != null) File(shots, "paylas.png").outputStream().use { platform.shared!!.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    tap("to_levels"); tap("tab_gallery"); rule.onNodeWithTag("gallery_1").assertIsDisplayed(); tap("gallery_1"); waitSession()
    tap("again"); rule.waitForIdle(); tap("confirm_yes"); rule.waitForIdle()
    assertTrue(app.screen is Screen.Paint); assertEquals(0, app.session!!.order.size); assertFalse(app.isDone(1))
  }

  @Test fun `ipucu yakınlaştırır ve hakkı bitince uyarır`() {
    start(UserState(tutorialDone = true, hints = 1)); tap("play"); waitSession()
    tap("hint"); rule.waitForIdle(); assertEquals(0, app.user.hints)
    tap("hint"); rule.waitForIdle(); rule.onNodeWithText(Tr.noHints).assertIsDisplayed(); shot("ipucu")
    tap("fit"); rule.waitForIdle()
  }

  @Test fun `uzun basınca o parçanın numarası seçilir`() {
    start(); tap("play"); waitSession(); val s = app.session!!; val r = s.level.regions.filter { it.color == 5 }.maxBy { it.radius }
    rule.onNodeWithTag("canvas").performTouchInput {
      val k = minOf(width / s.level.width.toFloat(), height / s.level.height.toFloat())
      down(Offset(width / 2f + (r.label.x - s.level.width / 2f) * k, height / 2f + (r.label.y - s.level.height / 2f) * k)); advanceEventTime(900); up()
    }
    rule.waitForIdle(); assertEquals(5, s.color); assertEquals(0, s.order.size)
  }

  @Test fun `menüden baştan başlanır, ayarlar uygulanır`() {
    start(UserState(tutorialDone = true, levels = mapOf(1 to Progress(count = 3))), mapOf(1 to listOf(0, 1, 2))); tap("play"); waitSession()
    tap("menu"); rule.waitForIdle(); shot("menu"); tap("menu_big"); assertTrue(app.settings.bigNumbers)
    tap("menu_restart"); rule.waitForIdle(); tap("confirm_yes"); rule.waitForIdle(); assertEquals(0, app.session!!.order.size); assertEquals("", platform.files.read("bolum-01.txt"))
    tap("back"); tap("tab_settings"); rule.onNodeWithTag("set_theme").performScrollTo(); tap("set_theme"); rule.waitForIdle(); tap("theme_dark"); assertEquals(ThemeMode.DARK, app.settings.theme)
    rule.waitForIdle(); rule.onNodeWithTag("set_lang").performScrollTo(); tap("set_lang"); rule.waitForIdle(); tap("lang_en"); rule.waitForIdle(); rule.onNodeWithText("Appearance").assertExists()
  }

  @Test fun `her bölüm listeden açılır`() {
    start()
    listOf(8, 50).forEach { n -> rule.onNodeWithTag("levels").performScrollToNode(hasTestTag("level_$n")); tap("level_$n"); waitSession(); assertEquals(n, app.session!!.level.no); tap("back"); rule.waitForIdle() }
  }

  private fun demo(): Pair<UserState, Map<Int, List<Int>>> {
    val l = akin.tual.model.Level.parse(7, File(levelDir, "B07.tual").readBytes()); val order = l.regions.sortedBy { (it.color * 7) % 19 * 1000 + it.index }.map { it.index }.take(96)
    val done = (1..6).associateWith { Progress(count = 999, doneAt = 1000L + it, finishes = 1) }; val d = platform.day
    return UserState(tutorialDone = true, last = 7, hints = 8, levels = done + (7 to Progress(count = 96)), days = (d - 3..d).toSet(), daily = setOf(d - 1, d - 2, d - 3)) to mapOf(7 to order)
  }

  private fun tour(prefix: String, u: UserState, o: Map<Int, List<Int>>) {
    start(u, o); rule.waitUntil(20_000) { app.previews[7] != null }; shot("$prefix-1-bolumler")
    tap("play"); waitSession(); shot("$prefix-2-boyama")
    rule.onNodeWithTag("canvas").performTouchInput { val c = center; down(0, c - Offset(60f, 60f)); down(1, c + Offset(60f, 60f)); for (i in 1..10) { updatePointerTo(0, c - Offset(60f + i * 16, 60f + i * 16)); updatePointerTo(1, c + Offset(60f + i * 16, 60f + i * 16)); move() }; up(0); up(1) }
    shot("$prefix-3-yakin"); tap("back"); rule.waitForIdle()
    tap("tab_daily"); shot("$prefix-4-gunun-resmi"); tap("tab_gallery"); rule.waitForIdle(); rule.waitUntil(10_000) { app.previews[6] != null }; shot("$prefix-5-galeri"); tap("tab_settings"); shot("$prefix-6-ayarlar")
  }
  @Test fun `ekran turu açık tema`() { val (u, o) = demo(); tour("acik", u, o) }
  @Test fun `ekran turu koyu tema ve İngilizce`() { val (u, o) = demo(); tour("koyu", u.copy(settings = Settings(theme = ThemeMode.DARK, lang = "en")), o) }
  @Test @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 1.3f) fun `küçük ekran ve büyük yazı`() { val (u, o) = demo(); tour("kucuk", u, o) }
}
