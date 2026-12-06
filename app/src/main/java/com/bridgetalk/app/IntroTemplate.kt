package com.bridgetalk.app

import java.util.Locale

/**
 * Cümlenin tamamı bir tanıtmaysa ("benim adım Yunus, senin adın Rıdvan" / "my name is X, your name is Y")
 * ML Kit'e gitmeden kesin çeviri üretir; çeviri modeli isim yer tutucusuyla bu yapıyı bozuyor ("the attitude").
 * Başka bir şey de söylenmişse null döner, normal çeviri çalışır. Saf Kotlin, birim testlenebilir.
 */
object IntroTemplate {
    private val TR = Locale.forLanguageTag("tr-TR")
    // 1 = benim, 2 = senin, 3 = onun, 4 = bizim
    private val trWord = mapOf(
        "adım" to 1, "ismim" to 1, "adın" to 2, "ismin" to 2, "adı" to 3, "ismi" to 3,
        "adımız" to 4, "ismimiz" to 4, "adınız" to 2, "isminiz" to 2,
    )
    private val trKi = mapOf(
        "benimki" to 1, "benimkisi" to 1, "seninki" to 2, "seninkisi" to 2,
        "onunki" to 3, "onunkisi" to 3, "bizimki" to 4, "bizimkisi" to 4,
    )
    private val trPre = mapOf("benim" to 1, "senin" to 2, "onun" to 3, "bizim" to 4, "sizin" to 2, "onların" to 3)
    private val trFiller = setOf("de", "da", "ise", "şu", "bu")
    private val joiners = setOf("ve", "ile", "and")
    private val enPre = mapOf("my" to 1, "your" to 2, "his" to 3, "her" to 3, "its" to 3, "their" to 3, "our" to 4)
    private val enFiller = setOf("actually", "also", "just", "simply")
    private val stop = setOf("ne", "nedir", "neydi", "kim", "nasıl", "what", "who", "is", "was")

    private class Clause(val person: Int, val name: String)

    private fun clean(t: String) = t.trim { !it.isLetter() }

    private fun name(raw: String?, loc: Locale): String? {
        val w = raw?.let { clean(it) } ?: return null
        if (w.length < 2 || !w.all { it.isLetter() } || w.lowercase(loc) in stop) return null
        return w.replaceFirstChar { it.uppercase(loc) }
    }

    private fun parseTr(text: String): List<Clause>? {
        val raw = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val t = raw.map { clean(it).lowercase(TR) }
        val out = ArrayList<Clause>()
        var i = 0
        while (i < t.size) {
            if (t[i] in joiners) { i++; continue }
            if (t[i] in trPre && i + 1 < t.size && t[i + 1] in trWord) i++
            val person = trWord[t[i]] ?: (if (out.isNotEmpty()) trKi[t[i]] else null) ?: return null
            var j = i + 1
            while (j < t.size - 1 && t[j] in trFiller) j++
            val n = name(raw.getOrNull(j), TR) ?: return null
            out.add(Clause(person, n))
            i = j + 1
        }
        return out.ifEmpty { null }
    }

    private fun parseEn(text: String): List<Clause>? {
        val raw = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val t = raw.map { clean(it).lowercase(Locale.ENGLISH) }
        val out = ArrayList<Clause>()
        var i = 0
        while (i < t.size) {
            if (t[i] in joiners) { i++; continue }
            val person = enPre[t[i]] ?: return null
            var j = i + 1
            if (t.getOrNull(j) == "name") {
                j++
                if (t.getOrNull(j) == "is" || t.getOrNull(j) == "was") j++
            } else if (t.getOrNull(j) == "name's" || t.getOrNull(j) == "name\u2019s") j++
            else return null
            while (j < t.size - 1 && t[j] in enFiller) j++
            val n = name(raw.getOrNull(j), Locale.ENGLISH) ?: return null
            out.add(Clause(person, n))
            i = j + 1
        }
        return out.ifEmpty { null }
    }

    /** Cümlenin tamamı tanıtmaysa hazır çeviri, değilse null. [gender]: 'F'/'M'/null ("onun adı" için). */
    fun render(text: String, fromTurkish: Boolean, gender: Char?): String? {
        val clauses = (if (fromTurkish) parseTr(text) else parseEn(text)) ?: return null
        val parts = clauses.map { c ->
            if (fromTurkish) when (c.person) {
                1 -> "My name is ${c.name}"
                2 -> "Your name is ${c.name}"
                3 -> (if (gender == 'F') "Her" else if (gender == 'M') "His" else "Their") + " name is ${c.name}"
                else -> "Our name is ${c.name}"
            } else when (c.person) {
                1 -> "Benim adım ${c.name}"
                2 -> "Senin adın ${c.name}"
                3 -> "Onun adı ${c.name}"
                else -> "Bizim adımız ${c.name}"
            }
        }
        // Birinci parça büyük harfle, sonrakiler küçük harfle başlar: "My name is X, your name is Y."
        val loc = if (fromTurkish) Locale.ENGLISH else TR
        return parts.mapIndexed { i, p -> if (i == 0) p else p.replaceFirstChar { it.lowercase(loc) } }
            .joinToString(", ") + "."
    }
}
