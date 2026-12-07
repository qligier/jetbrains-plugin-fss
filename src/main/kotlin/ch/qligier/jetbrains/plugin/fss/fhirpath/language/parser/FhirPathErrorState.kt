/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser

import com.intellij.lang.parser.GeneratedParserUtilBase

/**
 * The generated parser's error state (installed by [FhirPathParserUtil.adapt_builder_]), with the expected tokens worded for people
 * (docs/fhirpath-language.md F12). Grammar-Kit names a token by its `toString()`, which the PSI dumps also use, so the wording is
 * done here rather than in `FhirPathTokenType`.
 */
class FhirPathErrorState : GeneratedParserUtilBase.ErrorState() {
    /**
     * A junk error element ran to the end of the text, so the closers still open there are not reported again (see
     * [FhirPathParserUtil.closer]). Junk is consumed only after a pin, so its error element is never rolled back and this stays true.
     */
    var junkAtEnd = false

    override fun getExpected(
        position: Int,
        expected: Boolean,
    ): String = FhirPathExpected.reword(super.getExpected(position, expected))
}

/**
 * Rewords Grammar-Kit's list of expected things, `<expression>, FhirPathTokenType.) or FhirPathTokenType.IDENTIFIER`:
 * - punctuation and keywords are quoted, as in `')'` and `'and'`;
 * - named tokens read as rule names: `<name>` (plain or delimited), `<string>`, `<number>`;
 * - after a complete operand, Grammar-Kit lists only the postfix continuations (`.`, `[`, `is`, `as`), since binary operators are
 *   matched without recording what was expected; these four together read `<operator>`.
 *
 * Names in angle brackets come first, then the quoted tokens, each group in alphabetical order. A list we cannot read, such as one
 * Grammar-Kit cut short, is returned unchanged.
 */
object FhirPathExpected {
    private const val PREFIX = "FhirPathTokenType."
    private const val OR = " or "
    private const val COMMA = ", "

    private val NAMED =
        mapOf(
            "IDENTIFIER" to "<name>",
            "DELIMITED_IDENTIFIER" to "<name>",
            "ENV_VARIABLE" to "<external constant>",
            "SPECIAL_VARIABLE" to "<special variable>",
            "STRING" to "<string>",
            "INTEGER" to "<number>",
            "DECIMAL" to "<number>",
            "LONG_NUMBER" to "<number>",
            "DATE" to "<date>",
            "DATETIME" to "<date and time>",
            "TIME" to "<time>",
            "LINE_COMMENT" to "<comment>",
            "BLOCK_COMMENT" to "<comment>",
        )

    private val POSTFIX = setOf("'.'", "'['", "'is'", "'as'")

    fun reword(expected: String): String {
        val items = split(expected) ?: return expected
        val words = LinkedHashSet<String>()
        for (item in items) {
            words +=
                when {
                    item.startsWith("<") -> item
                    else -> item.removePrefix(PREFIX).let { NAMED[it] ?: "'$it'" }
                }
        }
        if (words.containsAll(POSTFIX)) {
            words.removeAll(POSTFIX)
            words += "<operator>"
        }
        val sorted = words.sortedWith(compareBy({ !it.startsWith("<") }, { it }))
        return when (sorted.size) {
            0 -> ""
            1 -> sorted[0]
            else -> sorted.dropLast(1).joinToString(COMMA) + OR + sorted.last()
        }
    }

    /**
     * The items of Grammar-Kit's list (`a, b or c`), or null if the text is not such a list. A token item runs to the first separator
     * after its first character, which keeps `FhirPathTokenType.,` and `FhirPathTokenType.or` whole.
     */
    private fun split(text: String): List<String>? {
        val out = ArrayList<String>()
        var i = 0
        while (i < text.length) {
            val end =
                when {
                    text.startsWith("<", i) -> {
                        text.indexOf('>', i).let { if (it < 0) return null else it + 1 }
                    }

                    text.startsWith(PREFIX, i) -> {
                        var k = i + PREFIX.length + 1
                        while (k < text.length && !text.startsWith(COMMA, k) && !text.startsWith(OR, k)) k++
                        if (k > text.length) return null
                        k
                    }

                    else -> {
                        return null
                    }
                }
            out += text.substring(i, end)
            i =
                when {
                    end == text.length -> end
                    text.startsWith(COMMA, end) -> end + COMMA.length
                    text.startsWith(OR, end) -> end + OR.length
                    else -> return null
                }
            if (i == text.length && end != text.length) return null
        }
        return out
    }
}
