/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.documentation

import ch.qligier.jetbrains.plugin.fss.fsh.FshLanguage
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshInsertRule
import com.intellij.psi.PsiFileFactory
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.parentOfType
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Expands insert rules as SUSHI does: arguments, substitution and what SUSHI reports.
 */
class FshInsertExpansionTest : BasePlatformTestCase() {
    fun testParameterizedRuleSet() {
        val expansion =
            expand(
                """
                RuleSet: bundleEntry(type, id)
                * fullUrl = "http://fhir.ch-idmp.smc.admin.ch/{type}/{id}"
                * resource = {id}

                Instance: MyBundle
                InstanceOf: Bundle
                * entry[+] <caret>insert bundleEntry(Ingredient, Histidinum)
                """,
            )!!
        assertNull(expansion.problem)
        assertEquals(listOf("type", "id"), expansion.parameters)
        assertEquals(listOf("Ingredient", "Histidinum"), expansion.arguments)
        assertEquals(
            listOf("* fullUrl = \"http://fhir.ch-idmp.smc.admin.ch/Ingredient/Histidinum\"", "* resource = Histidinum"),
            expansion.rules,
        )
    }

    fun testArgumentsAreReadAsSushiReadsThem() {
        val expansion =
            expand(
                """
                RuleSet: RS(a, b, c, d, e)
                * a = "{a}|{b}|{c}|{d}|{e}"

                Profile: P
                * <caret>insert RS(  spaced value , with\, comma\) , [[bracketed, (value)]], , [[x]]\, y]])
                """,
            )!!
        assertEquals(listOf("spaced value", "with, comma)", "bracketed, (value)", "", "x]], y"), expansion.arguments)
        assertEquals(listOf("* a = \"spaced value|with, comma)|bracketed, (value)||x]], y\""), expansion.rules)
    }

    fun testIndentationIsKeptAndCommentsAreDropped() {
        val expansion =
            expand(
                """
                RuleSet: RS(p)
                * item // A comment
                  * {p} = 1 // Another one
                // {p}

                Profile: P
                * <caret>insert RS(value)
                """,
            )!!
        assertEquals(listOf("* item", "  * value = 1"), expansion.rules)
    }

    fun testRuleSetWithoutParameters() {
        val expansion =
            expand(
                """
                RuleSet: Plain
                * status = #final
                * code = "{p}"

                Profile: P
                * <caret>insert Plain
                """,
            )!!
        assertNull(expansion.problem)
        assertNull(expansion.parameters)
        assertNull(expansion.arguments)
        assertEquals(listOf("* status = #final", "* code = \"{p}\""), expansion.rules)
    }

    fun testArgumentsForARuleSetWithoutParameters() {
        val expansion = expand("RuleSet: Plain\n* status = #final\n\nProfile: P\n* <caret>insert Plain(x)\n")!!
        assertEquals("Plain has no parameters, so SUSHI cannot insert it with arguments.", expansion.problem)
        assertEquals(listOf("* status = #final"), expansion.rules)
    }

    fun testNoArgumentsForAParameterizedRuleSet() {
        val expansion = expand("RuleSet: RS(a, b)\n* {a} = {b}\n\nProfile: P\n* <caret>insert RS\n")!!
        assertEquals("RS expects 2 arguments (a, b), so SUSHI cannot insert it without.", expansion.problem)
        assertEquals(listOf("* {a} = {b}"), expansion.rules)
    }

    fun testWrongNumberOfArguments() {
        val expansion = expand("RuleSet: RS(a, b)\n* {a} = {b}\n\nProfile: P\n* <caret>insert RS(x)\n")!!
        assertEquals("RS expects 2 arguments (a, b), not 1.", expansion.problem)
        assertEquals(listOf("* {a} = {b}"), expansion.rules)
    }

    fun testUnknownRuleSet() {
        assertNull(expand("Profile: P\n* <caret>insert Missing(x)\n"))
    }

    fun testRuleSetOfAFileThatIsNotIndexed() {
        val text = "RuleSet: RS(p)\n* {p} = 1\n\nProfile: P\n* insert RS(status)\n"
        val file = PsiFileFactory.getInstance(project).createFileFromText("preview.fsh", FshLanguage, text)
        val insert = PsiTreeUtil.findChildrenOfType(file, FshInsertRule::class.java).single()
        assertEquals(listOf("* status = 1"), FshInsertExpansion.of(insert)?.rules)
    }

    fun testSubstitution() {
        val parameters = listOf("v", "value")
        val values = listOf("x]], y", "other")
        fun substitute(rule: String) = FshInsertExpansion.substitute(rule, parameters, values)

        // Anywhere in a rule, with optional spaces; other braces are kept
        assertEquals("* code = \"x]], y other {w} {}\"", substitute("* code = \"{v} { value } {w} {}\""))
        // Not in an insert rule: no escaping, and the brackets are kept
        assertEquals("* code = \"[[x]], y]]\"", substitute("* code = \"[[{v}]]\""))
        // In an insert rule: a bracketed argument escapes its `]],` and `]])`, a plain argument does not
        assertEquals("* insert Inner([[x]]\\, y]], x]], y)", substitute("* insert Inner([[{v}]], {v})"))
        assertEquals("* insert Inner([[a x]]\\, y]])", substitute("* insert Inner([[a {v}]])"))
        assertEquals("* item insert Inner([[x]]\\, y]])", substitute("* item insert Inner([[{v}]])"))
    }

    private fun expand(text: String): FshInsertExpansion? {
        myFixture.configureByText("test.fsh", text.trimIndent() + "\n")
        val insert = myFixture.file.findElementAt(myFixture.caretOffset)?.parentOfType<FshInsertRule>(withSelf = true)
        assertNotNull("No insert rule at the caret", insert)
        return FshInsertExpansion.of(insert!!)
    }
}
