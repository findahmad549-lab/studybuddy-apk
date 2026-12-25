package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SlateBorder

sealed interface StudySegment {
    data class Plain(val text: String) : StudySegment
    data class Fraction(val numerator: String, val denominator: String) : StudySegment
}

data class StudyFormattedLine(
    val isHeading: Boolean = false,
    val isDivider: Boolean = false,
    val isBullet: Boolean = false,
    val segments: List<StudySegment> = emptyList()
)

object StudyTextFormatter {

    private val HEADING_REGEX = Regex("^\\s*#{1,6}\\s*(.+?)\\s*#*\\s*$")
    private val DIVIDER_REGEX = Regex("^\\s*(?:[-*_]{3,}|={4,})\\s*$")
    private val BULLET_REGEX = Regex("^\\s*[*•-]\\s+(.+)$")
    private val LATEX_ENV_REGEX = Regex("""\\(?:begin|end)\{[^}]*\}""")
    private val LATEX_SIMPLE_REPLACEMENTS = listOf(
        "\\left" to "",
        "\\right" to "",
        "\\displaystyle" to "",
        "\\limits" to "",
        "\\quad" to "  ",
        "\\qquad" to "   ",
        "\\," to " ",
        "\\;" to " ",
        "\\!" to "",
        "\\times" to "×",
        "\\cdot" to "·",
        "\\div" to "÷",
        "\\pm" to "±",
        "\\mp" to "∓",
        "\\pi" to "π",
        "\\theta" to "θ",
        "\\alpha" to "α",
        "\\beta" to "β",
        "\\gamma" to "γ",
        "\\Delta" to "Δ",
        "\\delta" to "δ",
        "\\lambda" to "λ",
        "\\mu" to "μ",
        "\\rho" to "ρ",
        "\\Omega" to "Ω",
        "\\omega" to "ω",
        "\\sigma" to "σ",
        "\\Sigma" to "Σ",
        "\\infty" to "∞",
        "\\leq" to "≤",
        "\\le" to "≤",
        "\\geq" to "≥",
        "\\ge" to "≥",
        "\\neq" to "≠",
        "\\ne" to "≠",
        "\\approx" to "≈",
        "\\equiv" to "≡",
        "\\propto" to "∝",
        "\\rightarrow" to "→",
        "\\to" to "→",
        "\\Rightarrow" to "⇒",
        "\\rightleftharpoons" to "⇌",
        "\\degree" to "°",
        "\\circ" to "°",
        "\\sin" to "sin",
        "\\cos" to "cos",
        "\\tan" to "tan",
        "\\cot" to "cot",
        "\\sec" to "sec",
        "\\csc" to "csc",
        "\\cosec" to "cosec",
        "\\log" to "log",
        "\\ln" to "ln"
    )

    private val NON_MATH_SLASH_PAIRS = setOf(
        "m/s", "km/h", "cm/s", "j/c", "c/s", "j/s", "v/m", "n/m",
        "and/or", "or/and", "yes/no", "true/false", "on/off",
        "ac/dc", "p/n", "sunlight/chlorophyll", "reflection/refraction"
    )

