package com.joegec.joycon2android.konsist

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertTrue
import org.junit.Test

class LogTagTest {

    private val productionFiles = Konsist.scopeFromProduction().files

    private val tagDeclaration = Regex("""\bTAG\s*=\s*"([^"]+)"""")
    private val literalLogTag = Regex("""\bLog\.[vdiwe]\(\s*"([^"]+)"""")

    @Test
    fun `every log tag reaches the problem report`() {
        val reader = productionFiles.single { it.name == "AppLogReader" }.text
        val tags = productionFiles
            .flatMap { file -> (tagDeclaration.findAll(file.text) + literalLogTag.findAll(file.text)).toList() }
            .map { it.groupValues[1] }
            .toSet()
        val missing = tags.filterNot { "\"$it\"" in reader }

        assertTrue("Add these tags to AppLogReader.APP_TAGS: $missing", tags.isNotEmpty() && missing.isEmpty())
    }
}
