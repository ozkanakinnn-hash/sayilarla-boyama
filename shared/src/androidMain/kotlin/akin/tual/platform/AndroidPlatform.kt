package akin.tual.platform

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import java.io.File
import java.util.Locale
import java.util.TimeZone

class AndroidFiles(context: Context) : Files {
  private val dir = context.filesDir
  override fun read(name: String): String? = runCatching { File(dir, name).takeIf { it.exists() }?.readText() }.getOrNull()
  override fun write(name: String, text: String) {
    val tmp = File(dir, "$name.tmp")
    tmp.writeText(text)
    if (!tmp.renameTo(File(dir, name))) { File(dir, name).writeText(text); tmp.delete() }
  }
}

class AndroidPlatform(private val context: Context, override val appVersion: String) : Platform {
  var activity: Activity? = null
  override val files: Files = AndroidFiles(context)
  override val languageCode: String get() = Locale.getDefault().language
  override val edgeBackWhilePainting = true
  override fun today(): Int { val now = System.currentTimeMillis(); return Math.floorDiv(now + TimeZone.getDefault().getOffset(now), 86_400_000L).toInt() }

  override fun haptic(kind: Haptic) {
    @Suppress("DEPRECATION") val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    if (!v.hasVibrator()) return
    val ms = when (kind) { Haptic.TICK -> 8L; Haptic.SUCCESS -> 30L; Haptic.WRONG -> 16L }
    if (Build.VERSION.SDK_INT >= 29) v.vibrate(VibrationEffect.createPredefined(when (kind) { Haptic.TICK -> VibrationEffect.EFFECT_TICK; Haptic.SUCCESS -> VibrationEffect.EFFECT_HEAVY_CLICK; Haptic.WRONG -> VibrationEffect.EFFECT_DOUBLE_CLICK }))
    else if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    else @Suppress("DEPRECATION") v.vibrate(ms)
  }

  private val pool by lazy {
    SoundPool.Builder().setMaxStreams(4).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
  }
  private val sounds = HashMap<Sound, Int>()
  override fun loadSound(sound: Sound, wav: ByteArray) {
    val f = File(context.cacheDir, "${sound.file}.wav"); f.writeBytes(wav); sounds[sound] = pool.load(f.path, 1)
  }
  override fun play(sound: Sound) { sounds[sound]?.let { pool.play(it, SOUND_VOLUME, SOUND_VOLUME, 1, 0, 1f) } }

  // Android sürümü yayına hazırlanırken Play sayfası bağlanacak
  override val canRate = false
  override fun openRating() {}
  override fun openUrl(url: String) { try { activity?.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))) } catch (_: ActivityNotFoundException) { } }

  override fun shareImage(image: ImageBitmap, text: String) {
    runCatching {
      val dir = File(context.cacheDir, "shared").apply { mkdirs() }; val f = File(dir, "tual.jpg")
      f.outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.JPEG, 93, it) }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", f)
      val send = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TEXT, text).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      send.clipData = ClipData.newRawUri(null, uri)
      try { activity?.startActivity(Intent.createChooser(send, null)) } catch (_: ActivityNotFoundException) { }
    }
  }
}

@Composable actual fun SystemBars(dark: Boolean) {
  val view = LocalView.current
  SideEffect {
    val window = (view.context as? Activity)?.window ?: return@SideEffect
    WindowCompat.getInsetsController(window, view).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
  }
}

/** Android değişen resmi kendisi izler; kopya gerekmez. */
actual fun ImageBitmap.frozen(): ImageBitmap = this
