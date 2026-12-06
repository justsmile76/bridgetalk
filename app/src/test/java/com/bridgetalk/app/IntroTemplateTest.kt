package com.bridgetalk.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IntroTemplateTest {
    @Test fun turkishIntroductions() {
        assertEquals("My name is Yunus, your name is Rıdvan.", IntroTemplate.render("benim adım yunus senin adın rıdvan", true, null))
        assertEquals("My name is Rıdvan, your name is Yunus.", IntroTemplate.render("benim ismim rıdvan seninkisi yunus", true, null))
        assertEquals("My name is Ali, their name is Ayşe.", IntroTemplate.render("adım Ali onun adı Ayşe", true, null))
        assertEquals("Her name is Ayşe.", IntroTemplate.render("onun ismi de Ayşe", true, 'F'))
    }
    @Test fun englishIntroductions() {
        assertEquals("Benim adım Rıdvan, senin adın Yunus.", IntroTemplate.render("my name is Rıdvan, your name is Yunus", false, null))
        assertEquals("Onun adı Yunus.", IntroTemplate.render("his name is actually Yunus", false, null))
        assertEquals("Benim adım Ali, bizim adımız Can.", IntroTemplate.render("my name is Ali and our name is Can", false, null))
    }
    @Test fun otherSentencesFallBack() {
        assertNull(IntroTemplate.render("senin adın ne", true, null))
        assertNull(IntroTemplate.render("seninki güzel", true, null))
        assertNull(IntroTemplate.render("benim adım Ali ve bugün hava güzel", true, null))
        assertNull(IntroTemplate.render("what is your name", false, null))
        assertNull(IntroTemplate.render("my name is Ali and I am tired", false, null))
    }
}
