package akin.tual.ui

import akin.tual.AppState
import akin.tual.LocalStrings
import akin.tual.Tab
import akin.tual.model.ThemeMode
import akin.tual.model.streak
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

@Composable fun HomeTabs(app: AppState) {
  val p = LocalPalette.current; val t = LocalStrings.current
  Column(Modifier.fillMaxSize().background(p.bg)) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
      when (app.tab) { Tab.LEVELS -> Levels(app); Tab.DAILY -> Daily(app); Tab.GALLERY -> Gallery(app); Tab.SETTINGS -> SettingsTab(app) }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
    Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 8.dp)) {
      listOf(Triple(Tab.LEVELS, Icons.Palette, t.tabLevels), Triple(Tab.DAILY, Icons.Calendar, t.tabDaily), Triple(Tab.GALLERY, Icons.Images, t.tabGallery), Triple(Tab.SETTINGS, Icons.Settings, t.tabSettings)).forEach { (tab, icon, label) ->
        val on = app.tab == tab; val c = if (on) p.accent else p.muted
        Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).selectable(on, role = Role.Tab) { app.tab = tab }.testTag("tab_${tab.name.lowercase()}").heightIn(min = 58.dp).padding(vertical = 7.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
          Icon(icon, 25.dp, c); Text(label, LocalType.current.small, color = c, maxLines = 1, align = TextAlign.Center)
        }
      }
    }
  }
}

/** Yarım bölümün boyanmış kısmı görünür; hiç başlanmadıysa boş sayfa. */
@Composable private fun Current(app: AppState, no: Int, modifier: Modifier) {
  LaunchedEffect(no, app.progress(no).count) { app.preview(no) }
  val img = app.previews[no]?.second
  if (img != null) Image(img, null, modifier, contentScale = ContentScale.Crop) else Thumb(app, no, modifier, blank = !app.isDone(no))
}

@Composable private fun Levels(app: AppState) {
  val p = LocalPalette.current; val t = LocalStrings.current; val type = LocalType.current; val cur = app.current
  LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize().testTag("levels"), contentPadding = PaddingValues(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(0.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    item(span = { GridItemSpan(maxLineSpan) }) {
      Column {
        Box(Modifier.fillMaxWidth().height(380.dp).clickable(role = Role.Button) { app.open(cur) }) {
          Current(app, cur, Modifier.fillMaxSize())
          Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x4D12101D), .22f to Color.Transparent, .5f to Color.Transparent, 1f to Color(0xE012101D))))
          Column(Modifier.align(Alignment.BottomStart).padding(20.dp, 18.dp)) {
            Text(t.levelNo(cur), type.label, color = Color.White); Text(app.name(cur), type.h1, Modifier.testTag("current_name"), Color.White)
            Text(t.meta(app.info(cur).renk, app.info(cur).parca), type.label, Modifier.padding(top = 2.dp), Color(0xFFE3E2EC))
          }
        }
        Column(Modifier.padding(20.dp, 18.dp, 20.dp, 6.dp)) {
          val percent = app.percent(cur)
          if (percent > 0) Row(Modifier.padding(bottom = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Bar(percent / 100f, Modifier.weight(1f).height(8.dp)); Text(t.percent(percent), type.label) }
          BigButton(if (app.isDone(cur)) t.open else if (percent > 0) t.resume else t.start, "play", Modifier.fillMaxWidth(), Icons.Brush) { app.open(cur) }
          Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.Bottom) { Text(t.levelCount(app.infos.size), type.h2, Modifier.weight(1f)); Text(t.completed(app.doneLevels.size), type.label, color = p.muted) }
        }
      }
    }
    items(app.infos, { it.no }) { l -> Card(app, l.no) }
  }
}

