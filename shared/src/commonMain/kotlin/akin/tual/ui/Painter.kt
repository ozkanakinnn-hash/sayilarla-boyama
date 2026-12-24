package akin.tual.ui

import akin.tual.model.Level
import akin.tual.model.Stroke
import akin.tual.platform.frozen
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import kotlin.math.roundToInt

val PageInk = Color(0xFF34333D)
val PageLine = Color(0xFF85848F)

/** Sayfanın o anki halini tutar: beyaz zemin, parça çizgileri ve boyanmış parçalar. Numaraları [PaintCanvas] çizer. */
class Painter(val level: Level, private val art: ImageBitmap, private val scale: Float = 1f) {
  private val w = (level.width * scale).roundToInt(); private val h = (level.height * scale).roundToInt()
  private val work = ImageBitmap(w, h)
  private val canvas = Canvas(work).also { it.scale(scale, scale) }
  private val white = Paint().apply { color = Color.White }
  private val line = stroke(1.5f).apply { color = PageLine }
  private val shader = ImageShader(art)
  private val fill = Paint().apply { shader = this@Painter.shader }
  private val seam = stroke(3f).apply { shader = this@Painter.shader }
  private val colors = IntArray(level.regions.size)
  private var count = 0; private var wrong = 0

  /** Android'de hep aynı nesnedir; [version] her değişimde artar, çizenler onu okur. */
  var page = work; private set
  var version by mutableIntStateOf(0); private set

  init { reset(emptyList()) }

  private fun stroke(width: Float) = Paint().apply { style = PaintingStyle.Stroke; strokeWidth = width; strokeCap = StrokeCap.Round; strokeJoin = StrokeJoin.Round }

  fun reset(strokes: List<Stroke>) {
    colors.fill(-1); count = 0; wrong = 0
    canvas.drawRect(Rect(0f, 0f, level.width.toFloat(), level.height.toFloat()), white)
    level.arcs.forEach { canvas.drawPath(it.path, line) }
    paint(strokes)
  }

  /** Boyanmış parça yeniden boyanabilir; son renk geçerlidir. */
  fun paint(strokes: List<Stroke>) {
    for (s in strokes) {
      val r = level.regions[s.region]; val old = colors[s.region]
      if (old < 0) count++ else if (old != r.color) wrong--
      if (s.color != r.color) wrong++
      colors[s.region] = s.color; canvas.drawPath(r.path, tint(fill, r.color, s.color))
    }
    // iki yanı da boyanan sınırda çizgi kalmasın
    val fresh = strokes.mapTo(HashSet()) { it.region }
    for (a in level.arcs) if ((a.a in fresh || a.b in fresh) && (a.a < 0 || colors[a.a] >= 0) && (a.b < 0 || colors[a.b] >= 0)) {
      val side = if (a.a >= 0) a.a else a.b
      canvas.drawPath(a.path, tint(seam, level.regions[side].color, colors[side]))
    }
    if (count == level.regions.size && wrong == 0) canvas.drawPath(whole, tint(fill, 0, 0))
    page = work.frozen(); version++
  }

  private fun tint(paint: Paint, truth: Int, color: Int) = paint.apply { colorFilter = filter(truth, color) }

  private val filters = HashMap<Int, ColorFilter>()
  /** Yanlış renk: ışık-gölge ve fırça izi aynı kalır, parça seçilen renge kayar. Doğru renkte null. */
  fun filter(truth: Int, color: Int): ColorFilter? = if (truth == color) null else filters.getOrPut(truth * 256 + color) {
    val a = level.palette[truth]; val b = level.palette[color]
    ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
      1f, 0f, 0f, 0f, (b.red - a.red) * 255, 0f, 1f, 0f, 0f, (b.green - a.green) * 255, 0f, 0f, 1f, 0f, (b.blue - a.blue) * 255, 0f, 0f, 0f, 1f, 0f,
    )))
  }

  private val whole by lazy { androidx.compose.ui.graphics.Path().apply { addRect(Rect(0f, 0f, level.width.toFloat(), level.height.toFloat())) } }
}
