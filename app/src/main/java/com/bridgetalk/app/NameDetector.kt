package com.bridgetalk.app

import java.util.Locale

/**
 * Hem isim hem sözcük olan kelimeleri (Barış, Özgür, Hope...) bağlamdan isim olarak yakalar.
 * Çıktı, [Glossary.protect] ile çeviriden korunacak isimlerdir. Saf Kotlin, birim testlenebilir.
 */
object NameDetector {
    private class Rules(
        val locale: Locale,
        val ambiguous: Set<String>,
        val nameBefore: Set<String>,
        val wordBefore: Set<String>,
        val suffixes: Set<String>,
        val verbs: Set<String>,
        val verbRegex: Regex?,
        val colloc: Map<String, List<String>>,
    )

    private fun parse(src: String, locale: Locale): Rules {
        val sec = HashMap<String, MutableList<String>>()
        var cur = ""
        for (line in src.lines().map { it.trim() }.filter { it.isNotEmpty() }) {
            if (line.startsWith("[")) { cur = line.trim('[', ']'); sec.getOrPut(cur) { mutableListOf() } }
            else sec.getOrPut(cur) { mutableListOf() }.add(line)
        }
        fun words(k: String) = sec[k].orEmpty().flatMap { it.split(Regex("\\s+")) }.map { it.lowercase(locale) }.toSet()
        return Rules(
            locale, words("ambiguous"), words("name_before"), words("word_before"), words("suffixes"), words("verbs"),
            sec["verb_regex"]?.firstOrNull()?.let { Regex(it) },
            sec["collocation"].orEmpty().associate { l ->
                val (k, v) = l.split(":", limit = 2)
                k.trim().lowercase(locale) to v.trim().split(Regex("\\s+")).map { it.lowercase(locale) }
            },
        )
    }

    private val rules = mapOf(
        "tr" to parse(NameData.TR, Locale.forLanguageTag("tr-TR")),
        "en" to parse(NameData.EN, Locale.ENGLISH),
    )

    /** [known]: bu konuşmada daha önce isim sayılanlar (konuşma hafızası); olumsuz sinyaller yine de ağır basabilir.
     * Metindeki, bağlamdan isim sayılan belirsiz kelimeleri (baş harfi büyük) döndürür. */
    fun detect(text: String, lang: String, known: Collection<String> = emptyList()): List<String> {
        val r = rules[lang] ?: return emptyList()
        val raw = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        fun clean(t: String) = t.trim { !it.isLetter() }.lowercase(r.locale)
        val toks = raw.map { clean(it) }
        val knownLower = known.map { it.lowercase(r.locale) }.toSet()
        val found = LinkedHashSet<String>()
        for (i in toks.indices) {
            val entry = r.ambiguous.firstOrNull { e ->
                toks[i] == e || (toks[i].startsWith(e) && toks[i].removePrefix(e).trim('\'', '’') in r.suffixes)
            } ?: continue
            val prev = toks.getOrNull(i - 1)
            val next = toks.getOrNull(i + 1)
            var score = 0
            if (entry in knownLower) score += 2                                           // bu konuşmada isim olarak görüldü
            if ((1..2).any { toks.getOrNull(i - it) in r.nameBefore }) score += 2
            if (prev != null && prev in r.wordBefore) score -= 2
            if (raw[i].firstOrNull()?.isUpperCase() == true && i > 0) score += 2        // STT büyük harf verdiyse
            if (raw[i].contains('\'') || raw[i].contains('’')) score += 2                 // Özgür'e gibi
            if (i == 0 && raw[i].endsWith(",")) score += 2                                // hitap: "Özgür, gel"
            val subject = i == 0 || prev == "ve" || prev == "and"
            if (subject) {                                                                // fiil sonraki 4 kelimede
                val ahead = toks.subList(i + 1, minOf(toks.size, i + 5))
                if (ahead.any { it in r.verbs || r.verbRegex?.matches(it) == true }) score += 2
            }
            if (next != null && (next.endsWith("mak") || next.endsWith("mek"))) score -= 3 // "özgür olmak..."
            if (next != null && r.colloc[entry].orEmpty().any { next.startsWith(it) }) score -= 3
            if (score >= 2) found.add(entry.replaceFirstChar { it.uppercase(r.locale) })
        }
        return found.toList()
    }

