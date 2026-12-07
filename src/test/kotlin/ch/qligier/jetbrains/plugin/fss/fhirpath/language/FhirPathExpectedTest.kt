/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser.FhirPathExpected
import junit.framework.TestCase

/** The wording of "expected" parse errors (docs/fhirpath-language.md F12), from Grammar-Kit's lists. */
class FhirPathExpectedTest : TestCase() {
    fun testPunctuationAndKeywordsAreQuoted() {
        assertEquals("<expression> or ')'", FhirPathExpected.reword("<expression> or FhirPathTokenType.)"))
        assertEquals("'=' or 'and'", FhirPathExpected.reword("FhirPathTokenType.= or FhirPathTokenType.and"))
    }

    /** `,` and `or` are tokens as well as separators. */
    fun testSeparatorTokens() {
        assertEquals("')' or ','", FhirPathExpected.reword("FhirPathTokenType.) or FhirPathTokenType.,"))
        assertEquals(
            "',', 'or' or 'xor'",
            FhirPathExpected.reword("FhirPathTokenType.,, FhirPathTokenType.or or FhirPathTokenType.xor"),
        )
        assertEquals(
            "'<', '<=' or ']'",
            FhirPathExpected.reword("FhirPathTokenType.<, FhirPathTokenType.<= or FhirPathTokenType.]"),
        )
    }

    /** Named tokens read as rule names, a plain and a delimited name as one; names come before quoted tokens. */
    fun testNamedTokens() {
        assertEquals(
            "<name> or <special variable>",
            FhirPathExpected.reword(
                "FhirPathTokenType.DELIMITED_IDENTIFIER, FhirPathTokenType.IDENTIFIER or FhirPathTokenType.SPECIAL_VARIABLE",
            ),
        )
        assertEquals(
            "<name>, <string> or '`'",
            FhirPathExpected.reword("FhirPathTokenType.IDENTIFIER, FhirPathTokenType.STRING or FhirPathTokenType.`"),
        )
        assertEquals(
            "<element selector>, ':' or '}'",
            FhirPathExpected.reword("<element selector>, FhirPathTokenType.: or FhirPathTokenType.}"),
        )
    }

    /** After a complete operand Grammar-Kit lists only the postfix continuations. */
    fun testOperator() {
        assertEquals(
            "<operator>",
            FhirPathExpected.reword("FhirPathTokenType.., FhirPathTokenType.[, FhirPathTokenType.as or FhirPathTokenType.is"),
        )
        assertEquals(
            "<operator> or <string>",
            FhirPathExpected.reword(
                "FhirPathTokenType.., FhirPathTokenType.STRING, FhirPathTokenType.[, FhirPathTokenType.as or FhirPathTokenType.is",
            ),
        )
        assertEquals("'.' or '['", FhirPathExpected.reword("FhirPathTokenType.. or FhirPathTokenType.["))
    }

    fun testUnreadableListsAreKept() {
        assertEquals("", FhirPathExpected.reword(""))
        assertEquals("<expression>", FhirPathExpected.reword("<expression>"))
        assertEquals("something else", FhirPathExpected.reword("something else"))
        assertEquals("<a>, <b> and ...", FhirPathExpected.reword("<a>, <b> and ..."))
        assertEquals("<a> or", FhirPathExpected.reword("<a> or"))
    }
}
