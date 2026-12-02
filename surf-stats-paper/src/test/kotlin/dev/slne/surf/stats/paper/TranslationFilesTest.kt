package dev.slne.surf.stats.paper

import dev.slne.surf.core.i18n.TranslationFiles
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TranslationFilesTest {
    @Test
    fun `translation files are valid`() {
        assertEquals(emptyList<String>(), TranslationFiles.problems(listOf("stats"), javaClass.classLoader))
    }
}
