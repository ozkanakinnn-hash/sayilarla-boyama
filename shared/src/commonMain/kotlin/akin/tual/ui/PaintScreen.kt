package akin.tual.ui

import akin.tual.AppState
import akin.tual.LAST_PARTS
import akin.tual.LocalStrings
import akin.tual.Screen
import akin.tual.Session
import akin.tual.model.Region
import akin.tual.model.Stroke as Painted
import akin.tual.model.assisted
import akin.tual.platform.Haptic
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextPainter
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class) private fun now() = Clock.System.now().toEpochMilliseconds()

@Composable fun PaintScreen(app: AppState, no: Int) {
  val p = LocalPalette.current; val t = LocalStrings.current; val type = LocalType.current; val s = app.session
  var menu by remember { mutableStateOf(false) }; var ask by remember { mutableStateOf(false) }; var peek by remember { mutableStateOf(false) }; var offer by remember { mutableStateOf(false) }
  var note by remember { mutableStateOf<String?>(null) }; var noteId by remember { mutableIntStateOf(0) }
  fun say(text: String) { note = text; noteId++ }
  LaunchedEffect(noteId) { if (note != null) { delay(2600); note = null } }

  Box(Modifier.fillMaxSize().background(p.bg)) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
      val percent = if (s == null) app.percent(no) else if (s.order.size == 0) 0 else (s.order.size * 100 / s.total).coerceAtLeast(1)
      Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        RoundButton(Icons.Back, t.back, "back") { app.back() }
        Column(Modifier.weight(1f)) {
          Row { Text("$no. ${app.name(no)}", type.label, Modifier.weight(1f), maxLines = 1); Text(t.percent(percent), type.label, Modifier.testTag("percent")) }
          Bar(percent / 100f, Modifier.padding(top = 6.dp).fillMaxWidth().height(8.dp))
        }
        RoundButton(Icons.Menu, t.menu, "menu") { menu = true }
      }
      when {
        app.failed -> Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
          Text(t.loadError, type.h2); Spacer(Modifier.size(16.dp)); BigButton(t.retry, "retry") { app.retry() }
        }
        s == null -> Box(Modifier.weight(1f).fillMaxWidth().background(p.soft), Alignment.Center) { Thumb(app, no, Modifier.fillMaxWidth().aspectRatio(1248f / 1824), blank = true) }
        else -> PaintArea(app, s, Modifier.weight(1f), ::say, note) { offer = true }
      }
    }
    if (peek && s != null) Box(Modifier.fillMaxSize().background(Color(0xE612101D)).clickable(remember { MutableInteractionSource() }, null) { peek = false }.testTag("peek"), Alignment.Center) {
      Image(s.art, null, Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp).clip(RoundedCornerShape(20.dp)), contentScale = ContentScale.Fit)
    }
    Sheet(menu, { menu = false }) {
      val set = app.settings
      Text(t.menuTitle, type.h2, Modifier.padding(bottom = 8.dp))
      LinkRow(Icons.Eye, t.showFinished, null, "menu_peek") { menu = false; peek = true }
      SwitchRow(Icons.Volume, t.sound, set.sound, "menu_sound") { v -> app.update { it.copy(sound = v) } }
      SwitchRow(Icons.TextSize, t.bigNumbers, set.bigNumbers, "menu_big") { v -> app.update { it.copy(bigNumbers = v) } }
      if (s != null && !s.assisted && !s.counted) SwitchRow(Icons.Palette, t.showCounts, set.showCounts, "menu_counts") { v -> app.update { it.copy(showCounts = v) } }
      LinkRow(Icons.Restart, t.restart, null, "menu_restart") { menu = false; ask = true }
      Spacer(Modifier.size(14.dp))
      BigButton(t.backToPaint, "menu_close", Modifier.fillMaxWidth()) { menu = false }; Spacer(Modifier.size(10.dp))
      BigButton(t.toLevels, "menu_exit", Modifier.fillMaxWidth(), secondary = true) { app.back() }
    }
    Sheet(offer, { offer = false }) {
      Text(t.offerTitle, type.h2); Spacer(Modifier.size(8.dp)); Text(t.offerText, type.body, color = p.muted); Spacer(Modifier.size(20.dp))
      BigButton(t.watchAd, "offer_watch", Modifier.fillMaxWidth(), Icons.Play) { offer = false; if (!app.watchForHints()) say(t.adNotReady) }; Spacer(Modifier.size(10.dp))
      BigButton(t.cancel, "offer_no", Modifier.fillMaxWidth(), secondary = true) { offer = false }
    }
    Confirm(ask, t.restartAsk, t.restartText, t.restart, t.cancel, { ask = false }) { app.restart() }
  }
}

