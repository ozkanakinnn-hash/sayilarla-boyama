package akin.tual

import akin.tual.ads.AdPlan
import akin.tual.ads.AdProvider
import akin.tual.ads.NoAds
import akin.tual.model.AppJson
import akin.tual.model.Level
import akin.tual.model.LevelInfo
import akin.tual.model.Progress
import akin.tual.model.Region
import akin.tual.model.Settings
import akin.tual.model.Stroke
import akin.tual.model.UserState
import akin.tual.model.accuracy
import akin.tual.model.assisted
import akin.tual.model.counted
import akin.tual.model.dailyLevel
import akin.tual.model.decodeOrder
import akin.tual.model.encodeOrder
import akin.tual.platform.Haptic
import akin.tual.platform.Platform
import akin.tual.platform.Sound
import akin.tual.resources.Res
import akin.tual.ui.Painter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

enum class Tab { LEVELS, DAILY, GALLERY, SETTINGS }

sealed interface Screen {
  val no: Int
  data class Paint(override val no: Int) : Screen
  /** [earned]: bu bitirişle kazanılan ipucu */
  data class Finish(override val no: Int, val earned: Int) : Screen
  data class View(override val no: Int) : Screen
}

const val HINTS_PER_PICTURE = 3
/** Ödüllü reklam izleyene ve günün resmini bitirene verilen ipucu */
const val HINTS_PER_AD = 3
const val HINTS_PER_DAILY = 1
/** Son bu kadar parçanın yeri kendiliğinden gösterilir, ipucu da ücretsizdir: resim tek küçük parçada takılmasın */
const val LAST_PARTS = 5

@OptIn(ExperimentalTime::class) fun nowMs() = Clock.System.now().toEpochMilliseconds()
private fun two(n: Int) = n.toString().padStart(2, '0')

/** Gizlilik ve destek sayfalarının adresi (store/web) */
const val WEB = "https://ozkanakinnn-hash.github.io/Butcee/tual/"
/** Puanlama düğmesi bu kadar farklı bölüm bitince çıkar */
const val RATE_AFTER = 3

/** Açık bölüm: parçalar, boyanan sıra ve sayfanın görüntüsü. */
class Session(val level: Level, val art: ImageBitmap, order: List<Stroke>) {
  val order = mutableStateListOf<Stroke>().also { it.addAll(order) }
  val filled = BooleanArray(level.regions.size).also { f -> order.forEach { f[it.region] = true } }
  /** Parçanın boyandığı renk; boşsa -1 */
  val colors = IntArray(level.regions.size) { -1 }.also { c -> order.forEach { c[it.region] = it.color } }
  val painter = Painter(level, art).also { if (order.isNotEmpty()) it.paint(order) }
  /** Her numaradan kalan boş parça sayısı */
  val left = mutableStateListOf<Int>().also { l -> level.byColor.forEach { c -> l.add(c.count { r -> !filled[r.index] }) } }
  val assisted = assisted(level.no); val counted = counted(level.no)
  var color by mutableStateOf(if (assisted) left.indexOfFirst { it > 0 }.coerceAtLeast(0) else order.lastOrNull()?.color ?: 0)
  /** Renklerin daha kaç yerde kullanılacağı: numaranın parça sayısından o renkle yapılan boyamalar düşülür. Yanlış yere sürülen de sayılır, yani yanlışı söylemez. */
  fun uses() = IntArray(level.palette.size) { level.byColor[it].size }.also { u -> order.forEach { s -> if (u[s.color] > 0) u[s.color]-- } }
  val total get() = level.regions.size
  val done get() = order.size == total
  val last get() = !done && total - order.size <= LAST_PARTS
  /** Oyuncunun boyadığı haliyle bitmiş resim */
  val picture: ImageBitmap get() = if (wrong == 0) art else painter.page
  val wrong get() = order.count { it.color != level.truth[it.region] }

  fun fill(r: Region) {
    if (filled[r.index]) order.removeAll { it.region == r.index } else left[r.color] = left[r.color] - 1
    filled[r.index] = true; colors[r.index] = color; order.add(Stroke(r.index, color))
  }

  /** Bulunulan renkten sonra gelen, boyanacak yeri kalmış ilk renk */
  fun nextColor(): Int = (1..left.size).map { (color + it) % left.size }.firstOrNull { left[it] > 0 } ?: color

