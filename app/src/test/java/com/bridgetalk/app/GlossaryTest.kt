package com.bridgetalk.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GlossaryTest {
    @Test fun normalizeStripsPunctuationAndCase() {
        assertEquals("nereye gidiyorsun", Glossary.normalize("Nereye gidiyorsun?", true))
        assertEquals("what's up", Glossary.normalize("What’s UP!", false))
    }

    @Test fun turkishCaseRulesApplied() {
        assertEquals("nasılsın", Glossary.normalize("NASILSIN", true))
        assertEquals("iyi akşamlar", Glossary.normalize("İyi Akşamlar", true))
    }

    @Test fun exactTurkishToEnglish() {
        assertEquals("Where are you going?", Glossary.exact("nereye gidiyorsun", true))
        assertEquals("Hey buddy, what's up?", Glossary.exact("Selam dostum, ne haber?", true))
        assertEquals("Good morning!", Glossary.exact("Günaydın", true))
    }

    @Test fun exactEnglishToTurkish() {
        assertEquals("Naber?", Glossary.exact("What's up?", false))
        assertEquals("Günaydın!", Glossary.exact("good morning", false))
    }

    @Test fun unknownSentenceHasNoExactMatch() {
        assertNull(Glossary.exact("bugün hava çok güzel", true))
        assertNull(Glossary.exact("the weather is nice today", false))
    }

    @Test fun prepareRewritesSlangInsideSentence() {
        assertEquals("selam arkadaşım nasılsın", Glossary.prepare("selam dostum naber", true))
        assertEquals("yarın görüşürüz arkadaşım", Glossary.prepare("yarın görüşürüz kanka", true))
        assertEquals("sen nasılsın", Glossary.prepare("sen ne haber", true))
    }

    @Test fun prepareDoesNotTouchOtherWords() {
        assertEquals("dostluk çok önemli", Glossary.prepare("dostluk çok önemli", true))
        assertEquals("what is the matter", Glossary.prepare("what is the matter", false))
    }

    @Test fun prepareEnglishContractions() {
        assertEquals("i am going to leave", Glossary.prepare("i am gonna leave", false))
        assertEquals("hey my friend how are you", Glossary.prepare("hey dude what's up", false))
        assertEquals("i want to go", Glossary.prepare("I wanna go", false).lowercase())
    }

    @Test fun protectedNameIsHiddenAndRestored() {
        val p = Glossary.protect("arkadaşım barış okula gitti", listOf("Barış"), true)
        assertEquals("arkadaşım Zorvan okula gitti", p.text)
        assertEquals("My friend Barış went to school", p.restore("My friend Zorvan went to school"))
    }

    @Test fun protectedNameKeepsTurkishSuffix() {
        assertEquals("Zorvan'a gittim", Glossary.protect("barışa gittim", listOf("Barış"), true).text)
        assertEquals("Zorvan'ın evi", Glossary.protect("Barış'ın evi", listOf("Barış"), true).text)
    }

    @Test fun protectDoesNotTouchLongerWords() {
        assertEquals("barışçıl insanlar", Glossary.protect("barışçıl insanlar", listOf("Barış"), true).text)
    }

    @Test fun protectEnglishPossessive() {
        val p = Glossary.protect("Hope's car is here", listOf("Hope"), false)
        assertEquals("Zorvan's car is here", p.text)
        assertEquals("Hope's araba burada", p.restore("Zorvan's araba burada"))
    }

    @Test fun noNamesNoChange() {
        assertEquals("merhaba", Glossary.protect("merhaba", emptyList(), true).text)
    }
}

class GlossaryRestoreTest {
    @Test fun mangledPlaceholderIsRecovered() {
        val p = Glossary.protect("naber barış", listOf("Barış"), true)
        org.junit.Assert.assertEquals("how are you Barış", p.restore("how are you tvan"))
    }
    @Test fun intactPlaceholderRestored() {
        val p = Glossary.protect("barış geldi", listOf("Barış"), true)
        org.junit.Assert.assertEquals("Barış came", p.restore("Zorvan came"))
    }
}