    // Tanıtma kalıpları: güçlüler her zaman, zayıflar yalnızca baş harf büyükse ve yaygın sözcük değilse isim alır.
    private val introStrong = mapOf(
        "tr" to (listOf(
            "ismim", "ismin", "ismi", "ismimiz", "isminiz", "adım", "adın", "adı", "adımız", "adınız", "adları",
        ).map { listOf(it) }),
        "en" to listOf(
            listOf("name", "is"), listOf("name", "was"), listOf("name's"), listOf("name’s"),
            listOf("call", "me"), listOf("call", "him"), listOf("call", "her"), listOf("call", "them"),
            listOf("called"), listOf("named"),
        ),
    )
    private val introWeak = mapOf(
        "tr" to listOf(listOf("ben")),
        "en" to listOf(
            listOf("i'm"), listOf("i’m"), listOf("i", "am"), listOf("this", "is"),
            listOf("he's"), listOf("he’s"), listOf("she's"), listOf("she’s"), listOf("he", "is"), listOf("she", "is"),
        ),
    )
    // "seninkisi Yunus": yalnızca aynı cümlede isim/ad sözcüğü varsa geçerli (yoksa "seninki güzel" yanlış yakalanır)
    private val trPossessive = listOf("benimki", "benimkisi", "seninki", "seninkisi", "onunki", "onunkisi", "bizimki", "bizimkisi")
        .map { listOf(it) }
    private val trNameWords = setOf("ismim", "ismin", "ismi", "ismimiz", "isminiz", "adım", "adın", "adı", "adımız", "adınız", "isim", "ad")
    // Kalıp ile isim arasına girebilen dolgu sözcükleri: "onun ismi de Yunus", "his name is actually Yunus"
    private val introFiller = mapOf(
        "tr" to setOf("de", "da", "ise", "şu", "bu"),
        "en" to setOf("actually", "also", "just", "simply"),
    )
    // Toplu liste işaretleri: "isimler şunlar: Ali, Ayşe ve Can", "the names are Ali and Ayşe"
    private val listCue = mapOf(
        "tr" to setOf("isimler", "isimleri", "adlar"),
        "en" to setOf("names"),
    )
    private val listFiller = setOf("şunlar", "şunlardır", "şöyle", "bunlar", "are", "is", "these", "the")
    private val listJoin = setOf("ve", "ile", "and")
    private val notNames = setOf(
        "tired", "fine", "good", "great", "sorry", "here", "ready", "happy", "sure", "not", "going", "from", "so", "very",
        "the", "a", "an", "yorgunum", "iyiyim", "hazırım", "buradayım",
        "ne", "nedir", "neydi", "kim", "nasıl", "ki", "bir", "bu", "şu", "o", "olarak", "değil", "yok", "geçen", "verilen",
        "konan", "what", "who", "your", "my", "his", "her", "its", "our", "their", "it", "that", "this", "he", "she",
    )

    /** Kişinin kendini tanıttığı isimleri döndürür ("adım Rüzgar", "my name is Dawn"); listede olması gerekmez. */
    fun introduced(text: String, lang: String): List<String> {
        val loc = if (lang == "tr") Locale.forLanguageTag("tr-TR") else Locale.ENGLISH
        val strong = introStrong[lang] ?: return emptyList()
        val weak = introWeak[lang].orEmpty()
        val filler = introFiller[lang].orEmpty()
        val raw = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        fun clean(t: String) = t.trim { !it.isLetter() }
        val toks = raw.map { clean(it).lowercase(loc) }
        val found = LinkedHashSet<String>()
        fun scan(pats: List<List<String>>, needCapital: Boolean) {
            for (i in toks.indices) for (p in pats) {
                if (i + p.size >= toks.size) continue
                if (toks.subList(i, i + p.size) != p) continue
                var k = i + p.size
                while (k < toks.size - 1 && toks[k] in filler) k++
                val w = clean(raw[k])
                if (w.length < 2 || !w.all { it.isLetter() } || w.lowercase(loc) in notNames) continue
                if (needCapital && !w.first().isUpperCase()) continue
                found.add(w.replaceFirstChar { it.uppercase(loc) })
            }
        }
        scan(strong, false)
        if (lang == "tr" && toks.any { it in trNameWords }) scan(trPossessive, false)
        scan(weak, true)
        // Toplu liste: işaret kelimesinden sonra virgül/ve ile bağlı kelimeler (en çok 8)
        val cues = listCue[lang].orEmpty()
        for (i in toks.indices) {
            if (toks[i] !in cues) continue
            var j = i + 1
            while (j < toks.size && toks[j] in listFiller) j++
            var n = 0
            while (j < toks.size && n < 8) {
                val w = clean(raw[j])
                if (toks[j] in listJoin) { j++; continue }
                if (w.length < 2 || !w.all { it.isLetter() } || toks[j] in notNames) break
                found.add(w.replaceFirstChar { it.uppercase(loc) })
                n++
                val more = raw[j].endsWith(",") || toks.getOrNull(j + 1) in listJoin
                j++
                if (!more) break
            }
        }
        return found.toList()
    }
}
