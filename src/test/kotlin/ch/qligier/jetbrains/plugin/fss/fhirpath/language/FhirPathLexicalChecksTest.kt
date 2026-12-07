/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexicalChecks
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexicalChecks.Kind
import junit.framework.TestCase

/** The lexical problems of docs/fhirpath-language.md F7, F8 and F13 (FhirPathLexicalChecks). */
class FhirPathLexicalChecksTest : TestCase() {
    private fun problems(text: String): List<String> =
        FhirPathLexicalChecks.check(text).map { "${it.kind} ${text.substring(it.start, it.end).replace("\n", "\\n")}" }

    fun testValidTokensHaveNoProblem() {
        val text =
            "%resource.where(\$this.a = 'a\\'b\\u00e9\\n\\\\\\/' and `x\\`y` ~ %`vs-1` and %'vs-1' and \$index < \$total) /* c */ // d\n" +
                "and @T14:34:28.5 > @2015-02-04T14:34-01:00 and @2015TZ"
        assertEquals(emptyList<String>(), problems(text))
    }

    fun testUnterminatedTokens() {
        assertEquals(listOf("${Kind.UNTERMINATED_STRING} 'abc"), problems("a = 'abc\nand b"))
        assertEquals(listOf("${Kind.UNTERMINATED_STRING} '\\'"), problems("'\\'"))
        assertEquals(listOf("${Kind.UNTERMINATED_IDENTIFIER} `div"), problems("a.`div\n.b"))
        assertEquals(listOf("${Kind.UNTERMINATED_COMMENT} /* c"), problems("a /* c\nb"))
        assertEquals(listOf("${Kind.UNTERMINATED_COMMENT} /*/"), problems("a /*/"))
        // `%` before an unterminated string is PERCENT, then the string
        assertEquals(listOf("${Kind.UNTERMINATED_STRING} 'vs"), problems("%'vs"))
    }

    fun testLenientTokens() {
        assertEquals(listOf("${Kind.DOUBLE_QUOTED_STRING} \"a\""), problems("\"a\""))
        assertEquals(listOf("${Kind.DOUBLE_QUOTED_STRING} \"a", "${Kind.UNTERMINATED_STRING} \"a"), problems("\"a"))
        assertEquals(listOf("${Kind.TIME_ZONE} Z", "${Kind.TIME_ZONE} +01:00"), problems("@T14:34:28Z | @T14:34+01:00"))
        assertEquals(
            listOf("${Kind.UNKNOWN_SPECIAL_VARIABLE} \$foo", "${Kind.UNKNOWN_SPECIAL_VARIABLE} \$"),
            problems("\$foo | \$"),
        )
    }

    fun testEscapes() {
        assertEquals(
            listOf(
                "${Kind.UNKNOWN_ESCAPE} \\d",
                "${Kind.MALFORMED_UNICODE_ESCAPE} \\u12",
                "${Kind.MALFORMED_UNICODE_ESCAPE} \\u",
            ),
            problems("matches('\\d+ \\u12 \\uZZZZ')"),
        )
        assertEquals(listOf("${Kind.UNKNOWN_ESCAPE} \\q"), problems("`a\\q`"))
        assertEquals(listOf("${Kind.UNKNOWN_ESCAPE} \\q"), problems("%'\\q'"))
        assertEquals(emptyList<String>(), problems("'\\\\d'"))
    }

    /** The parser accepts an empty expression (F12); in a host string, it is an error. */
    fun testEmptyExpression() {
        assertEquals(listOf("${Kind.EMPTY_EXPRESSION} "), problems(""))
        assertEquals(listOf("${Kind.EMPTY_EXPRESSION}  // a\\n/* b */"), problems(" // a\n/* b */"))
        assertEquals(listOf("${Kind.UNTERMINATED_COMMENT} /* a", "${Kind.EMPTY_EXPRESSION} /* a"), problems("/* a"))
        assertEquals(emptyList<String>(), FhirPathLexicalChecks.check("", emptyIsError = false).map { it.kind })
        assertEquals(emptyList<String>(), problems("a // b"))
    }

    fun testSeverities() {
        assertTrue(
            Kind.entries
                .filter { it.severity == FhirPathLexicalChecks.Severity.WARNING }
                .toSet() == setOf(Kind.UNKNOWN_ESCAPE, Kind.MALFORMED_UNICODE_ESCAPE),
        )
    }
}
