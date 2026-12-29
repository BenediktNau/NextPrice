package com.nextprice.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateLogicTest {
    @Test
    fun `liest Version, Adresse und Pruefsumme der APK`() {
        val json = """{"tag_name":"build-105","assets":[
            {"name":"notes.txt","url":"https://api.github.com/a/1"},
            {"name":"nextprice.apk","url":"https://api.github.com/a/2","digest":"sha256:abc"}]}"""
        assertEquals(ReleaseInfo(105, "https://api.github.com/a/2", "abc"), UpdateLogic.parseRelease(json))
    }

    @Test
    fun `ohne passende APK oder Build-Nummer gibt es kein Update`() {
        assertNull(UpdateLogic.parseRelease("""{"tag_name":"build-1","assets":[]}"""))
        assertNull(UpdateLogic.parseRelease("""{"tag_name":"v1.0","assets":[]}"""))
        assertNull(UpdateLogic.parseRelease("kaputt"))
    }
}
