package akin.tual.ui

import akin.tual.model.Level
import akin.tual.model.Region
import akin.tual.platform.frozen
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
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
  private val filled = BooleanArray(level.regions.size)
  private var count = 0

  /** Android'de hep aynı nesnedir; [version] her değişimde artar, çizenler onu okur. */
  var page = work; private set
  var version by mutableIntStateOf(0); private set

  init { reset(emptyList()) }

  private fun stroke(width: Float) = Paint().apply { style = PaintingStyle.Stroke; strokeWidth = width; strokeCap = StrokeCap.Round; strokeJoin = StrokeJoin.Round }

  fun reset(regions: List<Int>) {
    filled.fill(false); count = 0
    canvas.drawRect(Rect(0f, 0f, level.width.toFloat(), level.height.toFloat()), white)
    level.arcs.forEach { canvas.drawPath(it.path, line) }
    paint(regions)
  }

  fun paint(regions: List<Int>) {
    for (i in regions) if (!filled[i]) { filled[i] = true; count++; canvas.drawPath(level.regions[i].path, fill) }
    // iki yanı da boyanan sınırda çizgi kalmasın
    val fresh = regions.toHashSet()
    for (a in level.arcs) if ((a.a in fresh || a.b in fresh) && (a.a < 0 || filled[a.a]) && (a.b < 0 || filled[a.b])) canvas.drawPath(a.path, seam)
    if (count == level.regions.size) canvas.drawPath(whole, fill)
    page = work.frozen(); version++
  }

  fun paint(region: Region) = paint(listOf(region.index))

  private val whole by lazy { androidx.compose.ui.graphics.Path().apply { addRect(Rect(0f, 0f, level.width.toFloat(), level.height.toFloat())) } }
}