@Composable private fun Card(app: AppState, no: Int) {
  val p = LocalPalette.current; val t = LocalStrings.current; val done = app.isDone(no); val percent = app.percent(no)
  Column(Modifier.padding(horizontal = 6.dp)) {
    Box(Modifier.fillMaxWidth().aspectRatio(.8f).clip(RoundedCornerShape(14.dp)).border(1.5.dp, if (done) Color.Transparent else p.line, RoundedCornerShape(14.dp))
      .clickable(role = Role.Button) { app.open(no) }.testTag("level_$no").semantics { contentDescription = "$no. ${app.name(no)}, ${t.percent(if (done) 100 else percent)}" }) {
      if (percent > 0 && !done) Current(app, no, Modifier.fillMaxSize()) else Thumb(app, no, Modifier.fillMaxSize(), blank = !done)
      Box(Modifier.padding(7.dp).heightIn(min = 28.dp).widthIn(min = 28.dp).clip(CircleShape).background(p.card).padding(horizontal = 7.dp), Alignment.Center) { Text("$no", LocalType.current.number) }
      if (done) Box(Modifier.align(Alignment.BottomEnd).padding(7.dp).heightIn(min = 27.dp).widthIn(min = 27.dp).clip(CircleShape).background(p.accent).padding(horizontal = 6.dp), Alignment.Center) {
        val score = app.accuracy(no); if (score == 100) Icon(Icons.Check, 17.dp, p.onAccent) else Text(t.percent(score), LocalType.current.small, color = p.onAccent)
      }
      else if (percent > 0) Bar(percent / 100f, Modifier.align(Alignment.BottomCenter).padding(9.dp).fillMaxWidth().height(6.dp))
    }
  }
}

@Composable private fun Page(title: String, tag: String, bg: Color = LocalPalette.current.bg, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) =
  Box(Modifier.fillMaxSize().background(bg), Alignment.TopCenter) {
    Column(Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(rememberScrollState()).testTag(tag).windowInsetsPadding(WindowInsets.statusBars).padding(20.dp, 14.dp, 20.dp, 24.dp)) {
      Text(title, LocalType.current.h1, Modifier.padding(bottom = 14.dp)); content()
    }
  }

@Composable private fun Daily(app: AppState) {
  val p = LocalPalette.current; val t = LocalStrings.current; val type = LocalType.current; val today = app.platform.today(); val date = LocalDate.fromEpochDays(today); val wd = date.dayOfWeek.isoDayNumber - 1
  val no = app.daily(today); val done = app.isDone(no)
  // resim, altındaki düğme kaydırmadan görünsün diye ekranın kalan yüksekliğine göre kırpılır
  val tall = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }.minus(525.dp).coerceIn(230.dp, 490.dp)
  Page(t.dailyTitle, "daily") {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
      for (i in 0..6) {
        val d = today - wd + i
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(t.weekdays[i], type.small, color = p.muted)
          Box(Modifier.size(40.dp).clip(CircleShape).background(p.soft).border(if (d == today) 2.5.dp else 0.dp, if (d == today) p.accent else Color.Transparent, CircleShape), Alignment.Center) {
            if (d in app.user.daily) Thumb(app, app.daily(d), Modifier.fillMaxSize(), blank = false) else Text("${LocalDate.fromEpochDays(d).day}", type.number, color = if (d > today) p.muted else p.ink)
          }
        }
      }
    }
    Spacer(Modifier.size(18.dp))
    Box(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 420.dp).fillMaxWidth().height(tall).clip(RoundedCornerShape(24.dp)).border(1.5.dp, p.line, RoundedCornerShape(24.dp)).clickable(role = Role.Button) { app.open(no) }) { Current(app, no, Modifier.fillMaxSize()) }
    Text(t.date(date.day, date.month.number, wd), type.h2, Modifier.padding(top = 16.dp)); Text("${app.name(no)}, ${t.meta(app.info(no).renk, app.info(no).parca)}", type.body, color = p.muted)
    Row(Modifier.padding(top = 6.dp, bottom = 16.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Icon(Icons.Flame, 18.dp, p.accent); Text(t.streak(streak(app.user.days, today).let { if (today in app.user.days || it > 1) it else 0 }), type.label) }
    if (!done) Row(Modifier.padding(bottom = 16.dp).testTag("daily_gift"), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Icon(Icons.Bulb, 18.dp, p.accent); Text(t.dailyGift, type.label) }
    BigButton(if (done) t.dailySeen else if (app.progress(no).count > 0) t.dailyResume else t.dailyOpen, "daily_open", Modifier.fillMaxWidth()) { app.open(no) }
  }
}

