package akin.tual

import akin.tual.model.Progress
import akin.tual.model.Settings
import akin.tual.model.ThemeMode
import akin.tual.model.UserState
import akin.tual.model.AppJson
import akin.tual.model.Level
import akin.tual.model.Stroke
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
import androidx.compose.ui.test.onChild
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

/** Ekran testlerinin ortak kısmı. SHOTS=klasör verilirse her ekranın görüntüsü de yazılır. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
abstract class ScreenBase {
  @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
  protected val platform = FakePlatform(); protected lateinit var app: AppState
  protected val shots = System.getenv("SHOTS")

  @Before fun context() = initResources()

  protected var ads = FakeAds(); protected var time = 1_000_000_000L; protected val minute = 60_000L
  protected fun truth(n: Int) = Level.parse(n, File(levelDir, "B%02d.tual".format(n)).readBytes()).truth

  protected fun start(u: UserState = UserState(tutorialDone = true, freeTipDone = true, bareTipDone = true), orders: Map<Int, List<Int>> = emptyMap(), wrongs: Map<Int, String> = emptyMap()) {
    platform.files.write("user.json", AppJson.encodeToString(UserState.serializer(), u))
    orders.forEach { (n, o) -> platform.files.write("bolum-%02d.txt".format(n), o.joinToString(",")) }
    wrongs.forEach { (n, o) -> platform.files.write("bolum-%02d.txt".format(n), o) }
    rule.runOnUiThread {
      app = AppState(platform, CoroutineScope(Dispatchers.Main.immediate), Dispatchers.Main.immediate, ads) { time }; app.load()
      rule.activity.setContent { TualApp(app) }
    }
    rule.waitUntil(20_000) { app.infos.isNotEmpty() }; rule.waitForIdle()
  }
  protected fun tap(tag: String) = rule.onNodeWithTag(tag).performClick()
  protected fun waitSession() { rule.waitUntil(20_000) { app.session != null }; rule.waitForIdle() }
  protected fun shot(name: String) {
    if (shots == null) return
    rule.waitForIdle(); Thread.sleep(150); rule.waitForIdle()
    rule.runOnUiThread { val v = rule.activity.window.decorView as View; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(shots).mkdirs(); File(shots, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
  }
  /** Sayfadaki noktaya ekrandan dokunur (yakınlaştırma yokken). */
  protected fun touch(p: Offset) = rule.onNodeWithTag("canvas").performTouchInput {
    val l = app.session!!.level; val s = minOf(width / l.width.toFloat(), height / l.height.toFloat())
    down(Offset(width / 2f + (p.x - l.width / 2f) * s, height / 2f + (p.y - l.height / 2f) * s)); up()
  }
}

