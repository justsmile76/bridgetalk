package com.bridgetalk.app

import org.junit.Assert.assertEquals
import org.junit.Test

class NameDetectorTest {
    private fun tr(s: String) = NameDetector.detect(s, "tr")
    private fun en(s: String) = NameDetector.detect(s, "en")

    // Türkçe: isim
    @Test fun trSubjectWithPastVerbIsName() {
        assertEquals(listOf("Özgür"), tr("Özgür okula gitti"))
        assertEquals(listOf("Barış"), tr("barış okula gitti"))
        assertEquals(listOf("Umut"), tr("umut geldi"))
        assertEquals(listOf("Deniz"), tr("deniz geldi"))
    }
    @Test fun trKinshipBeforeIsName() = assertEquals(listOf("Yağmur"), tr("arkadaşım yağmur burada"))
    @Test fun trNameIntro() = assertEquals(listOf("Umut"), tr("benim adım umut"))
    @Test fun trApostropheAndVocative() {
        assertEquals(listOf("Özgür"), tr("Özgür'e mektup yazdım"))
        assertEquals(listOf("Özgür"), tr("Özgür, gel buraya"))
    }
    @Test fun trAfterAndKinship() = assertEquals(listOf("Barış"), tr("arkadaşım barış okula gitti"))

    // Türkçe: sözcük (zıt çiftler)
    @Test fun trWordsStayWords() {
        assertEquals(emptyList<String>(), tr("özgür olmak istiyorum"))
        assertEquals(emptyList<String>(), tr("yağmur yağıyor"))
        assertEquals(emptyList<String>(), tr("barış istiyoruz"))
        assertEquals(emptyList<String>(), tr("dünya barışı için çalışıyoruz"))
        assertEquals(emptyList<String>(), tr("umut etmek güzel"))
        assertEquals(emptyList<String>(), tr("deniz çok güzel"))
    }

    // English
    @Test fun enNames() {
        assertEquals(listOf("Hope"), en("Hope went to school"))
        assertEquals(listOf("Grace"), en("my friend Grace is here"))
        assertEquals(listOf("Hope"), en("my name is Hope"))
        assertEquals(listOf("Joy"), en("Joy, come here"))
        assertEquals(listOf("Hope"), en("this is Hope"))
    }
    @Test fun enWordsStayWords() {
        assertEquals(emptyList<String>(), en("I have hope"))
        assertEquals(emptyList<String>(), en("the hope is gone"))
        assertEquals(emptyList<String>(), en("my hope is strong"))
        assertEquals(emptyList<String>(), en("amazing grace"))
        assertEquals(emptyList<String>(), en("hope for the best"))
    }

    @Test fun unknownLanguageAndEmpty() {
        assertEquals(emptyList<String>(), NameDetector.detect("Hola Rosa", "es"))
        assertEquals(emptyList<String>(), tr(""))
    }
}