@Composable private fun Gallery(app: AppState) {
  val p = LocalPalette.current; val t = LocalStrings.current; val type = LocalType.current; val list = app.doneLevels
  Page(t.galleryTitle, "gallery") {
    if (list.isEmpty()) {
      Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Images, 52.dp, p.muted); Text(t.galleryEmpty, type.h2, Modifier.padding(top = 18.dp, bottom = 6.dp), align = TextAlign.Center)
        Text(t.galleryEmptyText, type.body, color = p.muted, align = TextAlign.Center); Spacer(Modifier.size(22.dp)); BigButton(t.galleryStart, "gallery_start") { app.open(app.current) }
      }
      return@Page
    }
    Text(t.painted(list.size), type.label, Modifier.padding(bottom = 14.dp), p.muted)
    @Composable fun tile(no: Int, m: Modifier) = Thumb(app, no, m.clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button) { app.open(no) }.testTag("gallery_$no").semantics { contentDescription = app.name(no) }, blank = false)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Current(app, list.first(), Modifier.fillMaxWidth().aspectRatio(1.2f).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button) { app.open(list.first()) }.testTag("gallery_${list.first()}").semantics { contentDescription = app.name(list.first()) })
      list.drop(1).chunked(2).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { r.forEach { tile(it, Modifier.weight(1f).aspectRatio(.8f)) }; if (r.size == 1) Spacer(Modifier.weight(1f)) } }
    }
  }
}

private enum class Open { THEME, LANG, IMAGES, LICENSES }

@Composable private fun SettingsTab(app: AppState) {
  val p = LocalPalette.current; val t = LocalStrings.current; val type = LocalType.current; val s = app.settings; var open by remember { mutableStateOf<Open?>(null) }; var last by remember { mutableStateOf(Open.THEME) }
  fun show(o: Open) { last = o; open = o }
  val langs = listOf(null to t.systemLang, "tr" to "Türkçe", "en" to "English")
  Page(t.settingsTitle, "settings", if (p.dark) p.bg else p.soft) {
    Group(t.paintGroup) {
      SwitchRow(Icons.TextSize, t.bigNumbers, s.bigNumbers, "set_big") { v -> app.update { it.copy(bigNumbers = v) } }
      SwitchRow(Icons.Palette, t.showCounts, s.showCounts, "set_counts") { v -> app.update { it.copy(showCounts = v) } }
      SwitchRow(Icons.Vibrate, t.vibration, s.vibration, "set_vibration") { v -> app.update { it.copy(vibration = v) } }
    }
    Group(t.lookGroup) {
      SwitchRow(Icons.Volume, t.sound, s.sound, "set_sound") { v -> app.update { it.copy(sound = v) } }
      LinkRow(Icons.Moon, t.theme, t.themes[s.theme.ordinal], "set_theme") { show(Open.THEME) }
      LinkRow(Icons.Globe, t.language, langs.first { it.first == s.lang }.second, "set_lang") { show(Open.LANG) }
    }
    Group(t.aboutGroup) {
      if (app.platform.canRate) LinkRow(Icons.Star, t.rate, null, "set_rate") { app.rate() }
      app.ads.privacyOptions?.let { form -> LinkRow(Icons.Shield, t.adChoices, null, "set_ads") { form() } }
      LinkRow(Icons.Images, t.images, null, "set_images") { show(Open.IMAGES) }
      LinkRow(Icons.Info, t.licenses, null, "set_licenses") { show(Open.LICENSES) }
      LinkRow(Icons.Shield, t.privacy, null, "set_privacy") { app.openPrivacy(t.code) }
      LinkRow(Icons.Help, t.support, null, "set_support") { app.openSupport() }
      ValueRow(Icons.Palette, t.version, app.platform.appVersion)
    }
  }
  Sheet(open != null, { open = null }) {
    when (last) {
      Open.THEME -> { Text(t.theme, type.h2, Modifier.padding(bottom = 6.dp)); ThemeMode.entries.forEach { m -> ChoiceRow(t.themes[m.ordinal], s.theme == m, "theme_${m.name.lowercase()}") { app.update { it.copy(theme = m) }; open = null } } }
      Open.LANG -> { Text(t.language, type.h2, Modifier.padding(bottom = 6.dp)); langs.forEach { (c, n) -> ChoiceRow(n, s.lang == c, "lang_${c ?: "system"}") { app.update { it.copy(lang = c) }; open = null } } }
      Open.IMAGES -> { Text(t.images, type.h2, Modifier.padding(bottom = 8.dp)); Text(t.imagesText, type.body) }
      Open.LICENSES -> { Text(t.licenses, type.h2, Modifier.padding(bottom = 8.dp)); Text(t.licensesText, type.body) }
    }
    Spacer(Modifier.size(16.dp)); BigButton(t.close, "sheet_close", Modifier.fillMaxWidth(), secondary = true) { open = null }
  }
}
