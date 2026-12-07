/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser.FhirPathParserDefinition
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathElementType
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.ParsingTestCase
import java.io.File

/**
 * Golden PSI tests: each `testData/fhirpath/parser/<Name>.fhirpath` is parsed and compared with `<Name>.txt`. A missing `.txt` file
 * is created on the first run (and the test fails once, so it gets reviewed). One expression per file, since a file holds one.
 * Valid inputs must parse without an error element; the others check the recovery of docs/fhirpath-language.md F12.
 */
class FhirPathParsingTest : ParsingTestCase("parser", "fhirpath", FhirPathParserDefinition()) {
    override fun getTestDataPath(): String = "src/test/testData/fhirpath"

    override fun skipSpaces(): Boolean = false

    override fun includeRanges(): Boolean = true

    private fun valid() = doTest(true, true)

    private fun invalid() = doTest(true, false)

    fun testSmoke() = valid()

    /** Every level of docs/fhirpath-language.md section 2.1, lowest first. */
    fun testPrecedence() = valid()

    /** Every binary operator is left-associative, `implies` included. */
    fun testAssociativity() = valid()

    /** A sign applies to its operand only: `-5.abs()` is `(neg (. 5 (call abs)))`, `-a * b` is `(* (neg a) b)`. */
    fun testPolarity() = valid()

    /** Spike 2: `type_expr` is postfix, its type name greedy except before `(`. */
    fun testTypeExpressions() = valid()

    /** Spike 6: `is`, `as`, `in` and `contains` at the start of a term are names; after `.`, every word is. */
    fun testInvocations() = valid()

    /** Spike 5: quantities with a string or a calendar word; `{}` and `{ }`. */
    fun testLiterals() = valid()

    fun testVariables() = valid()

    fun testSelectors() = valid()

    /** Spike 1: a sort direction wraps the argument before it, in any argument list. */
    fun testSort() = valid()

    /** M3: selectors nested, with invocations after them, as arguments, in unions; typed and empty. */
    fun testSelectorForms() = valid()

    /** M3: a direction after an operator, chains after `sort()`, `asc` and `desc` as names, signs. */
    fun testSortForms() = valid()

    /** M2: one token per date, datetime and time form, long numbers, UCUM and singular calendar units. */
    fun testLiteralKinds() = valid()

    /** M2: keywords and delimited names in external constants, members, type segments; sort words as names. */
    fun testNameKinds() = valid()

    fun testEmpty() = valid()

    fun testComments() = valid()

    // Recovery (spike 4: pins keep their nodes)

    fun testMissingOperand() = invalid()

    fun testMissingMember() = invalid()

    fun testMissingIndex() = invalid()

    fun testOpenCall() = invalid()

    fun testExtraParenthesis() = invalid()

    fun testArgumentJunk() = invalid()

    fun testTrailingComma() = invalid()

    fun testParenJunk() = invalid()

    /** Spike 5: `mg` is not a calendar unit, so `5 mg` is a number followed by a stray name. */
    fun testUnitWord() = invalid()

    fun testEmptySelector() = invalid()

    fun testListBraces() = invalid()

    fun testPercentAlone() = invalid()

    fun testMissingType() = invalid()

    fun testDoubleDot() = invalid()

    fun testMemberParenthesis() = invalid()

    // Recovery (M5): one error per damage, every node before it kept

    /** Junk that runs to the end says what is expected: the missing `)` is not a second error. */
    fun testJunkAtEnd() = invalid()

    fun testParenJunkAtEnd() = invalid()

    /** The closer is missing before an operator: the call ends there, and `and b` goes on outside it. */
    fun testOpenCallOperator() = invalid()

    /** An unterminated string or comment at the end swallows the closers: only the lexical check reports it. */
    fun testUnterminatedArgument() = invalid()

    fun testUnterminatedCommentArgument() = invalid()

    fun testNestedOpenCalls() = invalid()

    fun testMissingOperandAtEnd() = invalid()

    fun testIndexMissingExpression() = invalid()

    fun testIndexJunk() = invalid()

    fun testSelectorJunk() = invalid()

    fun testSelectorMissingValue() = invalid()

    fun testSelectorOpen() = invalid()

    /** Every composite node type appears in a golden file (EXPR is the abstract supertype of the expressions). */
    fun testGoldenFilesCoverEveryNodeType() {
        val nodeTypes =
            FhirPathTypes::class.java.fields
                .map { it.get(null) }
                .filterIsInstance<FhirPathElementType>()
                .map { it.toString() }
                .toSet()
        val abstract = setOf(FhirPathTypes.EXPR.toString())
        val seen = HashSet<String>()
        for (file in File(testDataPath, "parser").listFiles { f -> f.name.endsWith(".fhirpath") }!!) {
            val psi = createPsiFile(file.nameWithoutExtension, file.readText())
            PsiTreeUtil.processElements(psi) { element ->
                seen += element.node.elementType.toString()
                true
            }
        }
        assertEquals("node types not covered by a golden file", emptySet<String>(), nodeTypes - abstract - seen)
    }
}
