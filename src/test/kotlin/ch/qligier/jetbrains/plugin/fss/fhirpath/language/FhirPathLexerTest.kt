/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexerAdapter
import com.intellij.lexer.Lexer
import com.intellij.testFramework.LexerTestCase

/**
 * Golden lexer tests: each `testData/fhirpath/lexer/<Name>.fhirpath` is tokenized and compared with `<Name>.txt`, which is created
 * on the first run (the test then fails once, so that it gets reviewed).
 */
class FhirPathLexerTest : LexerTestCase() {
    override fun createLexer(): Lexer = FhirPathLexerAdapter()

    override fun getDirPath(): String = "src/test/testData/fhirpath/lexer"

    override fun getPathToTestDataFile(extension: String): String = "$dirPath/${getTestName(false)}$extension"

    fun testSmoke() = doFileTest("fhirpath")

    /** Reserved words, and words after `.` (with whitespace and comments in between), which are always names (F3, F4). */
    fun testKeywords() = doFileTest("fhirpath")

    /** Numbers, dates, times (a zone is accepted, F8), quantities, `{}`, and `@` without a date. */
    fun testLiterals() = doFileTest("fhirpath")

    /** Escapes, multi-line strings, double quotes (F8), delimited identifiers. */
    fun testStrings() = doFileTest("fhirpath")

    /** `%` variables as one token, `PERCENT` before anything else, `$` names (F5). */
    fun testVariables() = doFileTest("fhirpath")

    fun testOperators() = doFileTest("fhirpath")

    fun testComments() = doFileTest("fhirpath")

    /** Unterminated tokens keep their first line; the rest is lexed again (F7). */
    fun testUnterminatedString() = doFileTest("fhirpath")

    fun testUnterminatedComment() = doFileTest("fhirpath")

    fun testUnterminatedIdentifier() = doFileTest("fhirpath")

    fun testUnterminatedDoubleQuoted() = doFileTest("fhirpath")

    /** `'\'`: the lexer reads `\'` as an escape, so the string is unterminated (F7). */
    fun testBackslashQuote() = doFileTest("fhirpath")

    fun testBadCharacters() = doFileTest("fhirpath")
}
