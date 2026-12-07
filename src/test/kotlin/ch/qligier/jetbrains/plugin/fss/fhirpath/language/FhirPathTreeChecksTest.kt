/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser.FhirPathParserDefinition
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser.FhirPathTreeChecks
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser.FhirPathTreeChecks.Kind
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.ParsingTestCase

/** The syntax errors the parser accepts on purpose (docs/fhirpath-language.md F10, F11), found on the tree. */
class FhirPathTreeChecksTest : ParsingTestCase("", "fhirpath", FhirPathParserDefinition()) {
    override fun getTestDataPath(): String = "src/test/testData/fhirpath"

    /** The problems of [text] as `KIND 'text'`, after checking that it parses without an error element. */
    private fun problems(text: String): List<String> {
        val file = createPsiFile("checks", text)
        assertEmpty(PsiTreeUtil.collectElementsOfType(file, PsiErrorElement::class.java).map { it.errorDescription })
        return FhirPathTreeChecks.checkTree(file.node).map { "${it.kind} '${it.range.substring(text)}'" }
    }

    fun testSortDirections() {
        assertEmpty(problems("sort(a asc, b desc) | a.sort(b.c desc).first()"))
        assertEmpty(problems("sort(desc) | sort(asc asc)"))
        assertEquals(listOf("${Kind.SORT_DIRECTION_OUTSIDE_SORT} 'asc'"), problems("where(a asc)"))
        assertEquals(
            listOf("${Kind.SORT_DIRECTION_OUTSIDE_SORT} 'desc'"),
            problems("a.where(b /* c */ desc).sort(c asc)"),
        )
        // the spec grammar's `sort` is a keyword: a delimited name is an ordinary function
        assertEquals(listOf("${Kind.SORT_DIRECTION_OUTSIDE_SORT} 'desc'"), problems("`sort`(a desc)"))
    }

    fun testSpecialVariableCalls() {
        assertEmpty(problems("\$this | a.\$index.b | \$total + 1"))
        assertEquals(listOf("${Kind.SPECIAL_VARIABLE_CALL} '\$this'"), problems("\$this(x)"))
        assertEquals(listOf("${Kind.SPECIAL_VARIABLE_CALL} '\$index'"), problems("a.\$index ()"))
    }

    fun testDeepTrees() {
        assertEmpty(problems("x" + ".a".repeat(5_000)))
        assertEquals(1, problems("x" + ".a".repeat(5_000) + ".where(b asc)").size)
    }
}
