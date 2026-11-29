package com.bridgetalk.app

/** Konuşma geçmişindeki bir satır. [translation] çeviri bitene kadar null. */
data class Entry(
    val lang: Lang,
    val original: String,
    val translation: String?,
    val timeMs: Long,
)
