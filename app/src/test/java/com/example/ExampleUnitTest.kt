package com.example

import com.example.ui.components.StudySegment
import com.example.ui.components.StudyTextFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun cleansMarkdownHashesStarsAndAlignmentAmpersands() {
        val raw = """
            #### Quadratic Formula
            *****
            $$\begin{aligned}
            x &= \frac{-b \pm \sqrt{b^2 - 4ac}}{2a} \\
            \text{Discriminant:} && D = b^2 - 4ac
            \end{aligned}$$
        """.trimIndent()

        val lines = StudyTextFormatter.parseLines(raw)
        val allPlain = lines.flatMap { it.segments }.joinToString(" ") {
            when (it) {
                is StudySegment.Plain -> it.text
                is StudySegment.Fraction -> "${it.numerator}/${it.denominator}"
            }
        }

        assertFalse(allPlain.contains("#"))
        assertFalse(allPlain.contains("*"))
        assertFalse(allPlain.contains("&"))
        assertFalse(allPlain.contains("$"))

        assertTrue(lines.first().isHeading)
        val frac = lines.flatMap { it.segments }.filterIsInstance<StudySegment.Fraction>().firstOrNull()
        assertEquals("-b ± √(b² - 4ac)", frac?.numerator)
        assertEquals("2a", frac?.denominator)
    }

    @Test
    fun parsesFormulaInlineFractionsWithoutBreakingUnits() {
        val lensFormula = "1/f = 1/v - 1/u  (c = 3 × 10⁸ m/s)"
        val lines = StudyTextFormatter.parseLines(lensFormula, isFormulaMode = true)
        val segments = lines.single().segments
        val fracs = segments.filterIsInstance<StudySegment.Fraction>()

        assertEquals(3, fracs.size)
        assertEquals("1" to "f", fracs[0].numerator to fracs[0].denominator)
        assertEquals("1" to "v", fracs[1].numerator to fracs[1].denominator)
        assertEquals("1" to "u", fracs[2].numerator to fracs[2].denominator)

        val plainJoined = segments.filterIsInstance<StudySegment.Plain>().joinToString("") { it.text }
        assertTrue(plainJoined.contains("m/s"))
    }

    @Test
    fun defaultVaultAndYoutubeCodesAreDistinctAndNonBlank() {
        val main = com.example.model.VaultConfig.DEFAULT_SECRET_CODE
        val yt = com.example.model.VaultConfig.DEFAULT_YOUTUBE_CODE
        assertTrue(main.isNotBlank())
        assertTrue(yt.isNotBlank())
        assertFalse(main.equals(yt, ignoreCase = true))
        assertEquals("https://web.whatsapp.com", com.example.model.VaultConfig.DEFAULT_WHATSAPP_WEB_URL)
        assertEquals("https://m.youtube.com", com.example.model.VaultConfig.DEFAULT_YOUTUBE_URL)
    }
}
