package akin.tual.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import kotlin.math.max
import kotlin.math.min

/** İki komşu parçanın ortak sınırı. [xy]: x0,y0,x1,y1,… */
class Arc(val xy: FloatArray) {
  val bounds = boundsOf(listOf(xy))
  /** Yayın iki yanındaki parçalar; resim kenarında -1. */
  var a = -1; var b = -1
  val path: Path by lazy { Path().apply { moveTo(xy[0], xy[1]); for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1]) } }
}

/** Boyanacak tek parça. [color] sıfırdan başlar; ekranda bir fazlası yazar. */
class Region(val index: Int, val color: Int, val label: Offset, val radius: Float, val loops: List<FloatArray>) {
  val bounds = boundsOf(loops)
  val path: Path by lazy {
    Path().apply {
      fillType = PathFillType.EvenOdd
      loops.forEach { p -> moveTo(p[0], p[1]); for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1]); close() }
    }
  }

  fun contains(p: Offset): Boolean {
    if (!bounds.contains(p)) return false
    var inside = false
    for (l in loops) {
      var j = l.size - 2
      for (i in l.indices step 2) {
        val yi = l[i + 1]; val yj = l[j + 1]
        if ((yi > p.y) != (yj > p.y) && p.x < (l[j] - l[i]) * (p.y - yi) / (yj - yi) + l[i]) inside = !inside
        j = i
      }
    }
    return inside
  }
}

class Level(val no: Int, val width: Int, val height: Int, val palette: List<Color>, val arcs: List<Arc>, val regions: List<Region>) {
  val byColor: List<List<Region>> = List(palette.size) { c -> regions.filter { it.color == c } }

  fun regionAt(p: Offset): Region? = regions.firstOrNull { it.contains(p) }

  /** Parmağın altındaki parça; küçük parçalarda [reach] kadar yakındaki [color] numaralı, boyanmamış parça da sayılır. */
  fun pick(p: Offset, color: Int, filled: BooleanArray, reach: Float): Region? {
    val hit = regionAt(p)
    if (hit != null && hit.color == color && !filled[hit.index]) return hit
    var best: Region? = null; var bestD = reach * reach
    for (r in byColor[color]) {
      if (filled[r.index] || !r.bounds.inflate(reach).contains(p)) continue
      for (l in r.loops) for (i in l.indices step 2) {
        val dx = l[i] - p.x; val dy = l[i + 1] - p.y; val d = dx * dx + dy * dy
        if (d < bestD) { bestD = d; best = r }
      }
    }
    return best ?: hit
  }

  /**
   * Yardımsız bölümde boyanacak parça: parmağın altındaki. Parmaktan küçük, boş bir parça [reach] kadar yakındaysa o sayılır
   * (önce seçili numaradaki). Boyanmış parça da döner: üstüne başka renk sürülebilir.
   */
  fun pickFree(p: Offset, color: Int, filled: BooleanArray, reach: Float): Region? {
    val hit = regionAt(p)
    if (hit != null && !filled[hit.index] && hit.color == color) return hit
    var best: Region? = null; var bestD = Float.MAX_VALUE
    for (r in regions) {
      if (filled[r.index] || r.radius > reach || !r.bounds.inflate(reach).contains(p)) continue
      if (r.color != color && hit != null && !filled[hit.index]) continue
      for (l in r.loops) for (i in l.indices step 2) {
        val dx = l[i] - p.x; val dy = l[i + 1] - p.y; val d = dx * dx + dy * dy + if (r.color == color) 0f else reach * reach
        if (d < bestD && dx * dx + dy * dy < reach * reach) { bestD = d; best = r }
      }
    }
    return best ?: hit
  }

  /** Parçaların numaraları, parça sırasıyla */
  val truth: List<Int> = regions.map { it.color }

  companion object {
    /** `arac/paketle.py` çıktısını okur; koordinatlar çeyrek pikseldir. */
    fun parse(no: Int, data: ByteArray): Level {
      require(data.size > 3 && data[0] == 'T'.code.toByte() && data[1] == 'U'.code.toByte() && data[2] == '1'.code.toByte()) { "Bölüm dosyası bozuk: $no" }
      var p = 3
      fun u(): Int { var v = 0; var s = 0; while (true) { val b = data[p++].toInt(); v = v or ((b and 127) shl s); if (b >= 0) return v; s += 7 } }
      fun z(): Int { val v = u(); return (v ushr 1) xor -(v and 1) }
      val w = u(); val h = u()
      val palette = List(u()) { Color(data[p++].toInt() and 255, data[p++].toInt() and 255, data[p++].toInt() and 255) }
      val arcs = List(u()) {
        val n = u(); var x = 0; var y = 0; val xy = FloatArray(n * 2)
        for (i in 0 until n) { x += z(); y += z(); xy[i * 2] = x / 4f; xy[i * 2 + 1] = y / 4f }
        Arc(xy)
      }
      val regions = List(u()) { index ->
        val color = u(); val label = Offset(u() / 4f, u() / 4f); val radius = u() / 4f
        val loops = List(u()) {
          val refs = IntArray(u()) { u() }; var size = 0
          for (r in refs) size += arcs[r shr 1].xy.size - 2
          val out = FloatArray(size); var o = 0
          for (r in refs) {
            val arc = arcs[r shr 1]; val xy = arc.xy; val n = xy.size / 2
            if (arc.a < 0) arc.a = index else if (arc.a != index) arc.b = index
            for (i in 0 until n - 1) { val k = if (r and 1 == 0) i else n - 1 - i; out[o++] = xy[k * 2]; out[o++] = xy[k * 2 + 1] }
          }
          out
        }
        Region(index, color, label, radius, loops)
      }
      return Level(no, w, h, palette, arcs, regions)
    }
  }
}

private fun boundsOf(loops: List<FloatArray>): Rect {
  var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
  for (p in loops) for (i in p.indices step 2) { l = min(l, p[i]); r = max(r, p[i]); t = min(t, p[i + 1]); b = max(b, p[i + 1]) }
  return Rect(l, t, r, b)
}
