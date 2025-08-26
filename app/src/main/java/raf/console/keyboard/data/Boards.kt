package raf.console.keyboard.data

// ---------- LAYOUTS ----------

data class KeyboardLayout(
    val id: String,
    val displayName: String,
    val shortCode: String,
    val isRtl: Boolean,
    val rows: List<List<String>>,
    val spaceLabel: String          // ← НОВОЕ: подпись на пробеле
)

object Layouts {
    private val EN = KeyboardLayout(
        id = "en", displayName = "English", shortCode = "EN", isRtl = false,
        rows = listOf(
            listOf("q","w","e","r","t","y","u","i","o","p"),
            listOf("a","s","d","f","g","h","j","k","l"),
            listOf("z","x","c","v","b","n","m")
        ),
        spaceLabel = "Space"
    )
    private val RU = KeyboardLayout(
        id = "ru", displayName = "Русский", shortCode = "RU", isRtl = false,
        rows = listOf(
            listOf("й","ц","у","к","е","н","г","ш","щ","з","х","ъ"),
            // 11 клавиш
            listOf("ф","ы","в","а","п","р","о","л","д","ж","э"),
            // 10 клавиш
            listOf("я","ч","с","м","и","т","ь","б","ю","ё")
        ),
        spaceLabel = "Пробел"
    )
    private val TT = KeyboardLayout(
        id = "tt", displayName = "Татарский", shortCode = "TT", isRtl = false,
        rows = listOf(
            listOf("й","ц","у","к","е","ң","г","ш","щ","з","х","ө"),
            listOf("ф","ы","в","а","п","ә","р","о","л","д","ж","э"),
            listOf("я","ч","с","м","и","т","җ","ь","б","ю","ү","һ")
        ),
        spaceLabel = "Бушлык"
    )
    private val AR = KeyboardLayout(
        id = "ar", displayName = "العربية", shortCode = "AR", isRtl = true,
        rows = listOf(
            listOf("ض","ص","ث","ق","ف","غ","ع","ه","خ","ح","ج"),
            listOf("ش","س","ي","ب","ل","ا","ت","ن","م","ك","ط"),
            listOf("ئ","ء","ؤ","ر","لا","ى","ة","و","ز","ظ")
        ),
        spaceLabel = "مسافة"
    )
    private val HE = KeyboardLayout(
        id = "he", displayName = "עברית", shortCode = "HE", isRtl = true,
        rows = listOf(
            listOf("ק","ר","א","ט","ו","ן","ם","פ"),
            listOf("ש","ד","ג","כ","ע","י","ח","ל","ך","ף"),
            listOf("ז","ס","ב","ה","נ","מ","צ","ת","ץ")
        ),
        spaceLabel = "רווח"
    )
    private val OTA = KeyboardLayout(
        id = "ota", displayName = "Старотатарский", shortCode = "OTA", isRtl = true,
        rows = listOf(
            listOf("ق","و","ە","ر","ت","ی","ۇ","ى","ؤ","ء"),
            listOf("ا","س","د","ف","گ","ھ","ج","چ","ل","ك","پ"),
            listOf("ز","ش","ې","ب","ن","م","ڭ","ۆ","ء","،",".")
        ),
        spaceLabel = "اۋرا"
    )

    private val all = listOf(EN, RU, TT, AR, HE, OTA)
    val defaultId: String = EN.id

    fun byId(id: String?): KeyboardLayout = all.find { it.id == id } ?: all.first()
    fun nextId(id: String?): String {
        val i = all.indexOfFirst { it.id == id }; return if (i < 0) all.first().id else all[(i+1)%all.size].id
    }

    // ↓ понадобится для лонг-тапа по 🌐
    fun allForPicker(): List<KeyboardLayout> = all
}
