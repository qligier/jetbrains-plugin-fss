/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser.FhirPathParserDefinition
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathInvocationExpr
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.ParsingTestCase

/** The Grammar-Kit behavior that docs/fhirpath-language.md section 6 asks to confirm before building on it (the others are golden tests). */
class FhirPathParserSpikesTest : ParsingTestCase("", "fhirpath", FhirPathParserDefinition()) {
    override fun getTestDataPath(): String = "src/test/testData/fhirpath"

    private fun parse(text: String): PsiFile = createPsiFile("spike", text)

    private fun errors(file: PsiFile): List<PsiErrorElement> = PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java).toList()

    /** Spike 3: the fake `invocation_expr` gives one node type and one interface to both rules, with the qualifier as `getExpr()`. */
    fun testInvocationAccessors() {
        val outer = parse("a.where(b)").firstChild as FhirPathInvocationExpr
        val qualifier = outer.expr as FhirPathInvocationExpr
        assertEquals(FhirPathTypes.INVOCATION_EXPR, outer.node.elementType)
        assertEquals(FhirPathTypes.INVOCATION_EXPR, qualifier.node.elementType)
        assertEquals("(b)", outer.argumentList?.text)
        assertEquals("a", qualifier.text)
        assertNull(qualifier.expr)
        assertNull(qualifier.argumentList)
        // an argument is not a qualifier
        assertNull((parse("where(b)").firstChild as FhirPathInvocationExpr).expr)
    }

    /**
     * Spike 7: Grammar-Kit's recursion guard stops at 1,000 levels. A parenthesis costs 2 levels and a nested call 8, so about 490
     * nested parentheses or 120 nested calls parse, far above the corpus (64). Deeper input gets a parse error, not a stack overflow.
     */
    fun testDeepNesting() {
        fun parens(depth: Int) = "(".repeat(depth) + "a" + ")".repeat(depth)

        fun calls(depth: Int) = "f(".repeat(depth) + "a" + ")".repeat(depth)
        assertEmpty(errors(parse(parens(450))))
        assertNotEmpty(errors(parse(parens(550))))
        assertEmpty(errors(parse(calls(110))))
        assertNotEmpty(errors(parse(calls(150))))
        assertEmpty(errors(parse("-".repeat(300) + "a")))
        val deep = parse(parens(5_000))
        assertEquals(parens(5_000), deep.text)
        assertNotEmpty(errors(deep))
    }

    /** A chain of one operator is a loop, not a recursion: 5,000 operands parse. */
    fun testLongChains() {
        assertEmpty(errors(parse(List(5_000) { "a$it" }.joinToString(" | "))))
        assertEmpty(errors(parse(List(5_000) { "a$it" }.joinToString("."))))
        assertEmpty(errors(parse("x" + "[0]".repeat(5_000))))
    }
}
