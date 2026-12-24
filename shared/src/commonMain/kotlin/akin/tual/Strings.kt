package akin.tual

import androidx.compose.runtime.staticCompositionLocalOf

/** Bütün metinler. Yeni metin iki dilde birden yazılır. */
interface Strings {
  val code: String
  val levelNames: List<String>
  val tabLevels: String; val tabDaily: String; val tabGallery: String; val tabSettings: String
  val start: String; val resume: String; val open: String
  fun levelNo(n: Int): String
  fun levelCount(n: Int): String
  fun completed(n: Int): String
  fun meta(colors: Int, parts: Int): String
  fun percent(p: Int): String
  fun hints(n: Int): String
  fun left(n: Int): String
  val fit: String; val back: String; val menu: String; val close: String
  val menuTitle: String; val showFinished: String; val bigNumbers: String; val sound: String
  val restart: String; val restartAsk: String; val restartText: String; val cancel: String; val backToPaint: String; val toLevels: String
  fun wrongNumber(n: Int): String
  val noHints: String; val tutorial: String; val freeTip: String; val bareTip: String
  /** Rengin daha kaç yerde kullanılacağı */
  fun uses(n: Int): String
  fun finished(name: String): String
  fun finishedText(parts: Int, colors: Int): String
  /** Başarı yüzdesinin altındaki küçük etiket */
  val success: String
  fun rightWrong(right: Int, wrong: Int): String
  val allRight: String; val fixWrong: String; val rate: String; val adChoices: String
  val offerTitle: String; val offerText: String; val watchAd: String; val adNotReady: String
  val lastParts: String; val freeHint: String; val showCounts: String; val dailyGift: String
  fun hintsEarned(n: Int): String
  val replay: String; val share: String
  fun next(n: Int, name: String): String
  val allDone: String
  fun shareText(name: String): String
  val dailyTitle: String; val dailyOpen: String; val dailyResume: String; val dailySeen: String
  fun streak(n: Int): String
  val weekdays: List<String>; val weekdaysLong: List<String>; val months: List<String>
  fun date(day: Int, month: Int, weekday: Int): String
  val galleryTitle: String; val galleryEmpty: String; val galleryEmptyText: String; val galleryStart: String
  fun painted(n: Int): String
  val again: String; val againAsk: String; val againText: String
  val settingsTitle: String; val paintGroup: String; val lookGroup: String; val aboutGroup: String
  val vibration: String; val theme: String; val themes: List<String>; val language: String; val systemLang: String
  val privacy: String; val support: String; val version: String; val images: String; val imagesText: String; val licenses: String; val licensesText: String
  val loadError: String; val retry: String
  fun regionState(filled: Int, total: Int): String
}