  /** Sayfayı yalnız [keep] boyanmış olacak biçimde yeniden kurar. */
  fun reset(keep: List<Stroke> = emptyList()) {
    order.clear(); order.addAll(keep); filled.fill(false); colors.fill(-1)
    keep.forEach { filled[it.region] = true; colors[it.region] = it.color }
    painter.reset(keep)
    level.byColor.forEachIndexed { i, c -> left[i] = c.count { !filled[it.index] } }
    color = left.indexOfFirst { it > 0 }.coerceAtLeast(0)
  }
}

@OptIn(ExperimentalResourceApi::class)
class AppState(val platform: Platform, private val scope: CoroutineScope, private val work: CoroutineDispatcher = Dispatchers.Default, val ads: AdProvider = NoAds, private val clock: () -> Long = ::nowMs) {
  var user by mutableStateOf(UserState()); private set
  var infos by mutableStateOf<List<LevelInfo>>(emptyList()); private set
  var tab by mutableStateOf(Tab.LEVELS)
  var screen by mutableStateOf<Screen?>(null); private set
  var session by mutableStateOf<Session?>(null); private set
  var failed by mutableStateOf(false); private set
  /** Yarım bölümlerin küçük resimleri: bölüm → (boyanan parça sayısı, resim) */
  val previews = mutableStateMapOf<Int, Pair<Int, ImageBitmap>>()
  private val thumbs = mutableStateMapOf<String, ImageBitmap>()
  private var opening: Job? = null; private var saving: Job? = null

  val settings get() = user.settings
  val strings: Strings get() = stringsFor(settings.lang ?: platform.languageCode)
  fun name(no: Int) = strings.levelNames[no - 1]
  fun info(no: Int) = infos[no - 1]
  fun progress(no: Int) = user.levels[no] ?: Progress()
  fun isDone(no: Int) = progress(no).doneAt > 0
  fun percent(no: Int): Int { val n = info(no).parca; val c = progress(no).count; return if (c >= n) 100 else (c * 100 / n).coerceAtLeast(if (c > 0) 1 else 0) }
  fun accuracy(no: Int) = accuracy(info(no).parca, progress(no).wrong)
  val doneLevels get() = user.levels.filter { it.value.doneAt > 0 }.entries.sortedByDescending { it.value.doneAt }.map { it.key }
  /** Ana ekranın büyük kartı: son açılan bitmemiş bölüm, yoksa sıradaki */
  val current: Int get() = user.last.takeIf { !isDone(it) } ?: infos.firstOrNull { !isDone(it.no) }?.no ?: user.last
  fun daily(day: Int) = dailyLevel(day, infos.size)

  fun load() {
    platform.files.read(USER)?.let { t -> runCatching { AppJson.decodeFromString(UserState.serializer(), t) }.onSuccess { user = it } }
    scope.launch {
      infos = AppJson.decodeFromString(ListSerializer(LevelInfo.serializer()), Res.readBytes("$DIR/liste.json").decodeToString())
      Sound.entries.forEach { s -> runCatching { platform.loadSound(s, Res.readBytes("files/ses/${s.file}.wav")) } }
    }
  }

  private fun save(u: UserState) { user = u; platform.files.write(USER, AppJson.encodeToString(UserState.serializer(), u)) }
  fun update(change: (Settings) -> Settings) = save(user.copy(settings = change(settings)))
  /** Renklerin altında kaç yer kaldığı yazsın mı */
  fun counts(s: Session) = s.counted || !s.assisted && settings.showCounts
  /** Bölümün ilk açıklaması; görüldüyse null */
  fun tip(s: Session) = when { s.assisted -> strings.tutorial.takeIf { !user.tutorialDone }; counts(s) -> strings.freeTip.takeIf { !user.freeTipDone }; else -> strings.bareTip.takeIf { !user.bareTipDone } }
  fun tipSeen(s: Session) { if (tip(s) != null) save(when { s.assisted -> user.copy(tutorialDone = true); counts(s) -> user.copy(freeTipDone = true); else -> user.copy(bareTipDone = true) }) }

