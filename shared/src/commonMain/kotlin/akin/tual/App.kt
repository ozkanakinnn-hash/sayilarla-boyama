package akin.tual

import akin.tual.model.ThemeMode
import akin.tual.platform.SystemBars
import akin.tual.ui.HomeTabs
import akin.tual.ui.LocalPalette
import akin.tual.ui.PaintScreen
import akin.tual.ui.ResultScreen
import akin.tual.ui.TualTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler

@OptIn(ExperimentalComposeUiApi::class)
@Composable fun TualApp(app: AppState) {
  val dark = when (app.settings.theme) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }
  SystemBars(dark)
  LaunchedEffect(app) { app.ads.start() }
  CompositionLocalProvider(LocalStrings provides app.strings) {
    TualTheme(dark) {
      Box(Modifier.fillMaxSize().background(LocalPalette.current.bg)) {
        if (app.infos.isNotEmpty()) AnimatedContent(app.screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, contentKey = { it?.let { s -> s::class.simpleName + s.no } }) { s ->
          when (s) {
            null -> HomeTabs(app)
            is Screen.Paint -> PaintScreen(app, s.no)
            else -> ResultScreen(app, s)
          }
        }
        // iPhone'da kenardan kaydırma boyama sırasında yanlışlıkla çıkış yapmasın
        BackHandler(app.screen.let { it != null && (it !is Screen.Paint || app.platform.edgeBackWhilePainting) }) { app.back() }
      }
    }
  }
}
