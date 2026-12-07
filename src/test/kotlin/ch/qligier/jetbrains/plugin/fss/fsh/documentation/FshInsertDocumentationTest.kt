/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.documentation

import com.intellij.openapi.util.text.StringUtil
import com.intellij.platform.backend.documentation.DocumentationTargetProvider
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * The documentation of insert rules: where it is offered, and what it shows.
 */
class FshInsertDocumentationTest : BasePlatformTestCase() {
    private val text =
        """
        RuleSet: bundleEntry(type, id)
        * fullUrl = "http://fhir.ch-idmp.smc.admin.ch/{type}/{id}"
        * resource = {id}

        Instance: MyBundle
        InstanceOf: Bundle
        * entry[+] insert bundleEntry(Ingredient, Histidinum)
        * entry[+] insert Missing(x)
        """.trimIndent() + "\n"

    override fun setUp() {
        super.setUp()
        myFixture.configureByText("test.fsh", text)
    }

    fun testTheProviderIsRegistered() {
        assertTrue(DocumentationTargetProvider.EP_NAME.extensionList.any { it is FshInsertDocumentationTargetProvider })
    }

    fun testOfferedFromTheInsertKeywordToTheLastArgument() {
        assertNotNull(target(text.indexOf("insert bundleEntry")))
        assertNotNull(target(text.indexOf("bundleEntry(Ingredient")))
        assertNotNull(target(text.indexOf("Histidinum")))
        assertNotNull(target(text.indexOf(")", text.indexOf("Histidinum"))))
        // Not on the path, nor on a RuleSet that cannot be found
        assertNull(target(text.indexOf("entry[+]")))
        assertNull(target(text.indexOf("Missing")))
    }

    fun testDocumentation() {
        val target = target(text.indexOf("Histidinum"))!!
        val html = target.render()!!
        // The highlighted code may use non-breaking spaces
        val shown = StringUtil.unescapeXmlEntities(StringUtil.removeHtmlTags(html)).replace(' ', ' ')
        assertShows(html, shown, "RuleSet: bundleEntry(type, id)")
        assertShows(html, shown, "Inserted at entry[+].")
        assertShows(html, shown, "* fullUrl = \"http://fhir.ch-idmp.smc.admin.ch/Ingredient/Histidinum\"")
        assertShows(html, shown, "* resource = Histidinum")
        assertTrue(html, Regex("""Declared in:\s*test\.fsh""").containsMatchIn(shown))
        assertNotNull(target.computePresentation())
    }

    private fun assertShows(
        html: String,
        shown: String,
        expected: String,
    ) = assertTrue("'$expected' is not in:\n$shown\n\nHTML: $html", shown.contains(expected))

    private fun target(offset: Int): FshInsertDocumentationTarget? =
        FshInsertDocumentationTargetProvider()
            .documentationTargets(myFixture.file, offset)
            .singleOrNull() as FshInsertDocumentationTarget?
}