object Tr : Strings {
  override val code = "tr"
  override val levelNames = ("Şakayık|Limon dalı|Kelebek|Nilüfer|Baykuş|Ayçiçeği|Narlar|Yunus|Laleler|Tavşan|Deniz feneri|Tilki|Kahve keyfi|Kuğular|Orkideler|Panda|Bisiklet|Geyik|" +
    "Deniz kaplumbağası|Penceredeki kedi|Yel değirmeni|Beyaz at|Kiraz bahçesi|Kurt|Göl evi|Tavus kuşu|Pastane|Kaplan|Lavanta tarlası|Papağan|Kanal ve gondol|Keman ve güller|" +
    "Kış köyü|Süslü fil|Kütüphane|Akdeniz sokağı|Mercan resifi|Ejderha|Buharlı tren|Kapadokya|Fener çarşısı|Boğaz yalıları|Ağaç ev|Leopar|Sonbahar perisi|Şelaleli şato|" +
    "Atlıkarınca|Balo maskesi|Çiçekçi dükkânı|Buz kraliçesi").split("|")
  override val tabLevels = "Bölümler"; override val tabDaily = "Bugün"; override val tabGallery = "Galerim"; override val tabSettings = "Ayarlar"
  override val start = "Boyamaya başla"; override val resume = "Boyamaya devam et"; override val open = "Resmi gör"
  override fun levelNo(n: Int) = "Bölüm $n"
  override fun levelCount(n: Int) = "$n bölüm"
  override fun completed(n: Int) = "$n tamamlandı"
  override fun meta(colors: Int, parts: Int) = "$colors renk, $parts parça"
  override fun percent(p: Int) = "%$p"
  override fun hints(n: Int) = "İpucu: $n"
  override fun left(n: Int) = "Kalan: $n"
  override val fit = "Sığdır"; override val back = "Geri"; override val menu = "Menü"; override val close = "Kapat"
  override val menuTitle = "Oyun menüsü"; override val showFinished = "Bitmiş halini göster"; override val bigNumbers = "Büyük numaralar"
  override val sound = "Boyama sesi"
  override val restart = "Baştan başla"; override val restartAsk = "Baştan başlansın mı?"; override val restartText = "Bu resimde boyadığın bütün parçalar silinir."
  override val cancel = "Vazgeç"; override val backToPaint = "Boyamaya dön"; override val toLevels = "Bölümlere çık"
  override fun wrongNumber(n: Int) = "Bu parçanın numarası $n"
  override val noHints = "İpucun bitti. Bitirdiğin her resim 3 ipucu kazandırır."
  override val tutorial = "Alttan bir renk seç, aynı numaralı parçalara dokun. İki parmağınla yakınlaştır."
  override val freeTip = "Rengi seç, aynı numaralı parçaları kendin bul. Rengin altındaki sayı, kaç yerde daha kullanılacağını gösterir."
  override val bareTip = "Bundan sonra kaç yer kaldığı yazmaz. İstersen menüden yeniden açabilirsin."
  override fun uses(n: Int) = "$n yerde daha"
  override val success = "başarı"; override fun rightWrong(right: Int, wrong: Int) = "$right parça doğru, $wrong parça yanlış."
  override val allRight = "Bütün parçalar doğru."; override val fixWrong = "Yanlışları düzelt"; override val rate = "Bizi puanla, destek ol"; override val adChoices = "Reklam tercihleri"
  override fun finished(name: String) = "$name bitti"
  override fun finishedText(parts: Int, colors: Int) = "$parts parçayı $colors renkle boyadın."
  override val offerTitle = "İpucun bitti"; override val offerText = "Kısa bir reklam izle, $HINTS_PER_AD ipucu kazan. Bitirdiğin her yeni resim de $HINTS_PER_PICTURE ipucu kazandırır."
  override val watchAd = "Reklam izle"; override val adNotReady = "Reklam şu an hazır değil. Biraz sonra yeniden dene."
  override val lastParts = "Son $LAST_PARTS parça kaldı, yerleri işaretlendi. Artık ipucu da ücretsiz."; override val freeHint = "Göster"
  override val showCounts = "Renk sayılarını hep göster"; override val dailyGift = "Bugün bitirirsen $HINTS_PER_DAILY ipucu hediye"
  override fun hintsEarned(n: Int) = "$n ipucu kazandın"
  override val replay = "Baştan izle"; override val share = "Paylaş"
  override fun next(n: Int, name: String) = "Bölüm $n: $name"
  override val allDone = "Bölümlere dön"
  override fun shareText(name: String) = "$name resmini Tual'de boyadım."
  override val dailyTitle = "Günün resmi"; override val dailyOpen = "Bugünün resmini aç"; override val dailyResume = "Boyamaya devam et"; override val dailySeen = "Bitirdiğin resmi gör"
  override fun streak(n: Int) = when (n) { 0 -> "Bugün boyamaya başla"; 1 -> "Bugün boyadın"; else -> "$n gündür üst üste boyuyorsun" }
  override val weekdays = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
  override val weekdaysLong = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")
  override val months = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
  override fun date(day: Int, month: Int, weekday: Int) = "$day ${months[month - 1]} ${weekdaysLong[weekday]}"
  override val galleryTitle = "Galerim"; override val galleryEmpty = "Henüz bitmiş resmin yok"
  override val galleryEmptyText = "Bitirdiğin resimler burada birikir. Buradan paylaşabilir ve boyamanı yeniden izleyebilirsin."; override val galleryStart = "İlk resmini boya"
  override fun painted(n: Int) = "$n resim boyadın"
  override val again = "Yeniden boya"; override val againAsk = "Yeniden boyansın mı?"; override val againText = "Resim boş haline döner. Bitirdiğin bölüm sayısı değişmez."
  override val settingsTitle = "Ayarlar"; override val paintGroup = "Boyama"; override val lookGroup = "Ses ve görünüm"; override val aboutGroup = "Uygulama"
  override val vibration = "Titreşim"; override val theme = "Görünüm"; override val themes = listOf("Sistem", "Açık", "Koyu")
  override val language = "Dil"; override val systemLang = "Sistem"
  override val privacy = "Gizlilik politikası"; override val support = "Yardım ve destek"
  override val version = "Sürüm"; override val images = "Resimler hakkında"; override val imagesText = "Oyundaki resimler Tual için yapay zekâ ile üretildi, tek tek seçildi ve boyama sayfasına dönüştürüldü."
  override val licenses = "Lisanslar"; override val licensesText = "Yazı tipleri: Gabarito ve Figtree (SIL Open Font License 1.1).\nSimgeler: Lucide (ISC lisansı).\nResim üretimi: Stable Diffusion XL 1.0 (CreativeML Open RAIL++-M)."
  override val loadError = "Resim açılamadı"; override val retry = "Yeniden dene"
  override fun regionState(filled: Int, total: Int) = "$total parçadan $filled boyandı"
}

