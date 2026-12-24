package akin.tual.ui

import akin.tual.Session
import akin.tual.model.Region
import akin.tual.model.Stroke as Painted
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as BitmapCanvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Sayfanın ekrandaki yeri: [zoom] 1 iken resim ekrana sığar, [center] ekranın ortasına gelen sayfa noktasıdır. */
class Viewport(val page: Size) {
  var size by mutableStateOf(IntSize.Zero)
  var zoom by mutableFloatStateOf(1f); private set
  var center by mutableStateOf(Offset(page.width / 2, page.height / 2)); private set
  val fit get() = if (size == IntSize.Zero) 1f else min(size.width / page.width, size.height / page.height)
  val scale get() = fit * zoom
  val origin get() = Offset(size.width / 2f - center.x * scale, size.height / 2f - center.y * scale)
  fun toPage(p: Offset) = (p - origin) / scale
  fun visible() = Rect(toPage(Offset.Zero), toPage(Offset(size.width.toFloat(), size.height.toFloat())))

  fun set(z: Float, c: Offset) {
    zoom = z.coerceIn(1f, MAX_ZOOM)
    val hw = size.width / 2f / scale; val hh = size.height / 2f / scale
    center = Offset(limit(c.x, hw, page.width), limit(c.y, hh, page.height))
  }
  /** Resim ekrandan büyükse kenarı aşılmaz, küçükse ortalanır. */
  private fun limit(v: Float, half: Float, full: Float) = if (half * 2 >= full) full / 2 else v.coerceIn(half, full - half)

  fun transform(at: Offset, pan: Offset, factor: Float) {
    val anchor = toPage(at - pan); val z = (zoom * factor).coerceIn(1f, MAX_ZOOM); val s = fit * z
    set(z, anchor - (at - Offset(size.width / 2f, size.height / 2f)) / s)
  }
  suspend fun animateTo(z: Float, c: Offset) {
    val z0 = zoom; val c0 = center
    Animatable(0f).animateTo(1f, tween(450, easing = FastOutSlowInEasing)) { set(z0 * (z / z0).pow(value), c0 + (c - c0) * value) }
  }
  companion object { const val MAX_ZOOM = 12f }
}

/** Dolan parça: renk dokunulan noktadan yayılır, sonra sayfaya işlenir. */
private class Spread(val region: Region, val color: Int, val at: Offset, val reach: Float) { var t by mutableFloatStateOf(0f) }