    private val SUPERSCRIPT_MAP = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', 'n' to 'ⁿ'
    )

    private val SUBSCRIPT_MAP = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', 'n' to 'ₙ', 'p' to 'ₚ', 's' to 'ₛ',
        'i' to 'ᵢ', 'f' to 'f'
    )

    fun parseLines(rawText: String, isFormulaMode: Boolean = false): List<StudyFormattedLine> {
        if (rawText.isBlank()) return emptyList()

        val normalizedRaw = rawText
            .replace("\r\n", "\n")
            .replace("\\\\", "\n")
            .replace("$$", "")
            .replace("\\[", "\n")
            .replace("\\]", "\n")
            .replace("\\(", "")
            .replace("\\)", "")
            .replace(LATEX_ENV_REGEX, "")

        return normalizedRaw.split('\n').mapNotNull { originalLine ->
            val trimmed = originalLine.trim()
            if (trimmed.isEmpty()) {
                return@mapNotNull StudyFormattedLine(segments = emptyList())
            }
            if (DIVIDER_REGEX.matches(trimmed)) {
                return@mapNotNull StudyFormattedLine(isDivider = true)
            }

            var line = trimmed
            var isHeading = false
            var isBullet = false

            HEADING_REGEX.matchEntire(line)?.let { match ->
                isHeading = true
                line = match.groupValues[1].trim()
            }

            if (!isHeading) {
                BULLET_REGEX.matchEntire(line)?.let { match ->
                    isBullet = true
                    line = match.groupValues[1].trim()
                }
            }

            // Strip any stray heading hashes or LaTeX alignment ampersands
            line = cleanSymbols(line)
            if (line.isBlank()) return@mapNotNull null

            val segments = parseSegments(line, isFormulaMode = isFormulaMode)
            StudyFormattedLine(
                isHeading = isHeading,
                isBullet = isBullet,
                segments = segments
            )
        }
    }

    fun cleanSymbols(input: String): String {
        var text = input
            .replace("$", "")
            .replace("&=", "=")
            .replace("=&", "=")
            .replace(Regex("&{2,}"), " ")
            .replace(Regex("^#+\\s*"), "")
            .replace(Regex("\\s+#{2,}$"), "")

        // Clean stray alignment '&' in math equations while preserving prose "A & B"
        text = text.replace(Regex("""\s*&\s*(?=\\)"""), " ")
        if ('=' in text || "\\frac" in text || "\\sqrt" in text) {
            text = text.replace(Regex("\\s*&\\s*"), " ")
        }

        // Unwrap \text{...}, \mathrm{...}, \mathbf{...}, etc.
        text = unwrapLatexCommand(text, "\\text")
        text = unwrapLatexCommand(text, "\\mathrm")
        text = unwrapLatexCommand(text, "\\mathbf")
        text = unwrapLatexCommand(text, "\\textbf")
        text = unwrapLatexCommand(text, "\\textit")
        text = replaceSqrt(text)

        for ((from, to) in LATEX_SIMPLE_REPLACEMENTS) {
            text = text.replace(from, to)
        }

        text = replaceScripts(text)
        // Strip unmatched triple/double stars like "***" or "*****" that don't wrap words
        text = text.replace(Regex("\\*{3,}"), "")
        text = text.replace(Regex("(?<=\\s)\\*+(?=\\s)"), " ")
        text = text.replace(Regex("^\\*+\\s*$"), "")

        // Collapse excess spaces
        text = text.replace(Regex(" {2,}"), " ").trim()
        return text
    }

    private fun unwrapLatexCommand(input: String, command: String): String {
        var result = input
        var searchFrom = 0
        while (true) {
            val idx = result.indexOf("$command{", startIndex = searchFrom)
            if (idx < 0) break
            val openBrace = idx + command.length
            val closeBrace = findMatchingBrace(result, openBrace) ?: break
            val inner = result.substring(openBrace + 1, closeBrace)
            result = result.substring(0, idx) + inner + result.substring(closeBrace + 1)
            searchFrom = idx + inner.length
        }
        return result
    }

    private fun replaceSqrt(input: String): String {
        var result = input
        var searchFrom = 0
        while (true) {
            val idx = result.indexOf("\\sqrt{", startIndex = searchFrom)
            if (idx < 0) break
            val openBrace = idx + "\\sqrt".length
            val closeBrace = findMatchingBrace(result, openBrace) ?: break
            val inner = result.substring(openBrace + 1, closeBrace)
            val replacement = if (inner.length <= 2 && inner.none { it == ' ' || it == '+' || it == '-' }) {
                "√$inner"
            } else {
                "√($inner)"
            }
            result = result.substring(0, idx) + replacement + result.substring(closeBrace + 1)
            searchFrom = idx + replacement.length
        }
        return result.replace("\\sqrt", "√")
    }

    private fun replaceScripts(input: String): String {
        var text = input.replace("^{\\circ}", "°").replace("^\\circ", "°")

        // Braced superscripts ^{...}
        text = Regex("""\^\{([0-9+\-n]+)\}""").replace(text) { m ->
            m.groupValues[1].map { SUPERSCRIPT_MAP[it] ?: it }.joinToString("")
        }
        // Single-char superscripts ^2, ^3, ^n
        text = Regex("""\^([0-9n])""").replace(text) { m ->
            val ch = m.groupValues[1].first()
            (SUPERSCRIPT_MAP[ch] ?: ch).toString()
        }
        // Braced subscripts _{...}
        text = Regex("""_\{([0-9+\-npsi]+)\}""").replace(text) { m ->
            val inner = m.groupValues[1]
            if (inner.all { it in SUBSCRIPT_MAP && it != 'f' }) {
                inner.map { SUBSCRIPT_MAP[it] ?: it }.joinToString("")
            } else {
                inner
            }
        }
        // Single-digit subscripts _1, _2, _0
        text = Regex("""_([0-9])""").replace(text) { m ->
            val ch = m.groupValues[1].first()
            (SUBSCRIPT_MAP[ch] ?: ch).toString()
        }
        return text
    }

    fun parseSegments(line: String, isFormulaMode: Boolean): List<StudySegment> {
        val afterLatexFracs = extractLatexFractions(line)
        val finalSegments = mutableListOf<StudySegment>()
        for (segment in afterLatexFracs) {
            when (segment) {
                is StudySegment.Fraction -> finalSegments.add(segment)
                is StudySegment.Plain -> {
                    finalSegments.addAll(
                        extractInlineSlashFractions(
                            text = segment.text,
                            isFormulaMode = isFormulaMode
                        )
                    )
                }
            }
        }
        return mergeAdjacentPlain(finalSegments)
    }

    private fun extractLatexFractions(line: String): List<StudySegment> {
        val segments = mutableListOf<StudySegment>()
        var cursor = 0
        while (cursor < line.length) {
            val fracIdx = listOf("\\frac{", "\\dfrac{", "\\tfrac{")
                .mapNotNull { cmd ->
                    val idx = line.indexOf(cmd, startIndex = cursor)
                    if (idx >= 0) idx to cmd else null
                }
                .minByOrNull { it.first }

            if (fracIdx == null) {
                if (cursor < line.length) {
                    segments.add(StudySegment.Plain(line.substring(cursor)))
                }
                break
            }

            val (startIdx, cmd) = fracIdx
            if (startIdx > cursor) {
                segments.add(StudySegment.Plain(line.substring(cursor, startIdx)))
            }

            val numOpen = startIdx + cmd.length - 1
            val numClose = findMatchingBrace(line, numOpen)
            if (numClose == null) {
                segments.add(StudySegment.Plain(line.substring(startIdx)))
                break
            }

            var denOpen = numClose + 1
            while (denOpen < line.length && line[denOpen] == ' ') denOpen++
            if (denOpen >= line.length || line[denOpen] != '{') {
                segments.add(StudySegment.Plain(line.substring(startIdx, numClose + 1)))
                cursor = numClose + 1
                continue
            }

            val denClose = findMatchingBrace(line, denOpen)
            if (denClose == null) {
                segments.add(StudySegment.Plain(line.substring(startIdx)))
                break
            }

            val num = cleanInlineMarkdownMarkers(line.substring(numOpen + 1, numClose).trim())
            val den = cleanInlineMarkdownMarkers(line.substring(denOpen + 1, denClose).trim())
            if (num.isNotEmpty() && den.isNotEmpty()) {
                segments.add(StudySegment.Fraction(num, den))
            } else {
                segments.add(StudySegment.Plain(line.substring(startIdx, denClose + 1)))
            }
            cursor = denClose + 1
        }
        return segments
    }

    private fun extractInlineSlashFractions(
        text: String,
        isFormulaMode: Boolean
    ): List<StudySegment> {
        if ('/' !in text) return listOf(StudySegment.Plain(text))
        if (text.contains("http://", ignoreCase = true) || text.contains("https://", ignoreCase = true)) {
            return listOf(StudySegment.Plain(text))
        }
        val shouldParseMathSlashes = isFormulaMode ||
            '=' in text ||
            text.contains("√") ||
            Regex("""\b\d+/\d+\b""").containsMatchIn(text) ||
            Regex("""\b[a-zA-Z][₀-₉0-9']*/[a-zA-Z][₀-₉0-9']*\b""").containsMatchIn(text)

        if (!shouldParseMathSlashes) return listOf(StudySegment.Plain(text))

        // Tokenize carefully around '/' without breaking units like m/s or dates like 12/05/2026
        val result = mutableListOf<StudySegment>()
        var cursor = 0
        var i = 0
        while (i < text.length) {
            if (text[i] != '/') {
                i++
                continue
            }

            // Skip dates like 12/05/2026
            val restSlash = text.indexOf('/', startIndex = i + 1)
            if (restSlash in (i + 1)..(i + 4)) {
                val slice = text.substring((i - 2).coerceAtLeast(0), (restSlash + 5).coerceAtMost(text.length))
                if (Regex("""\d{1,2}/\d{1,2}/\d{2,4}""").containsMatchIn(slice)) {
                    i++
                    continue
                }
            }

            val numRange = findNumeratorSpanBeforeSlash(text, i, minIndex = cursor)
            val denRange = findDenominatorSpanAfterSlash(text, i)

            if (numRange == null || denRange == null) {
                i++
                continue
            }

            val rawNum = text.substring(numRange.first, numRange.last + 1).trim()
            val rawDen = text.substring(denRange.first, denRange.last + 1).trim()
            val pairLower = "${rawNum.lowercase()}/${rawDen.lowercase()}"

            if (rawNum.isEmpty() || rawDen.isEmpty() || pairLower in NON_MATH_SLASH_PAIRS) {
                i++
                continue
            }
            // Skip plain English words separated by slash when not a math ratio (e.g., "Sunlight / Chlorophyll")
            if (rawNum.length > 4 && rawDen.length > 4 &&
                rawNum.all { it.isLetter() } && rawDen.all { it.isLetter() }
            ) {
                i++
                continue
            }

            if (numRange.first > cursor) {
                result.add(StudySegment.Plain(text.substring(cursor, numRange.first)))
            }

            val cleanNum = unwrapOuterParens(rawNum)
            val cleanDen = unwrapOuterParens(rawDen)
            result.add(StudySegment.Fraction(cleanNum, cleanDen))
            cursor = denRange.last + 1
            i = cursor
        }

        if (cursor < text.length) {
            result.add(StudySegment.Plain(text.substring(cursor)))
        }
        return result
    }

    private fun findNumeratorSpanBeforeSlash(
        text: String,
        slashIdx: Int,
        minIndex: Int
    ): IntRange? {
        var end = slashIdx - 1
        while (end >= minIndex && text[end] == ' ') end--
        if (end < minIndex) return null

        // Parenthesized numerator e.g. (-b ± √(b² - 4ac)) / 2a
        if (text[end] == ')') {
            var depth = 0
            var idx = end
            while (idx >= minIndex) {
                when (text[idx]) {
                    ')' -> depth++
                    '(' -> {
                        depth--
                        if (depth == 0) {
                            // Ensure it isn't a function call like f(x)/g(x)
                            val before = idx - 1
                            if (before >= minIndex && (text[before].isLetterOrDigit() || text[before] == '√')) {
                                var fnStart = before
                                while (fnStart - 1 >= minIndex && (text[fnStart - 1].isLetterOrDigit() || text[fnStart - 1] == '√')) {
                                    fnStart--
                                }
                                return fnStart..end
                            }
                            return idx..end
                        }
                    }
                }
                idx--
            }
            return null
        }

        // Trig numerator e.g. "sin θ / cos θ" or "sin i / sin r"
        val prefix = text.substring(minIndex, end + 1)
        val trigMatch = Regex("""(?:sin|cos|tan|cot|sec|csc|cosec)\s+[A-Za-zθ0-9°']+$""").find(prefix)
        if (trigMatch != null) {
            return (minIndex + trigMatch.range.first)..end
        }

        var start = end
        while (start - 1 >= minIndex) {
            val ch = text[start - 1]
            if (ch.isLetterOrDigit() || ch in charArrayOf(
                    '√', 'π', 'θ', 'α', 'β', 'γ', 'Δ', 'Σ', '₀', '₁', '₂', '₃', '₄',
                    '₅', '₆', '₇', '₈', '₉', 'ᵢ', 'ₙ', 'ₚ', 'ₛ', '⁰', '¹', '²', '³',
                    '⁴', '⁵', '⁶', '⁷', '⁸', '⁹', '⁺', '⁻', '.', '\'', '°'
                )
            ) {
                start--
            } else if (ch == '-' && (start - 2 < minIndex || text[start - 2] in charArrayOf('=', '(', ' ', ','))) {
                start--
                break
            } else {
                break
            }
        }
        return if (start <= end) start..end else null
    }

    private fun findDenominatorSpanAfterSlash(text: String, slashIdx: Int): IntRange? {
        var start = slashIdx + 1
        while (start < text.length && text[start] == ' ') start++
        if (start >= text.length) return null

        if (text[start] == '(') {
            var depth = 0
            var idx = start
            while (idx < text.length) {
                when (text[idx]) {
                    '(' -> depth++
                    ')' -> {
                        depth--
                        if (depth == 0) return start..idx
                    }
                }
                idx++
            }
            return null
        }

        // Trig denominator e.g. "cos θ", "sin r"
        val suffix = text.substring(start)
        val trigMatch = Regex("""^(?:sin|cos|tan|cot|sec|csc|cosec)\s+[A-Za-zθ0-9°']+""").find(suffix)
        if (trigMatch != null) {
            return start..(start + trigMatch.range.last)
        }

        // Function call denominator e.g. "f(in metres)" -> stop at simple token if space follows
        var end = start
        while (end < text.length) {
            val ch = text[end]
            if (ch.isLetterOrDigit() || ch in charArrayOf(
                    '√', 'π', 'θ', 'α', 'β', 'γ', 'Δ', 'Σ', '₀', '₁', '₂', '₃', '₄',
                    '₅', '₆', '₇', '₈', '₉', 'ᵢ', 'ₙ', 'ₚ', 'ₛ', '⁰', '¹', '²', '³',
                    '⁴', '⁵', '⁶', '⁷', '⁸', '⁹', '⁺', '⁻', '.', '\'', '°'
                )
            ) {
                end++
            } else {
                break
            }
        }
        val finalEnd = end - 1
        return if (finalEnd >= start) start..finalEnd else null
    }

    private fun unwrapOuterParens(expr: String): String {
        if (!expr.startsWith("(") || !expr.endsWith(")")) return expr
        var depth = 0
        for (idx in expr.indices) {
            when (expr[idx]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0 && idx < expr.lastIndex) {
                        return expr
                    }
                }
            }
        }
        return if (depth == 0) expr.substring(1, expr.length - 1).trim() else expr
    }

    private fun findMatchingBrace(text: String, openBraceIdx: Int): Int? {
        if (openBraceIdx !in text.indices || text[openBraceIdx] != '{') return null
        var depth = 0
        for (i in openBraceIdx until text.length) {
            when (text[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return null
    }

    private fun mergeAdjacentPlain(list: List<StudySegment>): List<StudySegment> {
        if (list.isEmpty()) return list
        val merged = mutableListOf<StudySegment>()
        for (seg in list) {
            val prev = merged.lastOrNull()
            if (seg is StudySegment.Plain && prev is StudySegment.Plain) {
                merged[merged.lastIndex] = StudySegment.Plain(prev.text + seg.text)
            } else {
                merged.add(seg)
            }
        }
        return merged
    }

    fun cleanInlineMarkdownMarkers(text: String): String =
        text.replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace(Regex("(?<=\\s)\\*(?=\\S)"), "")
            .replace(Regex("(?<=\\S)\\*(?=\\s|$)"), "")
            .trim()

    fun buildStyledInlineText(
        raw: String,
        baseColor: Color,
        boldColor: Color,
        codeColor: Color
    ): AnnotatedString = buildAnnotatedString {
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("**", i) -> {
                    val close = raw.indexOf("**", i + 2)
                    if (close > i + 2) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                            append(raw.substring(i + 2, close))
                        }
                        i = close + 2
                    } else {
                        i += 2
                    }
                }
                raw.startsWith("__", i) -> {
                    val close = raw.indexOf("__", i + 2)
                    if (close > i + 2) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                            append(raw.substring(i + 2, close))
                        }
                        i = close + 2
                    } else {
                        i += 2
                    }
                }
                raw[i] == '`' -> {
                    val close = raw.indexOf('`', i + 1)
                    if (close > i + 1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                color = codeColor,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(raw.substring(i + 1, close))
                        }
                        i = close + 1
                    } else {
                        i++
                    }
                }
                raw[i] == '*' -> {
                    val close = raw.indexOf('*', i + 1)
                    val candidate = if (close > i + 1) raw.substring(i + 1, close) else ""
                    if (close > i + 1 && !candidate.startsWith(" ") && !candidate.endsWith(" ")) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor)) {
                            append(candidate)
                        }
                        i = close + 1
                    } else {
                        // Drop stray markdown '*' rather than displaying ugly stars
                        i++
                    }
                }
                else -> {
                    val nextSpecial = findNextInlineSpecial(raw, i)
                    withStyle(SpanStyle(color = baseColor)) {
                        append(raw.substring(i, nextSpecial))
                    }
                    i = nextSpecial
                }
            }
        }
    }

    private fun findNextInlineSpecial(raw: String, start: Int): Int {
        var idx = start + 1
        while (idx < raw.length) {
            val ch = raw[idx]
            if (ch == '*' || ch == '`' || (ch == '_' && idx + 1 < raw.length && raw[idx + 1] == '_')) {
                break
            }
            idx++
        }
        return idx
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormattedStudyText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    headingColor: Color = AcademicSky,
    fractionColor: Color = AcademicSky,
    isFormulaMode: Boolean = false
) {
    val lines = remember(text, isFormulaMode) {
        StudyTextFormatter.parseLines(text, isFormulaMode = isFormulaMode)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        lines.forEach { line ->
            when {
                line.isDivider -> {
                    HorizontalDivider(
                        color = SlateBorder.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }

                line.segments.isEmpty() -> {
                    Box(modifier = Modifier.height(3.dp))
                }

                line.segments.none { it is StudySegment.Fraction } -> {
                    val joined = line.segments.filterIsInstance<StudySegment.Plain>()
                        .joinToString("") { it.text }
                    val displayText = if (line.isBullet) "•  $joined" else joined
                    val effectiveStyle = when {
                        line.isHeading -> MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                        isFormulaMode -> style.copy(fontFamily = MonoFontFamily)
                        else -> style
                    }
                    val effectiveColor = if (line.isHeading) headingColor else color
                    val annotated = remember(displayText, effectiveColor, headingColor, fractionColor) {
                        StudyTextFormatter.buildStyledInlineText(
                            raw = displayText,
                            baseColor = effectiveColor,
                            boldColor = if (line.isHeading) headingColor else effectiveColor,
                            codeColor = fractionColor
                        )
                    }
                    Text(
                        text = annotated,
                        style = effectiveStyle,
                        modifier = if (line.isBullet) Modifier.padding(start = 4.dp) else Modifier
                    )
                }

                else -> {
                    val effectiveStyle = if (isFormulaMode) {
                        style.copy(fontFamily = MonoFontFamily)
                    } else {
                        style
                    }
                    val effectiveColor = if (line.isHeading) headingColor else color
                    FlowRow(
                        modifier = if (line.isBullet) Modifier.padding(start = 4.dp) else Modifier,
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (line.isBullet) {
                            Text(
                                text = "•  ",
                                style = effectiveStyle,
                                color = effectiveColor,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        line.segments.forEach { segment ->
                            when (segment) {
                                is StudySegment.Plain -> {
                                    // Split long plain segments on spaces so FlowRow wraps gracefully around fractions
                                    val pieces = splitPreservingSpaces(segment.text)
                                    pieces.forEach { piece ->
                                        val annotated = remember(piece, effectiveColor, fractionColor) {
                                            StudyTextFormatter.buildStyledInlineText(
                                                raw = piece,
                                                baseColor = effectiveColor,
                                                boldColor = effectiveColor,
                                                codeColor = fractionColor
                                            )
                                        }
                                        Text(
                                            text = annotated,
                                            style = effectiveStyle,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                }

                                is StudySegment.Fraction -> {
                                    StackedFractionView(
                                        numerator = segment.numerator,
                                        denominator = segment.denominator,
                                        textStyle = effectiveStyle,
                                        textColor = fractionColor,
                                        barColor = fractionColor.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .align(Alignment.CenterVertically)
                                            .padding(horizontal = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StackedFractionView(
    numerator: String,
    denominator: String,
    textStyle: TextStyle,
    textColor: Color,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val subSize = (textStyle.fontSize.value * 0.86f).coerceAtLeast(10f).sp
    val fracStyle = textStyle.copy(
        fontSize = subSize,
        lineHeight = (subSize.value + 3f).sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center
    )
    Column(
        modifier = modifier.width(IntrinsicSize.Max),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = numerator,
            style = fracStyle,
            color = textColor,
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 1.5.dp)
                .height(1.2.dp)
                .background(barColor)
        )
        Text(
            text = denominator,
            style = fracStyle,
            color = textColor,
            textAlign = TextAlign.Center
        )
    }
}

private fun splitPreservingSpaces(text: String): List<String> {
    if (text.length <= 16 || ' ' !in text) return listOf(text)
    val tokens = mutableListOf<String>()
    var i = 0
    while (i < text.length) {
        val spaceIdx = text.indexOf(' ', startIndex = i)
        if (spaceIdx < 0) {
            tokens.add(text.substring(i))
            break
        }
        tokens.add(text.substring(i, spaceIdx + 1))
        i = spaceIdx + 1
    }
    return tokens
}