  fun haptic(kind: Haptic) { if (settings.vibration) platform.haptic(kind) }
  private fun play(s: Sound) { if (settings.sound) platform.play(s) }

  // --- resimler ---
  /** [kind]: 'k' boyanmış, 'c' boş sayfa */
  suspend fun thumb(kind: Char, no: Int): ImageBitmap = thumbs.getOrPut("$kind$no") {
    val bytes = Res.readBytes("$DIR/$kind${two(no)}.webp"); withContext(work) { bytes.decodeToImageBitmap() }
  }
  fun cachedThumb(kind: Char, no: Int) = thumbs["$kind$no"]
  /** Yanlışı olan bitmiş resmin küçüğü: oyuncunun boyadığı haliyle */
  suspend fun ownThumb(no: Int): ImageBitmap = thumbs.getOrPut(ownKey(no)) { val (level, art) = read(no); val o = orderOf(level); withContext(work) { Painter(level, art, .3f).also { it.paint(o) }.page } }
  fun cachedOwnThumb(no: Int) = thumbs[ownKey(no)]
  private fun ownKey(no: Int) = "o$no-${progress(no).doneAt}"

  private suspend fun read(no: Int): Pair<Level, ImageBitmap> {
    val data = Res.readBytes("$DIR/B${two(no)}.tual"); val img = Res.readBytes("$DIR/B${two(no)}.webp")
    return withContext(work) { Level.parse(no, data) to img.decodeToImageBitmap() }
  }
  private fun orderOf(level: Level) = decodeOrder(platform.files.read(orderFile(level.no)), level.truth, level.palette.size)

  suspend fun preview(no: Int) {
    val count = progress(no).count
    if (count == 0 || previews[no]?.first == count) return
    runCatching {
      val (level, art) = read(no); val order = orderOf(level)
      previews[no] = count to if (isDone(no) && progress(no).wrong == 0) art else withContext(work) { Painter(level, art, .6f).also { it.paint(order) }.page }
    }
  }

  // --- gezinme ---
  fun open(no: Int) { if (isDone(no)) show(Screen.View(no)) else show(Screen.Paint(no)) }

