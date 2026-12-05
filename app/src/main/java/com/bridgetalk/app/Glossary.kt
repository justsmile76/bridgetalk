package com.bridgetalk.app

import java.util.Locale

/**
 * Çevrimdışı çeviri modelinin günlük konuşmada zayıf kaldığı kalıplar için küçük sözlük.
 * 1) [exact]: cümle tamamen bilinen bir kalıpsa hazır çeviri verilir (modele gitmez).
 * 2) [prepare]: cümle içindeki argo/kısaltmalar standart söyleyişe çevrilir, sonra modele gider.
 * Bağımsız ve saf Kotlin: birim testlenebilir.
 */
object Glossary {
    private val TR: Locale = Locale.forLanguageTag("tr-TR")

    /** Küçük harf, noktalama yok, tek boşluk. Kesme işareti korunur ("what's"). */
    fun normalize(text: String, turkish: Boolean): String =
        text.replace('’', '\'').replace('‘', '\'')
            .lowercase(if (turkish) TR else Locale.ENGLISH)
            .replace(Regex("[^\\p{L}\\p{N}\\s']"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    // Anahtarlar normalize edilmiş biçimde yazılır.
    private val trToEn: Map<String, String> = mapOf(
        "nereye gidiyorsun" to "Where are you going?",
        "nereye gidiyorsunuz" to "Where are you going?",
        "ne yapıyorsun" to "What are you doing?",
        "ne yapıyorsunuz" to "What are you doing?",
        "nasılsın" to "How are you?",
        "nasılsınız" to "How are you?",
        "ne haber" to "What's up?",
        "naber" to "What's up?",
        "selam dostum ne haber" to "Hey buddy, what's up?",
        "selam dostum" to "Hey buddy!",
        "dostum" to "Buddy",
        "günaydın" to "Good morning!",
        "iyi akşamlar" to "Good evening!",
        "iyi geceler" to "Good night!",
        "teşekkürler" to "Thanks!",
        "teşekkür ederim" to "Thank you!",
        "sağ ol" to "Thanks!",
        "sağol" to "Thanks!",
        "rica ederim" to "You're welcome.",
        "özür dilerim" to "I'm sorry.",
        "affedersin" to "Excuse me.",
        "affedersiniz" to "Excuse me.",
        "pardon" to "Excuse me.",
        "anlamadım" to "I didn't understand.",
        "bilmiyorum" to "I don't know.",
        "tekrar eder misin" to "Could you repeat that?",
        "tekrar eder misiniz" to "Could you repeat that?",
        "yavaş konuşur musun" to "Could you speak slower?",
        "yavaş konuşur musunuz" to "Could you speak slower?",
        "nerelisin" to "Where are you from?",
        "nerelisiniz" to "Where are you from?",
        "adın ne" to "What's your name?",
        "adınız ne" to "What's your name?",
        "ne kadar" to "How much is it?",
        "tuvalet nerede" to "Where is the bathroom?",
        "yardım eder misin" to "Can you help me?",
        "yardım eder misiniz" to "Can you help me?",
        "hoş geldin" to "Welcome!",
        "hoş geldiniz" to "Welcome!",
        "görüşürüz" to "See you later!",
        "hoşça kal" to "Goodbye!",
        "hoşça kalın" to "Goodbye!",
        "evet" to "Yes.",
        "hayır" to "No.",
        "tamam" to "Okay.",
    )

    private val enToTr: Map<String, String> = mapOf(
        "what's up" to "Naber?",
        "whats up" to "Naber?",
        "how are you" to "Nasılsın?",
        "where are you going" to "Nereye gidiyorsun?",
        "what are you doing" to "Ne yapıyorsun?",
        "good morning" to "Günaydın!",
        "good evening" to "İyi akşamlar!",
        "good night" to "İyi geceler!",
        "thank you" to "Teşekkür ederim!",
        "thanks" to "Teşekkürler!",
        "you're welcome" to "Rica ederim.",
        "i'm sorry" to "Özür dilerim.",
        "sorry" to "Özür dilerim.",
        "excuse me" to "Affedersiniz.",
        "i don't understand" to "Anlamıyorum.",
        "i don't know" to "Bilmiyorum.",
        "could you repeat that" to "Tekrar eder misin?",
        "can you repeat that" to "Tekrar eder misin?",
        "say that again" to "Tekrar eder misin?",
        "could you speak slower" to "Yavaş konuşur musun?",
        "can you speak slower" to "Yavaş konuşur musun?",
        "where are you from" to "Nerelisin?",
        "what's your name" to "Adın ne?",
        "how much is it" to "Bu ne kadar?",
        "where is the bathroom" to "Tuvalet nerede?",
        "where is the toilet" to "Tuvalet nerede?",
        "can you help me" to "Bana yardım eder misin?",
        "welcome" to "Hoş geldin!",
        "see you later" to "Görüşürüz!",
        "goodbye" to "Hoşça kal!",
        "bye" to "Hoşça kal!",
        "hello" to "Merhaba!",
        "hi" to "Merhaba!",
        "yes" to "Evet.",
        "no" to "Hayır.",
        "okay" to "Tamam.",
    )

    /** Cümle tamamen bilinen bir kalıpsa hazır çeviriyi verir, değilse null. */
    fun exact(text: String, fromTurkish: Boolean): String? {
        val key = normalize(text, fromTurkish)
        return (if (fromTurkish) trToEn else enToTr)[key]
    }

    private val opts = setOf(RegexOption.IGNORE_CASE)
    private fun word(w: String) = Regex("(?<![\\p{L}])" + Regex.escape(w) + "(?![\\p{L}])", opts)

    // Argo/kısaltma -> standart söyleyiş (model standart dili çok daha iyi çevirir).
    private val trRewrites: List<Pair<Regex, String>> = listOf(
        word("dostum") to "arkadaşım",
        word("kanka") to "arkadaşım",
        word("naber") to "nasılsın",
        Regex("(?<![\\p{L}])ne haber\\s*[?.!]*\\s*$", opts) to "nasılsın",
        word("tmm") to "tamam",
        word("valla") to "gerçekten",
        word("yok artık") to "olamaz",
    )

    private val enRewrites: List<Pair<Regex, String>> = listOf(
        word("gonna") to "going to",
        word("wanna") to "want to",
        word("gotta") to "have to",
        word("lemme") to "let me",
        word("gimme") to "give me",
        word("dunno") to "don't know",
        word("y'all") to "you all",
        word("dude") to "my friend",
        word("buddy") to "my friend",
        word("bro") to "my friend",
        word("mate") to "my friend",
        Regex("(?<![\\p{L}])what'?s up\\s*[?.!]*\\s*$", opts) to "how are you",
    )

    /** Modele gitmeden önce argo/kısaltmaları standart söyleyişe çevirir. */
    fun prepare(text: String, fromTurkish: Boolean): String {
        var out = text
        for ((re, to) in if (fromTurkish) trRewrites else enRewrites) out = re.replace(out, to)
        return out
    }

    // --- Korunan isimler: Barış/Umut gibi hem isim hem sözcük olanlar çevrilmesin ---

    /** Modele giden metin ([text]) ve çeviri çıktısındaki yer tutucuları isimlere geri koyan [restore]. */
    class Protected(val text: String, private val back: List<Pair<String, String>>) {
        fun restore(out: String): String {
            var r = out
            for ((ph, name) in back) {
                r = Regex(Regex.escape(ph), RegexOption.IGNORE_CASE).replace(r, Regex.escapeReplacement(name))
            }
            return r
        }
    }

    // Model bunları bilinmeyen özel isim sayıp olduğu gibi bırakır.
    private val placeholders = listOf(
        "Zorvan", "Kelmir", "Tavrin", "Belsor", "Yumeko", "Drakel", "Mirvan", "Sotrel",
        "Hanvir", "Pelmor", "Ostrav", "Quelin",
    )
    private const val TR_SUFFIX =
        "(?:ya|ye|yı|yi|yu|yü|nın|nin|nun|nün|dan|den|tan|ten|da|de|ta|te|yla|yle|la|le|ın|in|un|ün|ım|im|um|üm|a|e|ı|i|u|ü)"

    /** Listedeki isimleri yer tutucuyla değiştirir; Türkçe ekleri ("barışa", "Barış'ın") ve İngilizce 's korunur. */
    fun protect(text: String, names: List<String>, fromTurkish: Boolean): Protected {
        var out = text
        val back = mutableListOf<Pair<String, String>>()
        names.map { it.trim() }.filter { it.isNotEmpty() }.take(placeholders.size)
            .forEachIndexed { i, name ->
                val ph = placeholders[i]
                val suffix = if (fromTurkish) "['’]?($TR_SUFFIX)?" else "(['’]s)?"
                val re = Regex("(?<![\\p{L}])" + Regex.escape(name) + suffix + "(?![\\p{L}])", opts)
                var hit = false
                out = re.replace(out) { m ->
                    hit = true
                    val suf = m.groups[1]?.value.orEmpty()
                    ph + if (suf.isEmpty()) "" else if (fromTurkish) "'$suf" else suf
                }
                if (hit) back.add(ph to name)
            }
        return Protected(out, back)
    }
}
