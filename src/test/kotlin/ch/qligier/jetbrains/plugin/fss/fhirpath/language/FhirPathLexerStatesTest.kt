/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexerAdapter
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import com.intellij.lexer.Lexer
import com.intellij.psi.TokenType
import com.intellij.testFramework.LexerTestCase
import java.io.File

/**
 * Lexer invariants on hand-written expressions and on the golden test inputs: full coverage, correct restarts from every state-0
 * token (`checkCorrectRestart`), and the states that make restarts safe: tokens after `.` (F4) and after an unterminated token (F7)
 * are never restart points.
 */
class FhirPathLexerStatesTest : LexerTestCase() {
    override fun createLexer(): Lexer = FhirPathLexerAdapter()

    override fun getDirPath(): String = "src/test/testData/fhirpath/lexer"

    private val cases =
        listOf(
            "Patient.name.where(use = 'official').given.first()",
            "a.div.mod.and.true.is(T).as(U)",
            "a . /* c */ // d\n  true and false",
            "a.\nand",
            "is(T) and contains('x') or a contains 'x'",
            "%resource.where(\$this is Patient and \$index < \$total)",
            "%`vs-1` | %'vs-1' | %vs-1 | % resource | %1",
            "5 'mg' + 3 days - @2015-02-04T14:34-01:00 + @T14:34:28Z",
            "5.toString() + 1e5 + .5 + 007.50 + 5L",
            "name = 'abc\n  and b.`c` = x",
            "a /* c\nb and c",
            "a.`div\n.b and c",
            "a.where(x = \"abc\n  ) and b",
            "'\\'",
            "'a\\'b' + 'a\nb' + \"a\" + `a b`",
            "a ! b <> c ; d é",
            "x[0][1] | {} | { } | T { a: 1 } | {:}",
            "@2015-02-04T14:34-01:0 and x",
            "@2016-02-2x9 + @T14:34:2.5 + @T14:34:28.x",
            "@20x and @T1x and @2015-0T",
            "%'vs\n and b",
            "a.\n",
            "a.",
            "'abc",
            "/*",
            "$",
            "%",
            "@",
        )

    private fun files(): List<Pair<String, String>> =
        File(dirPath)
            .listFiles { f -> f.name.endsWith(".fhirpath") }!!
            .sortedBy { it.name }
            .map { it.name to it.readText() }

    private fun all(): List<Pair<String, String>> = cases.map { it to it } + files()

    fun testCoverage() {
        val problems = ArrayList<String>()
        for ((name, text) in all()) {
            val lexer = createLexer()
            lexer.start(text)
            var expected = 0
            while (lexer.tokenType != null) {
                if (lexer.tokenStart != expected) problems += "$name: gap at $expected"
                if (lexer.tokenEnd <= lexer.tokenStart) problems += "$name: empty token at ${lexer.tokenStart}"
                expected = lexer.tokenEnd
                lexer.advance()
            }
            if (expected != text.length) problems += "$name: tokens end at $expected of ${text.length}"
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    fun testRestartFromEveryInitialStateToken() {
        val failures = ArrayList<String>()
        for ((name, text) in all()) {
            try {
                checkCorrectRestart(text)
            } catch (e: Throwable) {
                failures += "$name: ${e.message?.lineSequence()?.firstOrNull()}"
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    /** Tokens with their start state, as `TYPE@start:state`. */
    private fun tokens(text: String): List<Triple<String, String, Int>> {
        val lexer = createLexer()
        lexer.start(text)
        val out = ArrayList<Triple<String, String, Int>>()
        while (lexer.tokenType != null) {
            out +=
                Triple(
                    lexer.tokenType.toString().removePrefix("FhirPathTokenType."),
                    text.substring(lexer.tokenStart, lexer.tokenEnd),
                    lexer.state,
                )
            lexer.advance()
        }
        return out
    }

    fun testWordsAfterDotAreNamesAndNotRestartPoints() {
        val tokens = tokens("a . /* c */ // d\n  true and b.div")
        val afterDot =
            tokens
                .dropWhile { it.second != "." }
                .drop(1)
                .let { rest -> rest.take(rest.indexOfFirst { it.second == "true" } + 1) }
        // whitespace, comments and the word after the dot are lexed in AFTER_DOT, which is not state 0
        assertEquals(
            listOf("WHITE_SPACE", "BLOCK_COMMENT", "WHITE_SPACE", "LINE_COMMENT", "WHITE_SPACE", "IDENTIFIER"),
            afterDot.map { it.first },
        )
        assertTrue(afterDot.all { it.third != 0 })
        assertEquals("and", tokens.first { it.second == "and" }.first)
        assertEquals(0, tokens.first { it.second == "and" }.third)
        assertEquals("IDENTIFIER", tokens.last().first)
    }

    fun testTokensAfterAnUnterminatedTokenAreNotRestartPoints() {
        for (text in listOf("name = 'abc\n  and b", "a /* c\nb and c", "a.`div\n.b and c", "x = \"abc\n and b")) {
            val tokens = tokens(text)
            val cut =
                tokens.indexOfFirst {
                    it.second.startsWith("'") || it.second.startsWith("/*") || it.second.startsWith("`") ||
                        it.second.startsWith(
                            "\"",
                        )
                }
            assertFalse("$text: the unterminated token keeps its first line only", tokens[cut].second.contains('\n'))
            assertTrue(
                "$text: tokens after the cut are not restart points: $tokens",
                tokens.drop(cut + 1).all { it.third != 0 },
            )
            assertEquals(
                "$text: keywords stay keywords after the cut",
                "and",
                tokens.first { it.second == "and" }.first,
            )
        }
    }

    /** What JFlex read past a date or time and backed up over is lexed in LOOKAHEAD, which is not a restart point; keywords stay keywords. */
    fun testTokensReadPastADateAreNotRestartPoints() {
        val tokens = tokens("@2015-02-04T14:34-01:0 and x")
        assertEquals(
            listOf(
                "DATETIME",
                "-",
                "INTEGER",
                ":",
                "INTEGER",
                "WHITE_SPACE",
                "and",
                "WHITE_SPACE",
                "IDENTIFIER",
            ),
            tokens.map { it.first },
        )
        assertEquals(listOf(0, 1, 1, 1, 1, 1, 0, 0, 0), tokens.map { if (it.third == 0) 0 else 1 })
        val percent = tokens("%'vs\n and b")
        assertEquals(listOf("%", "STRING"), percent.take(2).map { it.first })
        assertTrue("$percent", percent.drop(1).all { it.third != 0 })
    }

    fun testBadCharacters() {
        for (text in listOf("!", "@", "\\", "#", ";", "é", " ", "\u000c", "@20")) {
            assertEquals(text, TokenType.BAD_CHARACTER.toString(), tokens(text).first().first)
        }
        assertEquals(FhirPathTypes.NE.toString().removePrefix("FhirPathTokenType."), tokens("!=").single().first)
    }
}
