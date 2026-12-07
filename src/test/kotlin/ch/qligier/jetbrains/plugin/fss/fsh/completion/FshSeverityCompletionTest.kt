/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.completion

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class FshSeverityCompletionTest : BasePlatformTestCase() {
    fun testBothCodesInTheMetadata() {
        assertVariants("Invariant: inv-1\nSeverity: <caret>\n", "#error", "#warning")
        assertVariants("Invariant: inv-1\nSeverity: #<caret>\n", "#error", "#warning")
    }

    fun testBothCodesInTheRule() {
        assertVariants("Invariant: inv-1\n* severity = <caret>\n", "#error", "#warning")
        assertVariants("Invariant: inv-1\n* severity = #<caret>\n", "#error", "#warning")
    }

    fun testWithoutSpaceAfterTheColon() {
        assertVariants("Invariant: inv-1\nSeverity:<caret>\n", "#error", "#warning")
    }

    fun testAtTheEndOfTheFile() {
        assertVariants("Invariant: inv-1\nSeverity: <caret>", "#error", "#warning")
    }

    fun testAmongOtherMetadata() {
        assertVariants(
            "Invariant: inv-1\nDescription: \"Some text\"\nSeverity: <caret>\nExpression: \"name.exists()\"\n",
            "#error",
            "#warning",
        )
    }

    fun testCompletesTheCodeWithItsHash() {
        assertCompletes("Invariant: inv-1\nSeverity: #e<caret>\n", "Invariant: inv-1\nSeverity: #error\n")
        assertCompletes("Invariant: inv-1\n* severity = #w<caret>\n", "Invariant: inv-1\n* severity = #warning\n")
    }

    fun testAddsTheMissingHash() {
        assertCompletes("Invariant: inv-1\nSeverity: err<caret>\n", "Invariant: inv-1\nSeverity: #error\n")
        assertCompletes("Invariant: inv-1\n* severity = warn<caret>\n", "Invariant: inv-1\n* severity = #warning\n")
    }

    fun testReplacesTheRestOfTheCode() {
        // Tab replaces what follows the caret
        myFixture.configureByText("test.fsh", "Invariant: inv-1\nSeverity: #<caret>wrong\n")
        val items = myFixture.completeBasic()
        assertNotNull("No lookup was shown", items)
        myFixture.lookup.currentItem = items!!.single { it.lookupString == "#warning" }
        myFixture.finishLookup('\t')
        myFixture.checkResult("Invariant: inv-1\nSeverity: #warning\n")
    }

    fun testNotOutsideInvariants() {
        assertNoSeverity("Profile: P\nSeverity: <caret>\n")
        assertNoSeverity("Instance: I\n* severity = <caret>\n")
        assertNoSeverity("RuleSet: R\n* severity = <caret>\n")
    }

    fun testNotInOtherPlacesOfAnInvariant() {
        assertNoSeverity("Invariant: inv-1\nDescription: <caret>\n")
        assertNoSeverity("Invariant: inv-1\n* requirements = <caret>\n")
        assertNoSeverity("Invariant: inv-1\nSeverity: \"<caret>\"\n")
        assertNoSeverity("Invariant: inv-1\nSeverity: #error // <caret>\n")
        assertNoSeverity("Invariant: inv-1\nSeverity: \$sys#<caret>\n")
    }

    private fun assertVariants(
        text: String,
        vararg expected: String,
    ) {
        myFixture.configureByText("test.fsh", text)
        myFixture.completeBasic()
        val variants = myFixture.lookupElementStrings
        assertNotNull("No lookup was shown", variants)
        assertSameElements(variants!!.filter { it.startsWith("#") }, *expected)
    }

    private fun assertCompletes(
        text: String,
        expected: String,
    ) {
        myFixture.configureByText("test.fsh", text)
        val items = myFixture.completeBasic()
        // A single variant is inserted without showing the lookup
        if (items != null) fail("Expected a single variant, got ${myFixture.lookupElementStrings}")
        myFixture.checkResult(expected)
    }

    private fun assertNoSeverity(text: String) {
        myFixture.configureByText("test.fsh", text)
        myFixture.completeBasic()
        val variants = myFixture.lookupElementStrings.orEmpty()
        assertFalse("Unexpected severity in $variants", variants.any { it == "#error" || it == "#warning" })
    }
}