/** Akış testleri */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class ScreensTest : ScreenBase() {
  @Test fun `yardımlı bölümde doğru numara boyanır, yanlış numara uyarır, ilerleme saklanır`() {
    start(); tap("play"); waitSession()
    val s = app.session!!; val right = s.level.byColor[0].maxBy { it.radius }; val wrong = s.level.regions.filter { it.color != 0 }.maxBy { it.radius }
    touch(right.label); rule.waitForIdle()
    assertEquals(listOf(Stroke(right.index, 0)), s.order.toList()); assertTrue(Haptic.TICK in platform.haptics)
    touch(wrong.label); rule.waitForIdle()
    assertEquals(1, s.order.size); rule.onNodeWithText(Tr.wrongNumber(wrong.color + 1)).assertIsDisplayed()
    tap("back"); rule.waitForIdle()
    assertEquals("${right.index}", platform.files.read("bolum-01.txt"))
    tap("play"); waitSession()
    assertEquals(listOf(Stroke(right.index, 0)), app.session!!.order.toList())
  }

  @Test fun `ayarlardan gizlilik ve destek sayfası açılır`() {
    start(); tap("tab_settings"); rule.onNodeWithTag("set_privacy").performScrollTo().performClick(); rule.onNodeWithTag("set_support").performScrollTo().performClick()
    assertEquals(listOf(WEB + "gizlilik.html", WEB + "support.html"), platform.urls)
  }

  @Test fun `son parça boyanınca resim biter, ipucu kazanılır, galeriye girer`() {
    val n = 89; start(UserState(tutorialDone = true, freeTipDone = true, bareTipDone = true, levels = mapOf(1 to Progress(count = n - 1))), mapOf(1 to (0 until n - 1).toList())); tap("play"); waitSession()
    val s = app.session!!; val r = s.level.regions[n - 1]; assertEquals(r.color, s.color)
    touch(r.label); rule.waitForIdle(); assertEquals(n, s.order.size); rule.waitUntil(10_000) { app.screen is Screen.Finish }; rule.waitForIdle()
    rule.onNodeWithTag("result_title").assertTextContains("Şakayık bitti"); assertEquals(5 + HINTS_PER_PICTURE, app.user.hints); assertTrue(app.isDone(1))
    tap("share"); assertNotNull(platform.shared); shot("bitis")
    if (shots != null) File(shots, "paylas.png").outputStream().use { platform.shared!!.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    tap("to_levels"); tap("tab_gallery"); rule.onNodeWithTag("gallery_1").assertIsDisplayed(); tap("gallery_1"); waitSession()
    tap("again"); rule.waitForIdle(); tap("confirm_yes"); rule.waitForIdle()
    assertTrue(app.screen is Screen.Paint); assertEquals(0, app.session!!.order.size); assertFalse(app.isDone(1))
  }

  @Test fun `yardımsız bölümde yanlış renk boyanır, uyarı çıkmaz, renk kendiliğinden değişmez`() {
    start(UserState(tutorialDone = true, last = 4)); rule.waitForIdle(); tap("play"); waitSession(); rule.onNodeWithText(Tr.freeTip).assertIsDisplayed(); shot("yardimsiz-1-bos")
    val s = app.session!!; assertFalse(s.assisted); val r = s.level.regions.filter { it.color == 3 }.maxBy { it.radius }
    tap("color_1"); touch(r.label); rule.waitForIdle()
    assertEquals(listOf(Stroke(r.index, 1)), s.order.toList()); assertFalse(Haptic.WRONG in platform.haptics)
    tap("color_3"); touch(r.label); rule.waitForIdle() // üstüne doğrusunu sürer
    assertEquals(listOf(Stroke(r.index, 3)), s.order.toList()); assertEquals(3, s.color)
    val all = s.level.byColor[3].size; rule.onNodeWithTag("uses_3", true).onChild().assertTextContains("×${all - 1}")
    s.level.byColor[3].filter { it != r }.forEach { rule.runOnUiThread { app.fill(it) } }
    assertEquals(3, s.color); tap("back"); rule.waitForIdle(); assertEquals(s.order.joinToString(",") { "${it.region}" }, platform.files.read("bolum-04.txt"))
  }

  @Test fun `kaç yerde kullanılacağı 4 ile 20 arasında yazar, 21 ve sonrasında yazmaz`() {
    start()
    listOf(3 to false, 4 to true, 20 to true, 21 to false).forEach { (n, on) ->
      rule.runOnUiThread { app.open(n) }; waitSession(); val c = app.session!!.color
      if (on) rule.onNodeWithTag("uses_$c", true).assertExists() else rule.onNodeWithTag("uses_$c", true).assertDoesNotExist()
      if (n > 3) shot("sayac-$n"); tap("back"); rule.waitForIdle()
    }
  }

  @Test fun `kalan yer sayısı yanlışı ele vermez`() {
    start(); rule.runOnUiThread { app.open(4) }; waitSession(); val s = app.session!!; val before = s.uses()
    val wrong = s.level.byColor[3].first(); rule.runOnUiThread { s.color = 1; app.fill(wrong) }
    assertEquals(before[1] - 1, s.uses()[1]); assertEquals(before[3], s.uses()[3])
  }

  @Test fun `yanlışlar yüzdeyle bildirilir ve düzeltilebilir`() {
    val truth = truth(5); val n = truth.size; val bad = (0 until n - 1).filter { it % 9 == 0 }
    start(UserState(tutorialDone = true, last = 5, levels = mapOf(1 to Progress(9, 1, 1), 2 to Progress(9, 2, 1), 5 to Progress(count = n - 1))), wrongs = mapOf(5 to (0 until n - 1).joinToString(",") { if (it in bad) "$it:${(truth[it] + 4) % 17}" else "$it" }))
    rule.waitUntil(20_000) { app.previews[5] != null }; tap("play"); waitSession(); shot("yardimsiz-2-yanlisli")
    val s = app.session!!; val r = s.level.regions[n - 1]; tap("hint"); rule.waitForIdle(); tap("fit"); rule.waitForIdle()
    rule.runOnUiThread { s.color = r.color }; touch(r.label); rule.waitForIdle(); assertEquals(n, s.order.size); rule.waitUntil(10_000) { app.screen is Screen.Finish }; rule.waitForIdle()
    val score = (n - bad.size) * 100 / n; rule.onNodeWithTag("score").assertTextContains("%$score"); shot("yardimsiz-3-bitis")
    rule.onNodeWithTag("rate").assertIsDisplayed(); tap("rate"); assertEquals(1, platform.ratings); rule.waitForIdle(); rule.onNodeWithTag("rate").assertDoesNotExist()
    tap("fix"); rule.waitForIdle(); assertTrue(app.screen is Screen.Paint); assertEquals(n - bad.size, app.session!!.order.size); assertEquals(0, app.session!!.wrong)
  }

  @Test fun `reklamlar yalnız sırası gelince çıkar`() {
    start(UserState(tutorialDone = true, passed = 5, levels = mapOf(1 to Progress(88, 0, 0))), mapOf(1 to (0 until 88).toList())); assertEquals(1, ads.started)
    fun finishFirst() { tap("play"); waitSession(); rule.runOnUiThread { val s = app.session!!; s.level.regions.filter { !s.filled[it.index] }.forEach { r -> s.color = r.color; app.fill(r) }; app.finish(1) }; rule.waitForIdle(); tap("to_levels"); rule.waitForIdle() }
    finishFirst(); assertEquals(6, app.user.passed); assertTrue(ads.shown.isEmpty())
    ads.ready = false; finishFirst(); assertTrue(ads.shown.isEmpty())
    ads.ready = true; finishFirst(); assertEquals(listOf("bölüm"), ads.shown); assertEquals(8, app.user.lastAd)
    rule.runOnUiThread { app.onBackground(); app.onForeground() }; assertEquals(1, ads.shown.size) // hemen döndü
  }

  @Test fun `dönüş reklamı 5 dakikadan uzun ayrılınca çıkar, ilk açılışta ve paylaşım dönüşünde çıkmaz`() {
    fun trip(minutes: Int) = rule.runOnUiThread { app.onBackground(); time += minutes * minute; app.onForeground() }
    start(); rule.runOnUiThread { app.onForeground() }; assertTrue(ads.shown.isEmpty())
    rule.runOnUiThread { app.share(androidx.compose.ui.graphics.ImageBitmap(1, 1), "") }; trip(10); assertTrue(ads.shown.isEmpty())
    trip(4); assertTrue(ads.shown.isEmpty()); trip(5); assertEquals(listOf("dönüş"), ads.shown)
  }

  @Test fun `ipucu bitince reklam izleyen 3 ipucu alır, yarıda bırakan almaz`() {
    start(UserState(tutorialDone = true, freeTipDone = true, bareTipDone = true, hints = 0, last = 4)); tap("play"); waitSession()
    tap("hint"); rule.waitForIdle(); shot("ipucu-teklif"); ads.reward = false; tap("offer_watch"); rule.waitForIdle(); assertEquals(0, app.user.hints)
    ads.reward = true; ads.ready = false; tap("hint"); rule.waitForIdle(); tap("offer_watch"); rule.waitForIdle(); rule.onNodeWithText(Tr.adNotReady).assertIsDisplayed(); assertEquals(0, app.user.hints)
    ads.ready = true; tap("hint"); rule.waitForIdle(); tap("offer_watch"); rule.waitForIdle(); assertEquals(HINTS_PER_AD, app.user.hints)
    assertTrue("\"hints\":3" in platform.files.read("user.json")!!)
  }

  @Test fun `son 5 parça işaretlenir, ipucu ücretsiz olur`() {
    val n = truth(5).size
    start(UserState(tutorialDone = true, freeTipDone = true, bareTipDone = true, hints = 0, last = 5, levels = mapOf(5 to Progress(count = n - 6))), mapOf(5 to (6 until n).toList())); tap("play"); waitSession()
    val s = app.session!!; assertFalse(s.last); val r = s.level.regions.take(6).maxBy { it.radius }
    rule.runOnUiThread { s.color = r.color }; touch(r.label); rule.waitForIdle(); assertTrue(s.last); rule.onNodeWithText(Tr.lastParts).assertIsDisplayed(); shot("son-5")
    tap("hint"); rule.waitForIdle(); assertEquals(0, app.user.hints); assertTrue(ads.shown.isEmpty()); shot("son-5-yakin")
  }

  @Test fun `21 sonrasında sayılar menüden açılır`() {
    start(UserState(tutorialDone = true)); rule.runOnUiThread { app.open(21) }; waitSession(); rule.onNodeWithText(Tr.bareTip).assertIsDisplayed(); rule.onNodeWithTag("uses_0", true).assertDoesNotExist()
    tap("menu"); rule.waitForIdle(); tap("menu_counts"); rule.waitForIdle(); tap("menu_close"); rule.waitForIdle(); rule.onNodeWithTag("uses_0", true).assertExists(); assertTrue(app.settings.showCounts)
  }

  @Test fun `günün resmini bitiren günde bir kez 1 ipucu alır`() {
    start(); val no = app.daily(platform.day); tap("tab_daily"); rule.onNodeWithTag("daily_gift").performScrollTo().assertIsDisplayed()
    fun paint() = rule.runOnUiThread { val s = app.session!!; s.level.regions.forEach { r -> s.color = r.color; app.fill(r) }; app.finish(1) }
    rule.runOnUiThread { app.open(no) }; waitSession(); paint(); rule.waitForIdle(); assertEquals(5 + HINTS_PER_PICTURE + HINTS_PER_DAILY, app.user.hints); rule.onNodeWithText(Tr.hintsEarned(4), substring = true).assertExists()
    rule.runOnUiThread { app.restart() }; rule.waitForIdle(); paint(); assertEquals(5 + HINTS_PER_PICTURE + HINTS_PER_DAILY, app.user.hints)
  }

  @Test fun `ipucu yakınlaştırır ve reklamsız sürümde hakkı bitince uyarır`() {
    ads = FakeAds(enabled = false)
    start(UserState(tutorialDone = true, freeTipDone = true, bareTipDone = true, hints = 1)); tap("play"); waitSession()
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
    start(UserState(tutorialDone = true, freeTipDone = true, bareTipDone = true, levels = mapOf(1 to Progress(count = 3))), mapOf(1 to listOf(0, 1, 2))); tap("play"); waitSession()
    tap("menu"); rule.waitForIdle(); shot("menu"); tap("menu_big"); assertTrue(app.settings.bigNumbers)
    tap("menu_restart"); rule.waitForIdle(); tap("confirm_yes"); rule.waitForIdle(); assertEquals(0, app.session!!.order.size); assertEquals("", platform.files.read("bolum-01.txt"))
    tap("back"); tap("tab_settings"); rule.onNodeWithTag("set_theme").performScrollTo(); tap("set_theme"); rule.waitForIdle(); tap("theme_dark"); assertEquals(ThemeMode.DARK, app.settings.theme)
    rule.waitForIdle(); rule.onNodeWithTag("set_lang").performScrollTo(); tap("set_lang"); rule.waitForIdle(); tap("lang_en"); rule.waitForIdle(); rule.onNodeWithText("Appearance").assertExists()
  }

  @Test fun `her bölüm listeden açılır`() {
    start()
    listOf(8, 50).forEach { n -> rule.onNodeWithTag("levels").performScrollToNode(hasTestTag("level_$n")); tap("level_$n"); waitSession(); assertEquals(n, app.session!!.level.no); tap("back"); rule.waitForIdle() }
  }
}

/** Bütün ekranların turu; ayrı sınıf, iki sınıf yan yana koşar. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class TourTest : ScreenBase() {
  private fun demo(): Pair<UserState, Map<Int, List<Int>>> {
    val l = Level.parse(7, File(levelDir, "B07.tual").readBytes()); val order = l.regions.sortedBy { (it.color * 7) % 19 * 1000 + it.index }.map { it.index }.take(96)
    val done = (1..6).associateWith { Progress(count = 999, doneAt = 1000L + it, finishes = 1) }; val d = platform.day
    return UserState(tutorialDone = true, freeTipDone = true, bareTipDone = true, last = 7, hints = 8, levels = done + (7 to Progress(count = 96)), days = (d - 3..d).toSet(), daily = setOf(d - 1, d - 2, d - 3)) to mapOf(7 to order)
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
