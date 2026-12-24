package akin.tual

import akin.tual.model.AppJson
import akin.tual.model.Level
import akin.tual.model.LevelInfo
import akin.tual.model.Progress
import akin.tual.model.Region
import akin.tual.model.Settings
import akin.tual.model.UserState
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

enum class Tab { LEVELS, DAILY, GALLERY, SETTINGS }

sealed interface Screen {
  val no: Int
  data class Paint(override val no: Int) : Screen
  data class Finish(override val no: Int, val earned: Boolean) : Screen
  data class View(override val no: Int) : Screen
}

const val HINTS_PER_PICTURE = 3

private fun two(n: Int) = n.toString().padStart(2, '0')

/** Açık bölüm: parçalar, boyanan sıra ve sayfanın görüntüsü. */
class Session(val level: Level, val art: ImageBitmap, order: List<Int>) {
  val order = mutableStateListOf<Int>().also { it.addAll(order) }
  val filled = BooleanArray(level.regions.size).also { f -> order.forEach { f[it] = true } }
  val painter = Painter(level, art).also { if (order.isNotEmpty()) it.paint(order) }
  val left = mutableStateListOf<Int>().also { l -> level.byColor.forEach { c -> l.add(c.count { r -> !filled[r.index] }) } }
  var color by mutableStateOf(left.indexOfFirst { it > 0 }.coerceAtLeast(0))
  val total get() = level.regions.size
  val done get() = order.size == total

  fun fill(r: Region) { filled[r.index] = true; order.add(r.index); left[r.color] = left[r.color] - 1 }

  /** Bulunulan renkten sonra gelen, boyanacak yeri kalmış ilk renk */
  fun nextColor(): Int = (1..left.size).map { (color + it) % left.size }.firstOrNull { left[it] > 0 } ?: color

  fun clear() {
    order.clear(); filled.fill(false); painter.reset(emptyList())
    level.byColor.forEachIndexed { i, c -> left[i] = c.size }
    color = 0
  }
}

@OptIn(ExperimentalResourceApi::class)
class AppState(val platform: Platform, private val scope: CoroutineScope, private val work: CoroutineDispatcher = Dispatchers.Default) {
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
  fun tutorialSeen() { if (!user.tutorialDone) save(user.copy(tutorialDone = true)) }

  fun haptic(kind: Haptic) { if (settings.vibration) platform.haptic(kind) }
  private fun play(s: Sound) { if (settings.sound) platform.play(s) }

  // --- resimler ---
  /** [kind]: 'k' boyanmış, 'c' boş sayfa */
  suspend fun thumb(kind: Char, no: Int): ImageBitmap = thumbs.getOrPut("$kind$no") {
    val bytes = Res.readBytes("$DIR/$kind${two(no)}.webp"); withContext(work) { bytes.decodeToImageBitmap() }
  }
  fun cachedThumb(kind: Char, no: Int) = thumbs["$kind$no"]

  private suspend fun read(no: Int): Pair<Level, ImageBitmap> {
    val data = Res.readBytes("$DIR/B${two(no)}.tual"); val img = Res.readBytes("$DIR/B${two(no)}.webp")
    return withContext(work) { Level.parse(no, data) to img.decodeToImageBitmap() }
  }
  private fun orderOf(level: Level) = decodeOrder(platform.files.read(orderFile(level.no)), level.regions.size)

  suspend fun preview(no: Int) {
    val count = progress(no).count
    if (count == 0 || previews[no]?.first == count) return
    runCatching {
      val (level, art) = read(no); val order = orderOf(level)
      previews[no] = count to if (isDone(no)) art else withContext(work) { Painter(level, art, .6f).also { it.paint(order) }.page }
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

  fun back() {
    val s = session; flush()
    if (s != null && screen is Screen.Paint && s.order.isNotEmpty()) previews.remove(s.level.no)
    screen = null; session = null; opening?.cancel()
  }

  // --- boyama ---
  /** Parçayı boyar. Resim bittiyse true döner. */
  fun fill(r: Region): Boolean {
    val s = session ?: return false
    if (s.filled[r.index]) return false
    s.fill(r)
    haptic(Haptic.TICK); play(Sound.FILL)
    val no = s.level.no; val today = platform.today()
    user = user.copy(levels = user.levels + (no to progress(no).copy(count = s.order.size)), days = user.days + today)
    if (s.done) return true
    if (s.left[r.color] == 0) {
      haptic(Haptic.SUCCESS); play(Sound.COLOR)
      if (settings.autoNext) s.color = s.nextColor()
    }
    saving?.cancel(); saving = scope.launch { delay(400); flush() }
    return false
  }

  /** Bekleyen kaydı hemen yazar; uygulama arka plana geçerken de çağrılır. */
  fun flush() {
    saving?.cancel(); saving = null
    val s = session ?: return
    if (s.order.size == progress(s.level.no).count) platform.files.write(orderFile(s.level.no), encodeOrder(s.order))
    platform.files.write(USER, AppJson.encodeToString(UserState.serializer(), user))
  }

  fun finish(now: Long) {
    val s = session ?: return; val no = s.level.no; val p = progress(no); val first = p.finishes == 0; val today = platform.today()
    user = user.copy(
      levels = user.levels + (no to p.copy(count = s.total, doneAt = now, finishes = p.finishes + 1)),
      hints = user.hints + if (first) HINTS_PER_PICTURE else 0,
      daily = if (daily(today) == no) user.daily + today else user.daily,
    )
    flush(); previews.remove(no)
    haptic(Haptic.SUCCESS); play(Sound.FINISH)
    screen = Screen.Finish(no, first)
  }

  /** Bitmiş ya da yarım resmi boş haline döndürür ve açar. */
  fun restart() {
    val s = session ?: return; val no = s.level.no
    s.clear(); previews.remove(no)
    user = user.copy(levels = user.levels + (no to progress(no).copy(count = 0, doneAt = 0)), last = no)
    flush(); screen = Screen.Paint(no)
  }

  /** İpucu: seçili renkte kalan en büyük parça. İpucu yoksa null. */
  fun hint(): Region? {
    val s = session ?: return null
    if (user.hints <= 0) return null
    val r = s.level.byColor[s.color].filter { !s.filled[it.index] }.maxByOrNull { it.radius } ?: return null
    save(user.copy(hints = user.hints - 1))
    return r
  }

  private fun orderFile(no: Int) = "bolum-${two(no)}.txt"

  private companion object { const val USER = "user.json"; const val DIR = "files/bolum" }
}
