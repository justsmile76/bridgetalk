package com.bridgetalk.app

import com.google.mlkit.nl.translate.TranslateLanguage

/** Desteklenen diller. Yeni dil eklemek için buraya satır eklemek yeterli. */
enum class Lang(val tag: String, val label: String, val mlkit: String) {
    TR("tr-TR", "Türkçe", TranslateLanguage.TURKISH),
    EN("en-US", "English", TranslateLanguage.ENGLISH);

    val other: Lang get() = if (this == TR) EN else TR
}
