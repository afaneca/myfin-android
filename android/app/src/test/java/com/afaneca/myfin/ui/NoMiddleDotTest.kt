package com.afaneca.myfin.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class NoMiddleDotTest {
    /** The UI guidelines rule out middle dots and bullets as separators in any text, however it is written. */
    @Test fun appTextNeverUsesAMiddleDot() {
        val middleDot = Regex("""[·•]|&#(183|8226|xb7|x2022);|\\u(00b7|2022)""", RegexOption.IGNORE_CASE)
        val sources = File("src/main").walk().filter { it.extension in setOf("kt", "xml") }.toList()
        check(sources.any { it.name == "strings.xml" }) { "App sources not found" }

        assertEquals(emptyList<String>(), sources.filter { middleDot.containsMatchIn(it.readText()) }.map { it.name })
    }
}