@Composable private fun PaintArea(app: AppState, s: Session, modifier: Modifier, say: (String) -> Unit, note: String?, onNoHints: () -> Unit) {
  val p = LocalPalette.current; val t = LocalStrings.current; val type = LocalType.current; val scope = rememberCoroutineScope(); val set = app.settings
  val view = remember(s) { Viewport(Size(s.level.width.toFloat(), s.level.height.toFloat())) }
  var hint by remember(s) { mutableStateOf<Region?>(null) }
  var ending by remember(s) { mutableStateOf(s.done) }
  LaunchedEffect(ending) { if (ending) { delay(450); view.animateTo(1f, Offset(s.level.width / 2f, s.level.height / 2f)); delay(350); app.finish(now()) } }

  Column(modifier.fillMaxWidth()) {
    Box(Modifier.weight(1f).fillMaxWidth().background(p.soft)) {
      PaintCanvas(
        s, view, set.bigNumbers, hint, "${app.name(s.level.no)}, ${t.regionState(s.order.size, s.total)}",
        onTap = { at, reach ->
          val r = if (s.assisted) s.level.pick(at, s.color, s.filled, reach) else s.level.pickFree(at, s.color, s.filled, reach * .6f)
          when {
            r == null || s.done || s.filled[r.index] && (s.assisted || s.colors[r.index] == s.color) -> null
            s.assisted && r.color != s.color -> { app.haptic(Haptic.WRONG); say(t.wrongNumber(r.color + 1)); null }
            else -> { if (hint == r) hint = null; if (s.order.size >= 2) app.tipSeen(s); if (app.fill(r)) ending = true else if (s.total - s.order.size == LAST_PARTS) say(t.lastParts); r }
          }
        },
        onHold = { at -> if (s.assisted) s.level.regionAt(at)?.let { if (!s.filled[it.index]) { s.color = it.color; app.haptic(Haptic.TICK) } } },
      )
      val tip = note ?: app.tip(s)
      androidx.compose.animation.AnimatedVisibility(tip != null, Modifier.align(Alignment.BottomCenter).padding(14.dp), enter = fadeIn(), exit = fadeOut()) {
        var shown by remember { mutableStateOf("") }; if (tip != null) shown = tip
        Text(shown, type.label, Modifier.widthIn(max = 420.dp).shadow(8.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(if (p.dark) p.card else p.ink).padding(16.dp, 11.dp).testTag("note"), Color.White, TextAlign.Center)
      }
    }
    Colors(s, app.counts(s))
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(bottom = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
      Tool(Icons.Bulb, if (s.last) t.freeHint else t.hints(app.user.hints), "hint") {
        val r = app.hint()
        if (r == null) { if (!s.done) { if (app.ads.enabled) onNoHints() else say(t.noHints) } } else {
          hint = r; scope.launch { view.animateTo((24f * 3 / (r.radius * view.fit)).coerceIn(1.6f, 7f), r.bounds.center.let { Offset((it.x + r.label.x) / 2, (it.y + r.label.y) / 2) }) }
        }
      }
      Text(t.left(if (s.assisted) s.left[s.color] else s.total - s.order.size), type.label, Modifier.weight(1f).testTag("left"), p.muted, TextAlign.Center)
      Tool(Icons.Fit, t.fit, "fit") { scope.launch { view.animateTo(1f, Offset(s.level.width / 2f, s.level.height / 2f)) } }
    }
  }
}

@Composable private fun Tool(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tag: String, onClick: () -> Unit) =
  Row(Modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(23.dp)).clickable(role = Role.Button, onClick = onClick).testTag(tag).padding(horizontal = 12.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
    Icon(icon, 21.dp, LocalPalette.current.muted); Text(text, LocalType.current.label, color = LocalPalette.current.muted)
  }

/** Renk şeridi. Yardımlı bölümde boyanacak yeri kalanlar önde, bitenler sonda onay işaretiyle durur; yardımsız bölümde hepsi sırayla ve hep seçilebilir. */
@Composable private fun Colors(s: Session, counts: Boolean) {
  val p = LocalPalette.current; val list = rememberLazyListState(); val t = LocalStrings.current
  val order by remember(s) { derivedStateOf { s.left.indices.sortedBy { if (!s.assisted || s.left[it] > 0) it else it + 1000 } } }
  val uses by remember(s, counts) { derivedStateOf { if (counts) s.uses() else null } }
  LaunchedEffect(s, if (s.assisted) s.color else 0) { list.animateScrollToItem((order.indexOf(s.color) - 2).coerceAtLeast(0)) }
  LazyRow(state = list, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().testTag("colors")) {
    items(order, { it }) { i ->
      val c = s.level.palette[i]; val total = s.level.byColor[i].size; val left = if (s.assisted) s.left[i] else total; val on = i == s.color && left > 0
      val ring by animateFloatAsState(if (!on) 0f else if (s.assisted) (total - left) / total.toFloat() else 1f)
      Column(Modifier.animateItem(), horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        Modifier.size(64.dp).drawBehind {
          if (on) {
            val w = 4.5.dp.toPx(); val o = Offset(w / 2, w / 2); val z = Size(size.width - w, size.height - w)
            drawArc(p.line, 0f, 360f, false, o, z, style = Stroke(w)); drawArc(p.accent, -90f, 360 * ring.coerceAtLeast(.02f), false, o, z, style = Stroke(w, cap = StrokeCap.Round))
          }
        }.padding(if (on) 7.5.dp else 5.dp).clip(CircleShape).background(if (left > 0) c else p.soft).border(1.dp, p.ink.copy(alpha = .14f), CircleShape)
          .clickable(enabled = left > 0, role = Role.RadioButton) { s.color = i }.testTag("color_$i").semantics { contentDescription = if (s.assisted) "${i + 1}, ${t.left(left)}" else uses?.let { "${i + 1}, ${t.uses(it[i])}" } ?: "${i + 1}"; selected = on },
        Alignment.Center,
      ) {
        if (left > 0) Text("${i + 1}", LocalType.current.h2, color = if (c.luminance() > .3f) Color(0xFF1B1A22) else Color.White) else Icon(Icons.Check, 25.dp, p.muted)
      }
      uses?.let { u -> // renk numarasıyla karışmasın diye çarpı işaretiyle; bitince onay
        Box(Modifier.heightIn(min = 20.dp).testTag("uses_$i"), Alignment.Center) { if (u[i] > 0) Text("×${u[i]}", LocalType.current.label, color = if (on) p.accent else p.muted) else Icon(Icons.Check, 16.dp, p.muted) }
      }
      }
    }
  }
}

