package akin.tual.ui

import akin.tual.AppState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable fun Text(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = LocalPalette.current.ink, align: TextAlign = TextAlign.Start, maxLines: Int = Int.MAX_VALUE) =
  BasicText(text, modifier, style.copy(color = color, textAlign = align), overflow = TextOverflow.Ellipsis, maxLines = maxLines)

@Composable fun Icon(icon: ImageVector, size: Dp = 24.dp, tint: Color = LocalPalette.current.ink, modifier: Modifier = Modifier) =
  Image(rememberVectorPainter(icon), null, modifier.size(size), colorFilter = ColorFilter.tint(tint))

@Composable fun BigButton(text: String, tag: String, modifier: Modifier = Modifier, icon: ImageVector? = null, secondary: Boolean = false, onClick: () -> Unit) {
  val p = LocalPalette.current; val source = remember { MutableInteractionSource() }; val pressed by source.collectIsPressedAsState()
  val s by animateFloatAsState(if (pressed) .97f else 1f)
  val fg = if (secondary) p.accent else p.onAccent
  Row(
    modifier.scale(s).heightIn(min = 54.dp).clip(RoundedCornerShape(27.dp)).background(if (secondary) p.accentSoft else p.accent)
      .clickable(source, null, role = Role.Button, onClick = onClick).testTag(tag).padding(horizontal = 18.dp, vertical = 8.dp),
    Arrangement.Center, Alignment.CenterVertically,
  ) {
    if (icon != null) { Icon(icon, 21.dp, fg); Spacer(Modifier.width(9.dp)) }
    Text(text, LocalType.current.button, color = fg, align = TextAlign.Center)
  }
}

@Composable fun RoundButton(icon: ImageVector, label: String, tag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
  val p = LocalPalette.current
  Box(modifier.size(46.dp).clip(CircleShape).background(p.soft).clickable(role = Role.Button, onClick = onClick).testTag(tag).semantics { contentDescription = label }, Alignment.Center) { Icon(icon) }
}

@Composable fun Bar(fraction: Float, modifier: Modifier = Modifier) {
  val p = LocalPalette.current; val f by animateFloatAsState(fraction)
  Box(modifier.drawBehind {
    val r = CornerRadius(size.height / 2)
    drawRoundRect(p.line, cornerRadius = r)
    if (f > 0f) drawRoundRect(p.accent, size = Size((size.width * f).coerceAtLeast(size.height), size.height), cornerRadius = r)
  })
}

@Composable fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
  val p = LocalPalette.current
  Text(title, LocalType.current.label, Modifier.padding(start = 4.dp, bottom = 8.dp, top = 6.dp), p.muted)
  Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.card).padding(horizontal = 16.dp), content = content)
  Spacer(Modifier.size(18.dp))
}

@Composable private fun RowBase(icon: ImageVector, text: String, modifier: Modifier, trailing: @Composable () -> Unit) {
  Row(modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    Icon(icon, 23.dp, LocalPalette.current.muted); Spacer(Modifier.width(14.dp))
    Text(text, LocalType.current.body, Modifier.weight(1f).padding(end = 10.dp)); trailing()
  }
}

@Composable fun SwitchRow(icon: ImageVector, text: String, on: Boolean, tag: String, onChange: (Boolean) -> Unit) {
  val p = LocalPalette.current; val x by animateDpAsState(if (on) 22.dp else 2.dp)
  RowBase(icon, text, Modifier.toggleable(on, remember { MutableInteractionSource() }, null, role = Role.Switch, onValueChange = onChange).testTag(tag)) {
    Box(Modifier.size(51.dp, 31.dp).clip(CircleShape).background(if (on) p.accent else p.line)) {
      Box(Modifier.offset(x, 2.dp).size(27.dp).clip(CircleShape).background(if (on) p.onAccent else Color.White))
    }
  }
}

@Composable fun LinkRow(icon: ImageVector, text: String, value: String?, tag: String, onClick: () -> Unit) {
  val p = LocalPalette.current
  RowBase(icon, text, Modifier.clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = onClick).testTag(tag)) {
    if (value != null) Text(value, LocalType.current.body, color = p.muted)
    Icon(Icons.Next, 20.dp, p.muted)
  }
}

@Composable fun ValueRow(icon: ImageVector, text: String, value: String) = RowBase(icon, text, Modifier) { Text(value, LocalType.current.body, color = LocalPalette.current.muted) }

@Composable fun ChoiceRow(text: String, on: Boolean, tag: String, onClick: () -> Unit) {
  Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).selectable(on, role = Role.RadioButton, onClick = onClick).testTag(tag), verticalAlignment = Alignment.CenterVertically) {
    Text(text, LocalType.current.body, Modifier.weight(1f)); if (on) Icon(Icons.Check, 23.dp, LocalPalette.current.accent)
  }
}

/** Alttan açılan sayfa. Kapalıyken yer kaplamaz. */
@Composable fun Sheet(open: Boolean, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
  val p = LocalPalette.current
  AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
    Box(Modifier.fillMaxSize().background(Color(0x8C12101D)).clickable(remember { MutableInteractionSource() }, null, onClick = onClose))
  }
  Box(Modifier.fillMaxSize(), Alignment.BottomCenter) {
    AnimatedVisibility(open, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
      Column(
        Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(p.card).clickable(remember { MutableInteractionSource() }, null) {}
          .verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(20.dp, 24.dp, 20.dp, 16.dp),
        content = content,
      )
    }
  }
}

@Composable fun Confirm(open: Boolean, title: String, text: String, yes: String, no: String, onClose: () -> Unit, onYes: () -> Unit) = Sheet(open, onClose) {
  Text(title, LocalType.current.h2); Spacer(Modifier.size(8.dp)); Text(text, LocalType.current.body, color = LocalPalette.current.muted); Spacer(Modifier.size(20.dp))
  BigButton(yes, "confirm_yes", Modifier.fillMaxWidth()) { onClose(); onYes() }; Spacer(Modifier.size(10.dp))
  BigButton(no, "confirm_no", Modifier.fillMaxWidth(), secondary = true, onClick = onClose)
}

/** Bölümün küçük resmi; hazır olana kadar yumuşak zemin görünür. */
@Composable fun Thumb(app: AppState, no: Int, modifier: Modifier, blank: Boolean, scale: ContentScale = ContentScale.Crop) {
  val kind = if (blank) 'c' else 'k'
  val own = !blank && app.isDone(no) && app.progress(no).wrong > 0 // yanlışı olan resim oyuncunun boyadığı haliyle görünür
  val img by produceState<ImageBitmap?>(if (own) app.cachedOwnThumb(no) else app.cachedThumb(kind, no), kind, no, own, app.progress(no).doneAt) { value = runCatching { if (own) app.ownThumb(no) else app.thumb(kind, no) }.getOrNull() }
  Box(modifier.background(LocalPalette.current.soft)) {
    img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = scale, colorFilter = if (blank && LocalPalette.current.dark) Dim else null) }
  }
}
private val Dim = ColorFilter.tint(Color(0xFFC9C9D4), androidx.compose.ui.graphics.BlendMode.Multiply)
