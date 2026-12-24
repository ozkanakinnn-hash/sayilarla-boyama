@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package akin.tual.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSLocale
import platform.Foundation.NSString
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.localTimeZone
import platform.Foundation.preferredLanguages
import platform.Foundation.secondsFromGMT
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import kotlin.math.floor

/** Application Support: iPhone'un iCloud yedeğine kendiliğinden girer. */
private object IosFiles : Files {
  private val dir = NSHomeDirectory() + "/Library/Application Support"
  init { NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null) }
  override fun read(name: String): String? = NSString.stringWithContentsOfFile("$dir/$name", NSUTF8StringEncoding, null)
  override fun write(name: String, text: String) { NSString.create(string = text).writeToFile("$dir/$name", true, NSUTF8StringEncoding, null) }
}

private fun ByteArray.data(): NSData = usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

object IosPlatform : Platform {
  override val files: Files = IosFiles
  override val appVersion = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""
  override val languageCode get() = (NSLocale.preferredLanguages.firstOrNull() as? String ?: "en").substringBefore('-')
  override val edgeBackWhilePainting = false
  override fun today(): Int = floor((NSDate().timeIntervalSince1970 + NSTimeZone.localTimeZone.secondsFromGMT) / 86_400).toInt()

  private val light by lazy { UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight) }
  private val notice by lazy { UINotificationFeedbackGenerator() }
  override fun haptic(kind: Haptic) = when (kind) {
    Haptic.TICK -> light.impactOccurred()
    Haptic.SUCCESS -> notice.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
    Haptic.WRONG -> notice.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
  }

  /** Art arda dokunuşta ses kesilmesin diye her sesten üç çalar sırayla kullanılır. */
  private val players = HashMap<Sound, List<AVAudioPlayer>>(); private val turn = HashMap<Sound, Int>()
  override fun loadSound(sound: Sound, wav: ByteArray) {
    AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryAmbient, null) // sessiz anahtarına ve çalan müziğe uyar
    val data = wav.data(); players[sound] = List(3) { AVAudioPlayer(data = data, error = null).apply { volume = SOUND_VOLUME; prepareToPlay() } }
  }
  override fun play(sound: Sound) {
    val list = players[sound] ?: return; val i = turn[sound] ?: 0; turn[sound] = (i + 1) % list.size
    list[i].apply { currentTime = 0.0; play() }
  }

  fun topController(): UIViewController? {
    val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    val window = scene?.windows?.firstOrNull { (it as? UIWindow)?.isKeyWindow() == true } as? UIWindow ?: scene?.windows?.firstOrNull() as? UIWindow
    var top = window?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
  }

  /** App Store numarası `iosApp/project.yml` içindeki APP_STORE_ID; boşken düğme hiç görünmez. */
  private val storeId = (NSBundle.mainBundle.objectForInfoDictionaryKey("AppStoreID") as? String).orEmpty().trim()
  override val canRate = storeId.isNotEmpty()
  override fun openRating() = openUrl("https://apps.apple.com/app/id$storeId?action=write-review")
  override fun openUrl(url: String) { UIApplication.sharedApplication.openURL(NSURL.URLWithString(url) ?: return, emptyMap<Any?, Any>(), null) }

  override fun shareImage(image: ImageBitmap, text: String) {
    val jpg = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.JPEG, 93)?.bytes ?: return
    val top = topController() ?: return
    val c = UIActivityViewController(listOfNotNull(UIImage.imageWithData(jpg.data()), text), null)
    c.popoverPresentationController?.sourceView = top.view
    top.presentViewController(c, true, null)
  }
}

/** Durum çubuğu ve sistem pencereleri uygulamanın seçili temasını izler. */
@Composable actual fun SystemBars(dark: Boolean) {
  val style = if (dark) UIUserInterfaceStyle.UIUserInterfaceStyleDark else UIUserInterfaceStyle.UIUserInterfaceStyleLight
  androidx.compose.runtime.SideEffect { IosPlatform.topController()?.let { if (it.overrideUserInterfaceStyle != style) it.overrideUserInterfaceStyle = style } }
}

actual fun ImageBitmap.frozen(): ImageBitmap = asSkiaBitmap().makeClone().apply { setImmutable() }.asComposeImageBitmap()