// --- bitiş ve galeri görüntüleyici ---

/** Boyamayı ilk dokunuştan sona kadar yaklaşık yedi saniyede yeniden oynatır. */
@Composable private fun Picture(s: Session, run: Int, onEnd: () -> Unit, modifier: Modifier) {
  var film by remember(s) { mutableStateOf<Painter?>(null) }
  LaunchedEffect(s, run) {
    if (run == 0) return@LaunchedEffect
    val painter = Painter(s.level, s.art, .6f); val order = s.order.toList().ifEmpty { s.level.regions.map { Painted(it.index, it.color) } }; var at = 0; film = painter; delay(500)
    Animatable(0f).animateTo(1f, tween(7000, easing = LinearEasing)) { val to = (order.size * value).toInt(); if (to > at) { painter.paint(order.subList(at, to)); at = to } }
    delay(700); film = null; onEnd()
  }
  Canvas(modifier) {
    val f = film; f?.version; s.painter.version; val img = f?.page ?: s.picture
    drawImage(img, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Medium)
  }
}

@Composable fun ResultScreen(app: AppState, screen: Screen) {
  val p = LocalPalette.current; val t = LocalStrings.current; val type = LocalType.current; val s = app.session; val no = screen.no; val finish = screen as? Screen.Finish
  var run by remember(no) { mutableIntStateOf(0) }; var playing by remember(no) { mutableStateOf(false) }; var ask by remember { mutableStateOf(false) }; val measurer = rememberTextMeasurer()
  val pop = remember(no) { Animatable(if (finish != null) .93f else 1f) }; LaunchedEffect(no) { pop.animateTo(1f, tween(500)) }
  Box(Modifier.fillMaxSize().background(p.bg)) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      if (finish == null) Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { RoundButton(Icons.Back, t.back, "back") { app.back() } } else Spacer(Modifier.size(12.dp))
      Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
        val m = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.aspectRatio(1248f / 1824, matchHeightConstraintsFirst = true).shadow(14.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp))
        if (s != null) Picture(s, run, { playing = false }, m) else Thumb(app, no, m, blank = false)
      }
      Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(top = 18.dp, bottom = 12.dp)) {
        val wrong = app.progress(no).wrong; val total = app.info(no).parca
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(if (finish != null) t.finished(app.name(no)) else app.name(no), type.h1, Modifier.weight(1f).padding(end = 12.dp).testTag("result_title"))
          Column(horizontalAlignment = Alignment.End) { Text(t.percent(app.accuracy(no)), type.h1, Modifier.testTag("score"), p.accent); Text(t.success, type.small, color = p.muted) }
        }
        Text((if (assisted(no)) t.finishedText(total, app.info(no).renk) else if (wrong == 0) t.allRight else t.rightWrong(total - wrong, wrong)) + if (finish != null && finish.earned > 0) " ${t.hintsEarned(finish.earned)}." else "", type.body, Modifier.padding(top = 4.dp, bottom = 14.dp), p.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          BigButton(t.replay, "replay", Modifier.weight(1f), Icons.Play, true) { if (s != null && !playing) { playing = true; run++ } }
          BigButton(t.share, "share", Modifier.weight(1f), Icons.Share, true) { if (s != null) app.share(card(s, app.name(no), type, measurer), t.shareText(app.name(no))) }
        }
        Spacer(Modifier.size(10.dp))
        if (wrong > 0) { BigButton(t.fixWrong, "fix", Modifier.fillMaxWidth(), Icons.Brush, true) { app.fixMistakes() }; Spacer(Modifier.size(10.dp)) }
        if (finish != null) {
          val next = (1..app.infos.size).map { (no - 1 + it) % app.infos.size + 1 }.firstOrNull { !app.isDone(it) }
          BigButton(if (next != null) t.next(next, app.name(next)) else t.allDone, "next", Modifier.fillMaxWidth()) { app.leaveFinish(next) }
          @Composable fun link(text: String, tag: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, m: Modifier, onClick: () -> Unit) =
            Row(m.heightIn(min = 46.dp).clip(RoundedCornerShape(23.dp)).clickable(role = Role.Button, onClick = onClick).testTag(tag).padding(horizontal = 6.dp), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
              if (icon != null) Icon(icon, 19.dp, p.accent); Text(text, type.label, color = p.accent, align = TextAlign.Center)
            }
          Row(Modifier.fillMaxWidth()) {
            if (app.showRate) link(t.rate, "rate", Icons.Star, Modifier.weight(1.35f)) { app.rate() }
            if (next != null) link(t.toLevels, "to_levels", null, Modifier.weight(1f)) { app.back() }
          }
        } else BigButton(t.again, "again", Modifier.fillMaxWidth()) { ask = true }
      }
    }
    Confirm(ask, t.againAsk, t.againText, t.again, t.cancel, { ask = false }) { app.restart() }
  }
}