object En : Strings {
  override val code = "en"
  override val levelNames = ("Peony|Lemon branch|Butterfly|Water lily|Owl|Sunflower|Pomegranates|Dolphin|Tulips|Rabbit|Lighthouse|Fox|Coffee time|Swans|Orchids|Panda|Bicycle|Deer|" +
    "Sea turtle|Cat by the window|Windmill|White horse|Cherry garden|Wolf|Lake house|Peacock|Patisserie|Tiger|Lavender field|Parrot|Canal and gondola|Violin and roses|" +
    "Winter village|Festive elephant|Library|Mediterranean street|Coral reef|Dragon|Steam train|Cappadocia|Lantern bazaar|Bosphorus houses|Tree house|Leopard|Autumn fairy|Waterfall castle|" +
    "Carousel|Ball mask|Flower shop|Ice queen").split("|")
  override val tabLevels = "Levels"; override val tabDaily = "Today"; override val tabGallery = "Gallery"; override val tabSettings = "Settings"
  override val start = "Start painting"; override val resume = "Continue painting"; override val open = "View picture"
  override fun levelNo(n: Int) = "Level $n"
  override fun levelCount(n: Int) = "$n levels"
  override fun completed(n: Int) = "$n completed"
  override fun meta(colors: Int, parts: Int) = "$colors colors, $parts parts"
  override fun percent(p: Int) = "$p%"
  override fun hints(n: Int) = "Hints: $n"
  override fun left(n: Int) = "Left: $n"
  override val fit = "Fit"; override val back = "Back"; override val menu = "Menu"; override val close = "Close"
  override val menuTitle = "Game menu"; override val showFinished = "Show finished picture"; override val bigNumbers = "Large numbers"
  override val sound = "Painting sound"
  override val restart = "Start over"; override val restartAsk = "Start over?"; override val restartText = "Every part you painted in this picture will be cleared."
  override val cancel = "Cancel"; override val backToPaint = "Back to painting"; override val toLevels = "Exit to levels"
  override fun wrongNumber(n: Int) = "This part is number $n"
  override val noHints = "You are out of hints. Every picture you finish earns 3 hints."
  override val tutorial = "Pick a color below, then tap the parts with the same number. Pinch to zoom in."
  override val freeTip = "Pick a color and find the matching numbers yourself. The count under a color shows how many places are left for it."
  override val bareTip = "From here on the counts are gone. You can turn them back on in the menu."
  override fun uses(n: Int) = if (n == 1) "1 more place" else "$n more places"
  override val success = "accuracy"; override fun rightWrong(right: Int, wrong: Int) = "$right parts right, $wrong wrong."
  override val allRight = "Every part is right."; override val fixWrong = "Fix mistakes"; override val rate = "Rate and support us"; override val adChoices = "Ad choices"
  override fun finished(name: String) = "$name finished"
  override fun finishedText(parts: Int, colors: Int) = "You painted $parts parts with $colors colors."
  override val offerTitle = "You are out of hints"; override val offerText = "Watch a short ad to get $HINTS_PER_AD hints. Every new picture you finish also earns $HINTS_PER_PICTURE."
  override val watchAd = "Watch ad"; override val adNotReady = "No ad is ready right now. Try again in a moment."
  override val lastParts = "Only $LAST_PARTS parts left, now marked for you. Hints are free from here."; override val freeHint = "Show me"
  override val showCounts = "Always show color counts"; override val dailyGift = "Finish it today for $HINTS_PER_DAILY extra hint"
  override fun hintsEarned(n: Int) = if (n == 1) "You earned 1 hint" else "You earned $n hints"
  override val replay = "Replay"; override val share = "Share"
  override fun next(n: Int, name: String) = "Level $n: $name"
  override val allDone = "Back to levels"
  override fun shareText(name: String) = "I painted $name in Tual."
  override val dailyTitle = "Picture of the day"; override val dailyOpen = "Open today's picture"; override val dailyResume = "Continue painting"; override val dailySeen = "View finished picture"
  override fun streak(n: Int) = when (n) { 0 -> "Start painting today"; 1 -> "You painted today"; else -> "$n days in a row" }
  override val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
  override val weekdaysLong = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
  override val months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
  override fun date(day: Int, month: Int, weekday: Int) = "${weekdaysLong[weekday]}, ${months[month - 1]} $day"
  override val galleryTitle = "Gallery"; override val galleryEmpty = "No finished pictures yet"
  override val galleryEmptyText = "Pictures you finish are kept here. You can share them and watch your painting again."; override val galleryStart = "Paint your first picture"
  override fun painted(n: Int) = if (n == 1) "1 picture painted" else "$n pictures painted"
  override val again = "Paint again"; override val againAsk = "Paint this again?"; override val againText = "The picture goes back to blank. Your completed level count stays the same."
  override val settingsTitle = "Settings"; override val paintGroup = "Painting"; override val lookGroup = "Sound and appearance"; override val aboutGroup = "App"
  override val vibration = "Vibration"; override val theme = "Appearance"; override val themes = listOf("System", "Light", "Dark")
  override val language = "Language"; override val systemLang = "System"
  override val privacy = "Privacy policy"; override val support = "Help and support"
  override val version = "Version"; override val images = "About the pictures"; override val imagesText = "The pictures were generated with AI for Tual, then picked one by one and turned into coloring pages."
  override val licenses = "Licenses"; override val licensesText = "Fonts: Gabarito and Figtree (SIL Open Font License 1.1).\nIcons: Lucide (ISC License).\nImage generation: Stable Diffusion XL 1.0 (CreativeML Open RAIL++-M)."
  override val loadError = "The picture could not be opened"; override val retry = "Try again"
  override fun regionState(filled: Int, total: Int) = "$filled of $total parts painted"
}

fun stringsFor(code: String): Strings = if (code == "tr") Tr else En
val LocalStrings = staticCompositionLocalOf<Strings> { Tr }