  private fun show(s: Screen) {
    val keep = session?.level?.no == s.no
    screen = s; failed = false
    if (s is Screen.Paint && user.last != s.no) save(user.copy(last = s.no))
    if (keep) return
    session = null; opening?.cancel()
    opening = scope.launch {
      runCatching {
        val (level, art) = read(s.no); val order = orderOf(level)
        withContext(work) { Session(level, art, order) }
      }.onSuccess { session = it }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; failed = true }
    }
  }
  fun retry() { screen?.let(::show) }

  /** Geri: bitiş ekranından çıkmak da bölüm geçişi sayılır. */
  fun back() = if (screen is Screen.Finish) leaveFinish(null) else close()

  private fun close() {
    val s = session; flush()
    if (s != null && screen is Screen.Paint && s.order.isNotEmpty()) previews.remove(s.level.no)
    screen = null; session = null; opening?.cancel()
  }

  // --- boyama ---
  /** Parçayı seçili renge boyar; yardımsız bölümde yanlış renk de olur, boyanmış parçanın rengi de değişir. Resim bittiyse true döner. */
  fun fill(r: Region): Boolean {
    val s = session ?: return false
    if (s.filled[r.index] && (s.assisted || s.colors[r.index] == s.color)) return false
    s.fill(r)
    haptic(Haptic.TICK); play(Sound.FILL)
    val no = s.level.no; val today = platform.today()
    user = user.copy(levels = user.levels + (no to progress(no).copy(count = s.order.size)), days = user.days + today)
    if (s.done) return true
    if (s.assisted && s.left[r.color] == 0) { haptic(Haptic.SUCCESS); play(Sound.COLOR); s.color = s.nextColor() }
    saving?.cancel(); saving = scope.launch { delay(400); flush() }
    return false
  }

  /** Bekleyen kaydı hemen yazar; uygulama arka plana geçerken de çağrılır. */
  fun flush() {
    saving?.cancel(); saving = null
    val s = session ?: return
    if (s.order.size == progress(s.level.no).count) platform.files.write(orderFile(s.level.no), encodeOrder(s.order, s.level.truth))
    platform.files.write(USER, AppJson.encodeToString(UserState.serializer(), user))
  }

  fun finish(now: Long) {
    val s = session ?: return; val no = s.level.no; val p = progress(no); val today = platform.today()
    val daily = daily(today) == no; val earned = (if (p.finishes == 0) HINTS_PER_PICTURE else 0) + if (daily && today !in user.daily) HINTS_PER_DAILY else 0
    user = user.copy(
      levels = user.levels + (no to p.copy(count = s.total, doneAt = now, finishes = p.finishes + 1, wrong = s.wrong)),
      hints = user.hints + earned,
      daily = if (daily) user.daily + today else user.daily,
    )
    flush(); previews.remove(no)
    haptic(Haptic.SUCCESS); play(Sound.FINISH)
    screen = Screen.Finish(no, earned)
  }

  /** Bitiş ekranından sıradaki bölüme ya da listeye geçer; sırası geldiyse geçişin üstüne tam ekran reklam açılır. */
  fun leaveFinish(next: Int?) {
    if (screen !is Screen.Finish) return
    val n = user.passed + 1
    save(user.copy(passed = n))
    if (next != null) open(next) else close()
    if (!user.adFree && AdPlan.interstitialDue(n, user.lastAd, clock(), lastAdAt) && ads.showInterstitial()) { lastAdAt = clock(); save(user.copy(lastAd = n)) }
  }

  /** Bitmiş ya da yarım resmi boş haline döndürür ve açar. */
  fun restart() = repaint(emptyList())
  /** Yanlış boyanan parçaları boşaltıp boyamaya döner. */
  fun fixMistakes() { val s = session ?: return; repaint(s.order.filter { it.color == s.level.truth[it.region] }) }

  private fun repaint(keep: List<Stroke>) {
    val s = session ?: return; val no = s.level.no
    s.reset(keep); previews.remove(no)
    user = user.copy(levels = user.levels + (no to progress(no).copy(count = keep.size, doneAt = 0, wrong = 0)), last = no)
    flush(); screen = Screen.Paint(no)
  }

  // --- reklam ve puanlama ---
  private var lastAdAt = 0L; private var awaySince = 0L; private var away = false; private var ownTrip = false

  fun onBackground() { flush(); away = true; awaySince = clock() }
  /** Arka plandan dönüş: yeterince uzun ayrı kalındıysa reklam çıkar. Paylaşma ya da puanlama için bizim açtığımız sayfadan dönüşte reklam çıkmaz. */
  fun onForeground() {
    val back = away && !ownTrip
    if (away) ownTrip = false
    away = false
    if (back && !user.adFree && AdPlan.appOpenDue(clock(), awaySince, lastAdAt) && ads.showAppOpen()) lastAdAt = clock()
  }

  /** İpucu için ödüllü reklam açar; hazır değilse false. */
  fun watchForHints() = ads.showRewarded { lastAdAt = clock(); save(user.copy(hints = user.hints + HINTS_PER_AD)) }

  fun share(image: ImageBitmap, text: String) { ownTrip = true; platform.shareImage(image, text) }

  val showRate get() = platform.canRate && !user.rated && user.levels.count { it.value.finishes > 0 } >= RATE_AFTER
  fun openPrivacy(lang: String) = visit(if (lang == "tr") "gizlilik.html" else "privacy-policy.html")
  fun openSupport() = visit("support.html")
  private fun visit(page: String) { ownTrip = true; platform.openUrl(WEB + page) }
  fun rate() { ownTrip = true; save(user.copy(rated = true)); platform.openRating() }

  /** Son parçalarda ücretsizdir. İpucu: seçili numaradan kalan en büyük boş parça, o numara bittiyse herhangi bir boş parça. İpucu yoksa null. */
  fun hint(): Region? {
    val s = session ?: return null
    if (user.hints <= 0 && !s.last) return null
    val r = s.level.byColor[s.color].filter { !s.filled[it.index] }.maxByOrNull { it.radius }
      ?: s.level.regions.filter { !s.filled[it.index] }.maxByOrNull { it.radius } ?: return null
    if (!s.last) save(user.copy(hints = user.hints - 1))
    return r
  }

  private fun orderFile(no: Int) = "bolum-${two(no)}.txt"

  private companion object { const val USER = "user.json"; const val DIR = "files/bolum" }
}