/** Paylaşılan görsel: beyaz çerçeve içinde resim, altında adı ve uygulamanın adı. */
private fun card(s: Session, name: String, type: Type, measurer: TextMeasurer): ImageBitmap {
  val m = 56f; val foot = 150f; val w = s.level.width + 2 * m; val h = s.level.height + m + foot
  val out = ImageBitmap(w.toInt(), h.toInt()); val c = androidx.compose.ui.graphics.Canvas(out); val paint = androidx.compose.ui.graphics.Paint()
  c.drawRect(androidx.compose.ui.geometry.Rect(0f, 0f, w, h), paint.apply { color = Color.White }); c.drawImage(s.picture, Offset(m, m), androidx.compose.ui.graphics.Paint())
  val density = androidx.compose.ui.unit.Density(1f, 1f); val size = androidx.compose.ui.unit.TextUnit(58f, androidx.compose.ui.unit.TextUnitType.Sp)
  fun text(v: String, color: Color, right: Boolean) {
    val r = measurer.measure(v, type.h1.copy(fontSize = size, lineHeight = size, color = color), density = density)
    c.save(); c.translate(if (right) w - m - r.size.width else m, h - foot / 2 - r.size.height / 2); TextPainter.paint(c, r); c.restore()
  }
  text(name, LightPalette.ink, false); text("Tual", LightPalette.accent, true)
  return out
}