@Composable fun PaintCanvas(
  session: Session, view: Viewport, bigNumbers: Boolean, hint: Region?, description: String,
  modifier: Modifier = Modifier, onTap: (Offset, Float) -> Region?, onHold: (Offset) -> Unit,
) {
  val level = session.level; val density = LocalDensity.current.density
  val spreads = remember(session) { mutableStateListOf<Spread>() }
  val measurer = rememberTextMeasurer(0); val style = LocalType.current.number; val labels = remember(session, style) { HashMap<Int, TextLayoutResult>() }
  val art = remember(session) { ShaderBrush(ImageShader(session.art)) }
  val accent = LocalPalette.current.let { if (it.dark) LightPalette.accent else it.accent }
  val checks = remember { HashMap<Int, ShaderBrush>() }
  val tap by rememberUpdatedState(onTap); val hold by rememberUpdatedState(onHold)
  val fontScale = LocalDensity.current.fontScale

  /** Parçanın kenarı; ekranda küçük kalıyorsa çevresine bulunabilir bir halka da çizilir. */
  fun androidx.compose.ui.graphics.drawscope.DrawScope.mark(r: Region, s: Float) {
    drawPath(r.path, accent, style = Stroke(4 * density / s, join = StrokeJoin.Round))
    val half = max(r.bounds.width, r.bounds.height) / 2; if (half * s < 14 * density) drawCircle(accent, half + 14 * density / s, r.bounds.center, style = Stroke(3 * density / s))
  }

  // yalnızca dolan parça varken kare ister; boşta pil harcamaz
  LaunchedEffect(session) {
    snapshotFlow { spreads.isNotEmpty() }.collect { busy ->
      var last = 0L
      while (busy && spreads.isNotEmpty()) withFrameMillis { now ->
        val dt = if (last == 0L) 16L else (now - last).coerceAtMost(40); last = now
        spreads.forEach { it.t = min(1f, it.t + dt / 260f) }
        val done = spreads.filter { it.t >= 1f }
        if (done.isNotEmpty()) { session.painter.paint(done.map { Painted(it.region.index, it.color) }); spreads.removeAll(done) }
      }
    }
  }

  Canvas(
    modifier.fillMaxSize().clipToBounds().testTag("canvas").semantics { contentDescription = description }
      .onSizeChanged { view.size = it; view.set(view.zoom, view.center) }
      .pointerInput(session) {
        awaitEachGesture {
          val down = awaitFirstDown(); val slop = viewConfiguration.touchSlop; var moved = false; var pan = Offset.Zero; var many = false; var held = false
          while (true) {
            val e = if (!moved && !many && !held) withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { awaitPointerEvent() } else awaitPointerEvent()
            if (e == null) { held = true; hold(view.toPage(down.position)); continue }
            val pressed = e.changes.count { it.pressed }
            if (pressed > 1) many = true
            if (pressed == 0) break
            pan += e.calculatePan()
            if (!moved && (many || pan.getDistance() > slop)) moved = true
            if (moved) {
              val c = e.calculateCentroid(false).let { if (it == Offset.Unspecified) e.changes.first().position else it }
              view.transform(c, e.calculatePan(), e.calculateZoom())
              e.changes.forEach { if (it.positionChanged()) it.consume() }
            }
          }
          if (!moved && !many && !held) {
            val p = view.toPage(down.position)
            tap(p, 18 * density / view.scale)?.let { r ->
              val b = r.bounds; val at = Offset(p.x.coerceIn(b.left, b.right), p.y.coerceIn(b.top, b.bottom))
              spreads.add(Spread(r, session.colors[r.index], at, listOf(b.topLeft, b.topRight, b.bottomLeft, b.bottomRight).maxOf { (it - at).getDistance() }))
            }
          }
        }
      },
  ) {
    if (view.size == IntSize.Zero) return@Canvas
    val s = view.scale; val o = view.origin; val seen = view.visible(); session.order.size; session.painter.version
    val page = session.painter.page
    withTransform({ translate(o.x, o.y); scale(s, s, Offset.Zero) }) {
      drawImage(page, filterQuality = if (s < .9f) FilterQuality.Medium else FilterQuality.Low)
      if (session.assisted && session.left[session.color] > 0) {
        val step = log2(5.5f * density / s).roundToInt().coerceIn(0, 6)
        val brush = checks.getOrPut(step) { checker(1 shl step, accent.copy(alpha = .30f)) }
        for (r in level.byColor[session.color]) if (!session.filled[r.index] && r.bounds.overlaps(seen)) { drawPath(r.path, accent.copy(alpha = .13f)); drawPath(r.path, brush) }
      }
      if (hint != null && !session.filled[hint.index]) mark(hint, s)
      if (session.last && !session.assisted) level.regions.forEach { if (!session.filled[it.index] && it != hint) mark(it, s) }
      if (s > 1.25f) { // yakında çizgiler vektörden: her büyütmede keskin
        val line = Stroke(1.05f * density / s.coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        for (a in level.arcs) if (a.bounds.overlaps(seen) && ((a.a >= 0 && !session.filled[a.a]) || (a.b >= 0 && !session.filled[a.b]))) drawPath(a.path, PageLine, style = line)
      }
      for (f in spreads) {
        val e = FastOutSlowInEasing.transform(f.t); val circle = Path().apply { addOval(Rect(f.at, max(1f, f.reach * e * 1.05f))) }
        clipPath(circle) { drawPath(f.region.path, art, colorFilter = session.painter.filter(f.region.color, f.color)) }
      }
    }
    // numaralar: parçaya sığıyorsa görünür, yakınlaştıkça küçük parçalarınki de çıkar
    val low = (if (bigNumbers) 9f else 7f) * density; val high = (if (bigNumbers) 30f else 21f) * density; val k = if (bigNumbers) 1.5f else 1.12f; val base = 17 * density * fontScale
    for (r in level.regions) {
      if (session.filled[r.index]) continue
      val h = min(high, r.radius * s * k)
      if (h < low) continue
      val p = r.label * s + o
      if (p.x < -h || p.y < -h || p.x > size.width + h || p.y > size.height + h) continue
      val t = labels.getOrPut(r.color) { measurer.measure("${r.color + 1}", style) }; val z = h / base
      withTransform({ translate(p.x - t.size.width * z / 2, p.y - t.size.height * z / 2); scale(z, z, Offset.Zero) }) { drawText(t, PageInk) }
    }
  }
}

private fun checker(cell: Int, color: androidx.compose.ui.graphics.Color): ShaderBrush {
  val b = ImageBitmap(cell * 2, cell * 2); val c = BitmapCanvas(b); val p = Paint().apply { this.color = color; isAntiAlias = false }; val f = cell.toFloat()
  c.drawRect(Rect(0f, 0f, f, f), p); c.drawRect(Rect(f, f, 2 * f, 2 * f), p)
  return ShaderBrush(ImageShader(b, TileMode.Repeated, TileMode.Repeated))
}
