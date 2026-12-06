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

    // Selamlama hitabı ve konuşma hafızası
    @Test fun greetingBeforeIsName() {
        assertEquals(listOf("Yağmur"), tr("merhaba yağmur nasılsın"))
        assertEquals(listOf("Hope"), en("hi hope how are you"))
    }
    @Test fun sessionMemoryKeepsNameInLaterSentences() {
        assertEquals(emptyList<String>(), tr("bunu yağmur söyledi bence güzel"))
        assertEquals(listOf("Yağmur"), NameDetector.detect("bunu yağmur söyledi bence güzel", "tr", listOf("Yağmur")))
    }
    @Test fun sessionMemoryDoesNotBreakClearWords() {
        assertEquals(emptyList<String>(), NameDetector.detect("yağmur yağıyor", "tr", listOf("Yağmur")))
        assertEquals(emptyList<String>(), NameDetector.detect("özgür olmak istiyorum", "tr", listOf("Özgür")))
    }

    // Tanıtma kalıpları
    @Test fun introductionCapturesAnyName() {
        assertEquals(listOf("Rüzgar"), NameDetector.introduced("adım rüzgar", "tr"))
        assertEquals(listOf("Rüzgar"), NameDetector.introduced("benim adım Rüzgar", "tr"))
        assertEquals(listOf("Dawn"), NameDetector.introduced("my name is Dawn", "en"))
        assertEquals(listOf("Sky"), NameDetector.introduced("please call me Sky", "en"))
    }
    @Test fun weakIntroNeedsCapital() {
        assertEquals(listOf("Ayşe"), NameDetector.introduced("ben Ayşe", "tr"))
        assertEquals(listOf("Mark"), NameDetector.introduced("I'm Mark", "en"))
        assertEquals(emptyList<String>(), NameDetector.introduced("ben geldim", "tr"))
        assertEquals(emptyList<String>(), NameDetector.introduced("I'm tired", "en"))
        assertEquals(emptyList<String>(), NameDetector.introduced("I'm Tired", "en"))
        assertEquals(emptyList<String>(), NameDetector.introduced("this is good", "en"))
        assertEquals(emptyList<String>(), NameDetector.introduced("adım", "tr"))
    }

    // Toplu tanıtma
    @Test fun thirdPersonAndListIntro() {
        assertEquals(listOf("Ali", "Ayşe", "Can"), NameDetector.introduced("benim adım Ali onun adı Ayşe şunun adı Can", "tr"))
        assertEquals(listOf("Ali", "Ayşe", "Can"), NameDetector.introduced("buradaki isimler şunlar Ali, Ayşe ve Can", "tr"))
        assertEquals(listOf("Ali", "Dawn"), NameDetector.introduced("the names are Ali and Dawn", "en"))
        assertEquals(listOf("Ali"), NameDetector.introduced("isimler Ali konuşuyoruz", "tr"))
    }

    // v0.4.11: sahiplik biçimleri, dolgu, İngilizce
    @Test fun trAllPossessives() {
        assertEquals(listOf("Rıdvan", "Yunus", "Ali"), NameDetector.introduced("benim ismim Rıdvan senin ismin Yunus onun ismi Ali", "tr"))
        assertEquals(listOf("Yunus"), NameDetector.introduced("onun ismi de Yunus", "tr"))
        assertEquals(listOf("Rıdvan", "Yunus"), NameDetector.introduced("benim ismim rıdvan seninkisi yunus", "tr"))
    }
    @Test fun trNoFalseCaptures() {
        assertEquals(emptyList<String>(), NameDetector.introduced("senin adın ne", "tr"))
        assertEquals(emptyList<String>(), NameDetector.introduced("seninki güzel", "tr"))
    }
    @Test fun enPossessives() {
        assertEquals(listOf("Rıdvan", "Yunus"), NameDetector.introduced("my name is Rıdvan, his name is Yunus", "en"))
        assertEquals(listOf("Dawn", "Ayşe"), NameDetector.introduced("your name is Dawn and her name is Ayşe", "en"))
        assertEquals(listOf("Yunus"), NameDetector.introduced("its name is Yunus", "en"))
        assertEquals(listOf("Yunus"), NameDetector.introduced("his name is actually Yunus", "en"))
        assertEquals(listOf("Yunus"), NameDetector.introduced("you can call him Yunus", "en"))
    }
    @Test fun enNoFalseCaptures() {
        assertEquals(emptyList<String>(), NameDetector.introduced("what is your name", "en"))
        assertEquals(emptyList<String>(), NameDetector.introduced("he is happy", "en"))
        assertEquals(emptyList<String>(), NameDetector.introduced("she is Tired", "en"))
        assertEquals(listOf("Yunus"), NameDetector.introduced("he is Yunus", "en"))
    }
}
