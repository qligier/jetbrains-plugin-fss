/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.hints

import com.intellij.codeInsight.hints.InlayGroup
import com.intellij.codeInsight.hints.declarative.InlayHintsProviderExtensionBean
import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.testFramework.utils.inlays.declarative.DeclarativeInlayHintsProviderTestCase

/**
 * Parameter name hints before the arguments of insert rules.
 */
class FshInsertParameterHintsProviderTest : DeclarativeInlayHintsProviderTestCase() {
    fun testHintsBeforeArguments() {
        doTest(
            """
            RuleSet: bundleEntry(type, id)
            * fullUrl = "http://fhir.ch-idmp.smc.admin.ch/{type}/{id}"
            * resource = {id}

            Instance: MyBundle
            InstanceOf: Bundle
            * entry[+] insert bundleEntry(/*<# type = #>*/Ingredient, /*<# id = #>*/Histidinum)
            """,
        )
    }

    fun testArgumentsWithoutHints() {
        doTest(
            """
            RuleSet: RS(a, b)
            * {a} = {b}

            RuleSet: Plain
            * status = #final

            Profile: P
            // The argument is the parameter name, and the third argument has no parameter
            * insert RS(a, /*<# b = #>*/x, extra)
            // An empty argument, and a bracketed one
            * insert RS(, /*<# b = #>*/[[y, z]])
            // A RuleSet without parameters, and one that does not exist
            * insert Plain(x)
            * insert Missing(x)
            """,
        )
    }

    fun testRuleSetOfAnotherFile() {
        myFixture.addFileToProject("rulesets.fsh", "RuleSet: RS(path, value)\n* {path} = {value}\n")
        doTest(
            """
            Profile: P
            * insert RS(
                /*<# path = #>*/status,
                /*<# value = #>*/#final
              )
            """,
        )
    }

    fun testRegisteredUnderParameterNames() {
        val bean =
            ExtensionPointName
                .create<InlayHintsProviderExtensionBean>("com.intellij.codeInsight.declarativeInlayProvider")
                .extensionList
                .single { it.providerId == "fsh.insert.parameters" }
        assertEquals("FSH", bean.language)
        assertEquals(InlayGroup.PARAMETERS_GROUP, bean.requiredGroup())
        assertEquals("RuleSet parameters in insert rules", bean.getProviderName())
        assertTrue(bean.getDescription()!!.isNotBlank())
    }

    private fun doTest(text: String) = doTestProvider("test.fsh", text.trimIndent() + "\n", FshInsertParameterHintsProvider())
}
