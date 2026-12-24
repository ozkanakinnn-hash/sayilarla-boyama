package akin.tual.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

interface Files {
  fun read(name: String): String?
  fun write(name: String, text: String)
}

enum class Haptic { TICK, SUCCESS, WRONG }
/** Sesler arka planda kalır: telefonun ses düzeyinin beşte biri. */
const val SOUND_VOLUME = .2f

enum class Sound(val file: String) { FILL("boya"), COLOR("renk"), FINISH("bitti") }

/** İşletim sistemine özgü işler. iPhone ve Android ayrı ayrı uygular; testlerde sahtesi kullanılır. */
interface Platform {
  val files: Files
  val appVersion: String
  val languageCode: String
  /** Kenardan geri kaydırma boyama ekranında da çalışsın mı */
  val edgeBackWhilePainting: Boolean
  /** Yerel saate göre bugün: 1970'ten beri gün sayısı */
  fun today(): Int
  fun haptic(kind: Haptic)
  fun loadSound(sound: Sound, wav: ByteArray)
  fun play(sound: Sound)
  fun shareImage(image: ImageBitmap, text: String)
  /** Mağaza puanlama sayfası açılabiliyor mu (şimdilik yalnız iPhone ve mağaza numarası girilmişse) */
  val canRate: Boolean
  fun openRating()
  /** Tarayıcıda açar (gizlilik ve destek sayfası) */
  fun openUrl(url: String)
}

/** Durum çubuğu simgelerini temaya uydurur. */
@Composable expect fun SystemBars(dark: Boolean)

/** Çizim yüzeyinin değişmez hali. iPhone'da değişebilen resim her karede kopyalanır; bu, kopyayı dokunuş başına bire indirir. */
expect fun ImageBitmap.frozen(): ImageBitmap
