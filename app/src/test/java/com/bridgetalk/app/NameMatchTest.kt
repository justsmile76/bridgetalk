package com.bridgetalk.app

import org.junit.Assert.assertEquals
import org.junit.Test

class NameMatchTest {
    private val names = listOf("Rıdvan", "Yunus")
    @Test fun misspelledNameIsFixed() {
        assertEquals("my name is Rıdvan", NameMatch.canonicalize("my name is Radvan", names))
        assertEquals("Rıdvan geldi", NameMatch.canonicalize("Ridvan geldi", names))
        assertEquals("his name is Rıdvan", NameMatch.canonicalize("his name is Redvan", names))
    }
    @Test fun vowelConfusionIsFixed() {
        assertEquals("my name is Rıdvan", NameMatch.canonicalize("my name is rudevan", names))
        assertEquals("Rıdvan geldi", NameMatch.canonicalize("Radvan geldi", names))
    }
    @Test fun shortSkeletonStays() {
        assertEquals("the bears here", NameMatch.canonicalize("the bears here", listOf("Barış")))
    }
    @Test fun exactAndUnrelatedStay() {
        assertEquals("Rıdvan geldi", NameMatch.canonicalize("Rıdvan geldi", names))
        assertEquals("a random word here", NameMatch.canonicalize("a random word here", names))
        assertEquals("umut geldi", NameMatch.canonicalize("umut geldi", listOf("Umut")))
    }
}

class PronounTest {
    @Test fun genderFromContext() {
        assertEquals('F', Pronoun.genderOf("benim halam iyidir", "tr"))
        assertEquals('M', Pronoun.genderOf("amcam geldi", "tr"))
        assertEquals('F', Pronoun.genderOf("my aunt is nice", "en"))
        assertEquals(null, Pronoun.genderOf("bugün hava güzel", "tr"))
    }
    @Test fun subjectPronounIsFixed() {
        assertEquals("She is talkative", Pronoun.fix("He is talkative", "o konuşkandır", 'F'))
        assertEquals("She is talkative", Pronoun.fix("It is talkative", "O konuşkandır", 'F'))
        assertEquals("He likes it", Pronoun.fix("She likes it", "o onu sever", 'M'))
        assertEquals("Her house is big", Pronoun.fix("His house is big", "onun evi büyük", 'F'))
    }
    @Test fun otherSentencesUntouched() {
        assertEquals("He is talkative", Pronoun.fix("He is talkative", "o konuşkandır", null))
        assertEquals("He is talkative", Pronoun.fix("He is talkative", "bence o konuşkan", 'F'))
        assertEquals("That is good", Pronoun.fix("That is good", "o iyi", 'F'))
    }
}
