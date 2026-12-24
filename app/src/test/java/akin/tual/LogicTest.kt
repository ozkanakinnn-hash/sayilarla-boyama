package akin.tual

import akin.tual.model.AppJson
import akin.tual.model.Level
import akin.tual.model.LevelInfo
import akin.tual.model.UserState
import akin.tual.model.dailyLevel
import akin.tual.model.decodeOrder
import akin.tual.model.encodeOrder
import akin.tual.model.streak
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LogicTest {
  private fun level(no: Int) = Level.parse(no, File(levelDir, "B%02d.tual".format(no)).readBytes())
  private val infos = AppJson.decodeFromString(ListSerializer(LevelInfo.serializer()), File(levelDir, "liste.json").readText())

  @Test fun `50 bölüm okunur, liste dosyasıyla uyuşur, zorluk hiç azalmaz`() {
    assertEquals(50, infos.size)
    infos.forEach { i ->
      val l = level(i.no)
      assertEquals(i.renk, l.palette.size); assertEquals(i.parca, l.regions.size)
      assertTrue("bölüm ${i.no}: numarasız renk", l.byColor.all { it.isNotEmpty() })
      assertTrue(File(levelDir, "B%02d.webp".format(i.no)).length() > 50_000)
    }
    infos.zipWithNext { a, b -> assertTrue("${b.no}", b.parca > a.parca && b.renk >= a.renk) }
    assertEquals(50, Tr.levelNames.size); assertEquals(50, En.levelNames.size)
  }

  @Test fun `her parçaya kendi numarasından dokunulur`() = listOf(1, 5, 20, 50).forEach { no ->
    val l = level(no)
    l.regions.forEach { r ->
      assertEquals("bölüm $no parça ${r.index}", r.index, l.regionAt(r.label)?.index)
      assertEquals(r.index, l.pick(r.label, r.color, BooleanArray(l.regions.size), 5f)?.index)
    }
  }

  @Test fun `parçalar sayfayı boşluksuz ve üst üste binmeden kaplar`() {
    val l = level(12)
    fun area(p: FloatArray): Double { var s = 0.0; for (i in p.indices step 2) { val j = (i + 2) % p.size; s += p[i].toDouble() * p[j + 1] - p[j].toDouble() * p[i + 1] }; return s / 2 }
    // dış çember ile delikler ters yönde dolaşır: toplamları parçanın alanıdır
    val total = l.regions.sumOf { r -> kotlin.math.abs(r.loops.sumOf(::area)) }
    assertEquals(l.width.toDouble() * l.height, total, 1.0)
  }

  @Test fun `küçük parçanın yakınına dokunmak yeter, boyanmış parça seçilmez`() {
    val l = level(50); val r = l.regions.minBy { it.radius }; val filled = BooleanArray(l.regions.size)
    val near = androidx.compose.ui.geometry.Offset(r.bounds.right + 6, r.label.y)
    assertEquals(r.color, l.pick(near, r.color, filled, 25f)?.color)
    l.byColor[r.color].forEach { filled[it.index] = true }
    assertTrue(l.pick(near, r.color, filled, 25f)?.let { it.color != r.color || filled[it.index] } ?: true)
  }

  @Test fun `boyama sırası bozuk kayıtta da güvenle okunur`() {
    assertEquals(listOf(3, 1, 2), decodeOrder(encodeOrder(listOf(3, 1, 2)), 10))
    assertEquals(listOf(3, 1), decodeOrder("3,x,3,99,-1,1,", 10)); assertEquals(emptyList<Int>(), decodeOrder(null, 10))
  }

  @Test fun `günün resmi 50 gün tekrar etmez, seri doğru sayılır`() {
    assertEquals((1..50).toSet(), (20_000 until 20_050).map { dailyLevel(it, 50) }.toSet())
    assertEquals(3, streak(setOf(8, 9, 10), 10)); assertEquals(2, streak(setOf(8, 9), 10)); assertEquals(0, streak(setOf(7), 10))
  }

  @Test fun `eski ya da bilinmeyen alanlı kayıt ilerlemeyi silmez`() {
    val u = AppJson.decodeFromString(UserState.serializer(), """{"levels":{"7":{"count":12}},"yeni":1,"settings":{"theme":"MAVI","bigNumbers":true}}""")
    assertEquals(12, u.levels[7]?.count); assertTrue(u.settings.bigNumbers); assertEquals(5, u.hints); assertNull(u.settings.lang)
  }
}
