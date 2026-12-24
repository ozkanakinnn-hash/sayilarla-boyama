package akin.tual.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class LevelInfo(val no: Int, val renk: Int, val parca: Int)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Serializable data class Settings(
  val bigNumbers: Boolean = false,
  val highlight: Boolean = true,
  val vibration: Boolean = true,
  val sound: Boolean = true,
  val autoNext: Boolean = true,
  val theme: ThemeMode = ThemeMode.SYSTEM,
  /** null: telefonun dili */
  val lang: String? = null,
)

/** Bir bölümün özeti; hangi parçaların boyandığı ayrı dosyadadır (`bolum-NN.txt`). */
@Serializable data class Progress(val count: Int = 0, val doneAt: Long = 0, val finishes: Int = 0)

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
)

val AppJson = Json { ignoreUnknownKeys = true; encodeDefaults = false; coerceInputValues = true }

/** Boyama sırasını saklar; sıra korunduğu için boyama yeniden izlenebilir. Bozuk ya da yinelenen kayıtlar atılır. */
fun encodeOrder(order: List<Int>) = order.joinToString(",")
fun decodeOrder(text: String?, size: Int): List<Int> =
  text.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 0 until size }.distinct()

/** Günün resmi: 50 bölümü karışık sırayla dolaşır, 50 gün boyunca tekrar etmez. */
fun dailyLevel(day: Int, count: Int): Int = (day.mod(count) * 17 + 6) % count + 1

fun streak(days: Set<Int>, today: Int): Int {
  var d = if (today in days) today else today - 1; var n = 0
  while (d in days) { n++; d-- }
  return n
}
