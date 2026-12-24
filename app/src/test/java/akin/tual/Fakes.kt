package akin.tual

import akin.tual.platform.Files
import akin.tual.platform.Haptic
import akin.tual.platform.Platform
import akin.tual.platform.Sound
import androidx.compose.ui.graphics.ImageBitmap
import java.io.File

class MemoryFiles : Files {
  val map = HashMap<String, String>()
  override fun read(name: String) = map[name]
  override fun write(name: String, text: String) { map[name] = text }
}

class FakePlatform(override var languageCode: String = "tr", var day: Int = 20_812) : Platform {
  override val files = MemoryFiles()
  override val appVersion = "1.0.0"
  override val edgeBackWhilePainting = true
  val haptics = mutableListOf<Haptic>(); val sounds = mutableListOf<Sound>(); var shared: ImageBitmap? = null
  override fun today() = day
  override fun haptic(kind: Haptic) { haptics += kind }
  override fun loadSound(sound: Sound, wav: ByteArray) {}
  override fun play(sound: Sound) { sounds += sound }
  override fun shareImage(image: ImageBitmap, text: String) { shared = image }
}

val levelDir = File("../shared/src/commonMain/composeResources/files/bolum")

/** Birim testinde içerik sağlayıcılar kendiliğinden başlamaz; Compose kaynakları bağlamını buradan alır. */
fun initResources() {
  @Suppress("UNCHECKED_CAST")
  val c = Class.forName("org.jetbrains.compose.resources.AndroidContextProvider") as Class<android.content.ContentProvider>
  val info = android.content.pm.ProviderInfo().apply { authority = "akin.ai6.resources.AndroidContextProvider" }
  org.robolectric.Robolectric.buildContentProvider(c).create(info)
}
