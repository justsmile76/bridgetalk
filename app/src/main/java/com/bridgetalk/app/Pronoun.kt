package com.bridgetalk.app

import java.util.Locale

/**
 * Türkçe "o" cinsiyetsizdir; çeviri modeli cümleleri tek tek çevirdiği için "O konuşkandır" -> "It/He is talkative" olur.
 * Önceki cümlelerde cinsiyeti belli biri (halam, amcam, abla...) geçtiyse baştaki he/she/it o kişiye göre düzeltilir.
 * Saf Kotlin, birim testlenebilir.
 */
object Pronoun {
    private val TR = Locale.forLanguageTag("tr-TR")
    private val trF = setOf(
        "halam", "halası", "teyze", "teyzem", "teyzesi", "abla", "ablam", "ablası", "anne", "annem", "annesi",
        "kız", "kızım", "kızı", "kadın", "hanım", "karım", "nine", "babaanne", "anneanne",
    )
    private val trM = setOf(
        "amca", "amcam", "amcası", "dayı", "dayım", "dayısı", "abi", "abim", "ağabey", "baba", "babam", "babası",
        "erkek", "oğlum", "oğlu", "bey", "dede", "kocam", "adam",
    )
    private val enF = setOf(
        "she", "her", "aunt", "sister", "mother", "mom", "grandmother", "wife", "girl", "woman", "daughter", "lady",
        "miss", "mrs", "ms",
    )
    private val enM = setOf(
        "he", "him", "his", "uncle", "brother", "father", "dad", "grandfather", "husband", "boy", "man", "son", "mr",
    )
    private val trPron = setOf("o", "onu", "ona", "onun", "ondan", "onda")

    /** Metinde en son geçen cinsiyetli sözcüğe göre 'F' (kadın), 'M' (erkek) ya da null. */
    fun genderOf(text: String, lang: String): Char? {
        val loc = if (lang == "tr") TR else Locale.ENGLISH
        val f = if (lang == "tr") trF else enF
        val m = if (lang == "tr") trM else enM
        var g: Char? = null
        for (raw in text.split(Regex("\\s+"))) {
            val t = raw.trim { !it.isLetter() }.lowercase(loc).substringBefore('\'').substringBefore('’')
            if (t in f) g = 'F' else if (t in m) g = 'M'
        }
        return g
    }

    /** Türkçe cümle "o/onu/ona..." ile başlıyorsa İngilizce çıktıdaki baştaki zamiri [gender]'e göre düzeltir. */
    fun fix(out: String, trText: String, gender: Char?): String {
        if (gender == null) return out
        val first = trText.trim().split(Regex("\\s+")).firstOrNull()?.trim { !it.isLetter() }?.lowercase(TR)
        if (first !in trPron) return out
        val m = Regex("^(He|She|It|His|Her|Its|he|she|it|his|her|its)\\b").find(out) ?: return out
        val w = m.value
        val possessive = w.lowercase() in setOf("his", "her", "its")
        var r = if (possessive) (if (gender == 'F') "her" else "his") else (if (gender == 'F') "she" else "he")
        if (w[0].isUpperCase()) r = r.replaceFirstChar { it.uppercase() }
        return r + out.substring(w.length)
    }
}
