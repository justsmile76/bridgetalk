package com.bridgetalk.app

import java.util.Locale

/**
 * Bilinen bir ismin konuşma tanıma tarafından yanlış yazılmış halini düzeltir ("Radvan" -> "Rıdvan").
 * Türkçe harfler katlanır (ı=i, ö=o...) ve 1 harf farka ya da aynı ünsüz iskeletine (Radvan/Rudevan/Rıdvan) kadar eşleşir; kısa sözcükler (5 harften az) atlanır.
 * Saf Kotlin, birim testlenebilir.
 */
object NameMatch {
    private fun fold(s: String): String = buildString {
        for (c in s.lowercase(Locale.ROOT)) append(
            when (c) { 'ı', 'İ' -> 'i'; 'ö' -> 'o'; 'ü' -> 'u'; 'ş' -> 's'; 'ç' -> 'c'; 'ğ' -> 'g'; else -> c }
        )
    }

    /** Ünlüsüz iskelet: "radvan", "rudevan", "ridvan" -> "rdvn". */
    private fun skeleton(f: String): String = f.filter { it !in "aeiou" }

    /** Levenshtein uzaklığı; [limit] aşılırsa erken [limit]+1 döner. */
    private fun dist(a: String, b: String, limit: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > limit) return limit + 1
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return prev[b.length]
    }

    /** Metindeki, bilinen isme 1 harf kadar benzeyen sözcükleri o ismin yazımıyla değiştirir. */
    fun canonicalize(text: String, names: Collection<String>): String {
        val known = names.map { it.trim() }.filter { it.length >= 5 }.map { it to fold(it) }
        if (known.isEmpty()) return text
        return Regex("\\p{L}+").replace(text) { m ->
            val w = m.value
            if (w.length < 5) return@replace w
            val fw = fold(w)
            val sk = skeleton(fw)
            // 1 harf fark, ya da ünsüz iskeleti aynı (en az 4 ünsüz): konuşma tanıma ünlüleri sık karıştırır
            val hit = known.firstOrNull { (_, f) ->
                dist(fw, f, 1) <= 1 || (sk.length >= 4 && sk == skeleton(f))
            }
            if (hit != null) hit.first else w
        }
    }
}
