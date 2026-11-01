package com.msajed.tv.data

/**
 * Rotating texts. TODO: move to a local DB synced from the backend.
 * IMPORTANT: every Quran verse / hadith must be reviewed against a verified source before release.
 */
data class ContentItem(val text: String, val source: String)

object Content {

    val preAdhan = listOf(
        ContentItem(
            "إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا",
            "سورة النساء ١٠٣",
        ),
        ContentItem(
            "حَافِظُوا عَلَى الصَّلَوَاتِ وَالصَّلَاةِ الْوُسْطَىٰ وَقُومُوا لِلَّهِ قَانِتِينَ",
            "سورة البقرة ٢٣٨",
        ),
        ContentItem("اللهم افتح لي أبواب رحمتك", "دعاء دخول المسجد — رواه مسلم"),
    )

    val betweenAdhanAndIqama = listOf(
        ContentItem("الدعاء لا يُرد بين الأذان والإقامة", "رواه أبو داود والترمذي"),
        ContentItem("فضلاً أغلق جوالك قبل الدخول في الصلاة", ""),
        ContentItem("استووا واعتدلوا وسدوا الفُرَج", ""),
    )

    val afterPrayer = listOf(
        ContentItem(
            "أستغفر الله، أستغفر الله، أستغفر الله\nاللهم أنت السلام ومنك السلام تباركت يا ذا الجلال والإكرام",
            "رواه مسلم",
        ),
        ContentItem(
            "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير",
            "متفق عليه",
        ),
        ContentItem("سبحان الله ٣٣ — الحمد لله ٣٣ — الله أكبر ٣٣", "رواه مسلم"),
    )

    val khutbah = ContentItem("الإنصات للخطبة", "إذا قلت لصاحبك يوم الجمعة أنصت والإمام يخطب فقد لغوت — متفق عليه")
}
