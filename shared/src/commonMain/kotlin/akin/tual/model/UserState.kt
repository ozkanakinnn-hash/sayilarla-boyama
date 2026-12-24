package akin.tual.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class LevelInfo(val no: Int, val renk: Int, val parca: Int)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Serializable data class Settings(
  val bigNumbers: Boolean = false,
  /** Kaç yer kaldığı [COUNTED_LEVELS] sonrasında da yazsın */
  val showCounts: Boolean = false,
  val vibration: Boolean = true,
  val sound: Boolean = true,
  val theme: ThemeMode = ThemeMode.SYSTEM,
  /** null: telefonun dili */
  val lang: String? = null,
)

/** Bir bölümün özeti; hangi parçanın hangi renge boyandığı ayrı dosyadadır (`bolum-NN.txt`). [wrong]: biten resimdeki yanlış parça sayısı. */
@Serializable data class Progress(val count: Int = 0, val doneAt: Long = 0, val finishes: Int = 0, val wrong: Int = 0)

/** `user.json`. Alan eklerken varsayılan değer ver, adını değiştirme: kullanıcının ilerlemesi buradadır. */
@Serializable data class UserState(
  val settings: Settings = Settings(),
  val levels: Map<Int, Progress> = emptyMap(),
  val last: Int = 1,
  val hints: Int = 5,
  /** Boyama yapılan günler (1970'ten beri gün sayısı) */
  val days: Set<Int> = emptySet(),
  /** Bitirilen "günün resmi" günleri */
  val daily: Set<Int> = emptySet(),
  val tutorialDone: Boolean = false,
  /** Yardımsız bölümlerin açıklaması görüldü */
  val freeTipDone: Boolean = false,
  val bareTipDone: Boolean = false,
  /** Bitiş ekranından yapılan bölüm geçişi sayısı ve son tam ekran reklamın çıktığı geçiş */
  val passed: Int = 0,
  val lastAd: Int = 0,
  /** "Reklamsız" satın alınınca true olacak (satın alma henüz yok) */
  val adFree: Boolean = false,
  /** Puanlama düğmesine basıldı: bitiş ekranında yeniden gösterilmez, Ayarlar'da kalır */
  val rated: Boolean = false,
)

val AppJson = Json { ignoreUnknownKeys = true; encodeDefaults = false; coerceInputValues = true }

/** Tek boyama: [region] parçası [color] numaralı renge boyandı. */
data class Stroke(val region: Int, val color: Int)

/**
 * Boyama sırası; sıra korunduğu için boyama yeniden izlenebilir. Doğru boyanan parça "12", yanlış boyanan "12:5" diye yazılır.
 * [truth]: parçaların gerçek numarası. Bozuk ya da yinelenen kayıtlar atılır.
 */
fun encodeOrder(order: List<Stroke>, truth: List<Int>) = order.joinToString(",") { if (it.color == truth[it.region]) "${it.region}" else "${it.region}:${it.color}" }
fun decodeOrder(text: String?, truth: List<Int>, colors: Int): List<Stroke> = text.orEmpty().split(',').mapNotNull { t ->
  val p = t.trim().split(':'); val r = p[0].toIntOrNull()?.takeIf { it in truth.indices } ?: return@mapNotNull null
  val c = if (p.size == 1) truth[r] else p[1].toIntOrNull()?.takeIf { it in 0 until colors } ?: return@mapNotNull null
  Stroke(r, c)
}.distinctBy { it.region }

/** İlk bölümlerde seçili renk vurgulanır, renk bitince sıradakine geçilir ve yanlış renk boyanmaz. Sonrasında oyuncu kendi bulur. */
const val ASSISTED_LEVELS = 3
fun assisted(no: Int) = no <= ASSISTED_LEVELS
/** Yardımlı bölümlerden sonra, bu bölüme kadar her rengin altında kaç yerde daha kullanılacağı yazar; sonrasında o da yoktur. */
const val COUNTED_LEVELS = 20
fun counted(no: Int) = no in ASSISTED_LEVELS + 1..COUNTED_LEVELS

/** Doğru boyanan parça yüzdesi; tek yanlış bile varsa 100 olmaz. */
fun accuracy(total: Int, wrong: Int) = if (wrong == 0) 100 else ((total - wrong) * 100 / total).coerceAtMost(99)

/** Günün resmi: 50 bölümü karışık sırayla dolaşır, 50 gün boyunca tekrar etmez. */
fun dailyLevel(day: Int, count: Int): Int = (day.mod(count) * 17 + 6) % count + 1

fun streak(days: Set<Int>, today: Int): Int {
  var d = if (today in days) today else today - 1; var n = 0
  while (d in days) { n++; d-- }
  return n
}
