/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType

/**
 * The lexical problems of docs/fhirpath-language.md F7, F8 and F13, as a plain function over tokens (F15): the lexer accepts these
 * tokens leniently, so that the parser can go on, and this function says what is wrong with them. An annotator calls [check] on each
 * leaf; the bench calls it on every token of an expression, so that "we report an error" includes these errors. On a whole text, it
 * also reports an empty expression, which the parser accepts (F12).
 */
object FhirPathLexicalChecks {
    enum class Severity { ERROR, WARNING }

    enum class Kind(
        val severity: Severity,
        val message: String,
    ) {
        UNTERMINATED_STRING(Severity.ERROR, "Unterminated string"),
        UNTERMINATED_IDENTIFIER(Severity.ERROR, "Unterminated delimited identifier"),
        UNTERMINATED_COMMENT(Severity.ERROR, "Unterminated comment"),
        DOUBLE_QUOTED_STRING(Severity.ERROR, "FHIRPath strings use single quotes"),
        TIME_ZONE(Severity.ERROR, "A time has no time zone"),
        UNKNOWN_SPECIAL_VARIABLE(
            Severity.ERROR,
            "Unknown variable: the special variables are \$this, \$index and \$total",
        ),
        UNKNOWN_ESCAPE(
            Severity.WARNING,
            "Unknown escape: FHIRPath ignores the backslash, and the HL7 engine (IG Publisher) rejects it",
        ),
        MALFORMED_UNICODE_ESCAPE(
            Severity.WARNING,
            "\\u needs four hexadecimal digits; the HL7 engine (IG Publisher) rejects it",
        ),
        EMPTY_EXPRESSION(Severity.ERROR, "Empty expression"),
    }

    /** A problem in a token, at `[start, end)`: relative to the token for [check] on a token, absolute for [check] on a text. */
    data class Problem(
        val kind: Kind,
        val start: Int,
        val end: Int,
    ) {
        val severity: Severity get() = kind.severity
    }

    private val SPECIAL_VARIABLES = setOf("this", "index", "total")

    /** The characters that may follow a backslash (the spec's `ESC`), besides `u` and four hexadecimal digits. */
    private const val ESCAPES = "`\"'\\/fnrt"

    /** The problems of one token. */
    fun check(
        type: IElementType,
        text: CharSequence,
    ): List<Problem> {
        if (text.isEmpty()) return emptyList()
        return when (type) {
            FhirPathTypes.STRING -> {
                val problems = ArrayList<Problem>()
                if (text[0] == '"') problems += Problem(Kind.DOUBLE_QUOTED_STRING, 0, text.length)
                quoted(text, Kind.UNTERMINATED_STRING, problems)
                problems
            }

            FhirPathTypes.DELIMITED_IDENTIFIER -> {
                ArrayList<Problem>().also {
                    quoted(
                        text,
                        Kind.UNTERMINATED_IDENTIFIER,
                        it,
                    )
                }
            }

            // %'name' and %`name`: always terminated (an unterminated quote after `%` is lexed as PERCENT and a separate token)
            FhirPathTypes.ENV_VARIABLE -> {
                if (text.length >= 3 && (text[1] == '\'' || text[1] == '`')) {
                    ArrayList<Problem>().also {
                        escapes(
                            text,
                            2,
                            text.length - 1,
                            it,
                        )
                    }
                } else {
                    emptyList()
                }
            }

            FhirPathTypes.BLOCK_COMMENT -> {
                if (text.length >= 4 && text.endsWith("*/")) {
                    emptyList()
                } else {
                    listOf(
                        Problem(
                            Kind.UNTERMINATED_COMMENT,
                            0,
                            text.length,
                        ),
                    )
                }
            }

            FhirPathTypes.TIME -> {
                val zone = (2 until text.length).firstOrNull { text[it] == 'Z' || text[it] == '+' || text[it] == '-' }
                if (zone == null) emptyList() else listOf(Problem(Kind.TIME_ZONE, zone, text.length))
            }

            FhirPathTypes.SPECIAL_VARIABLE -> {
                if (text.substring(1) in SPECIAL_VARIABLES) {
                    emptyList()
                } else {
                    listOf(
                        Problem(
                            Kind.UNKNOWN_SPECIAL_VARIABLE,
                            0,
                            text.length,
                        ),
                    )
                }
            }

            else -> {
                emptyList()
            }
        }
    }

    /**
     * The problems of every token of [text], lexed from its start, and [Kind.EMPTY_EXPRESSION] over the whole text when it has only
     * whitespace and comments. That is an error in a host string; a scratch `.fhirpath` file may be empty ([emptyIsError] false).
     */
    fun check(
        text: CharSequence,
        emptyIsError: Boolean = true,
    ): List<Problem> {
        val problems = ArrayList<Problem>()
        val lexer = FhirPathLexerAdapter()
        lexer.start(text)
        var empty = true
        while (lexer.tokenType != null) {
            val type = lexer.tokenType!!
            val start = lexer.tokenStart
            if (type != TokenType.WHITE_SPACE && type != FhirPathTypes.LINE_COMMENT && type != FhirPathTypes.BLOCK_COMMENT) {
                empty =
                    false
            }
            for (p in check(type, text.subSequence(start, lexer.tokenEnd))) {
                problems +=
                    p.copy(
                        start = p.start + start,
                        end = p.end + start,
                    )
            }
            lexer.advance()
        }
        if (empty && emptyIsError) problems += Problem(Kind.EMPTY_EXPRESSION, 0, text.length)
        return problems
    }

    /** A quoted token: unterminated when its first unescaped closing quote is not its last character; then its escapes. */
    private fun quoted(
        text: CharSequence,
        unterminated: Kind,
        problems: MutableList<Problem>,
    ) {
        val quote = text[0]
        var i = 1
        while (i < text.length && text[i] != quote) i += if (text[i] == '\\') 2 else 1
        val terminated = i == text.length - 1
        if (!terminated) problems += Problem(unterminated, 0, text.length)
        escapes(text, 1, if (terminated) text.length - 1 else text.length, problems)
    }

    private fun escapes(
        text: CharSequence,
        from: Int,
        to: Int,
        problems: MutableList<Problem>,
    ) {
        var i = from
        while (i < to) {
            if (text[i] != '\\' || i + 1 >= to) {
                i++
                continue
            }
            val next = text[i + 1]
            when {
                next in ESCAPES -> {
                    Unit
                }

                next == 'u' -> {
                    var hex = 0
                    while (hex < 4 && i + 2 + hex < to && text[i + 2 + hex].isHexDigit()) hex++
                    if (hex < 4) problems += Problem(Kind.MALFORMED_UNICODE_ESCAPE, i, i + 2 + hex)
                    i += 2 + hex
                    continue
                }

                else -> {
                    problems += Problem(Kind.UNKNOWN_ESCAPE, i, i + 2)
                }
            }
            i += 2
        }
    }

    private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
}
