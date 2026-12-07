/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.completion

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class FshUsageCompletionTest : BasePlatformTestCase() {
    fun testAllUsages() {
        assertVariants("Instance: I\nUsage: <caret>\n", "#example", "#definition", "#inline")
        assertVariants("Instance: I\nUsage: #<caret>\n", "#example", "#definition", "#inline")
        assertVariants("Instance: I\nUsage:<caret>\n", "#example", "#definition", "#inline")
        assertVariants("Instance: I\nUsage: <caret>", "#example", "#definition", "#inline")
    }

    fun testAmongMetadataAndRules() {
        assertVariants(
            "Instance: I\nInstanceOf: Patient\nUsage: <caret>\nTitle: \"Some title\"\n* name.family = \"Doe\"\n",
            "#example",
            "#definition",
            "#inline",
        )
    }

    fun testCompletesTheCode() {
        assertCompletes("Instance: I\nUsage: #d<caret>\n", "Instance: I\nUsage: #definition\n")
        assertCompletes("Instance: I\nUsage: inl<caret>\n", "Instance: I\nUsage: #inline\n")
    }

    fun testOnlyTheUsages() {
        myFixture.configureByText("test.fsh", "Instance: I\nUsage: <caret>\n")
        myFixture.completeBasic()
        assertDoesntContain(myFixture.lookupElementStrings.orEmpty(), "#error", "#warning")
    }

    fun testNotOutsideTheUsageOfInstances() {
        assertNoUsage("Profile: P\nUsage: <caret>\n")
        assertNoUsage("Invariant: inv-1\nUsage: <caret>\n")
        // An Instance rule sets the resource, not the usage
        assertNoUsage("Instance: I\n* usage = <caret>\n")
        assertNoUsage("Instance: I\nTitle: <caret>\n")
        assertNoUsage("Instance: I\nUsage: \"<caret>\"\n")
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

    private fun assertNoUsage(text: String) {
        myFixture.configureByText("test.fsh", text)
        myFixture.completeBasic()
        assertDoesntContain(myFixture.lookupElementStrings.orEmpty(), "#example", "#definition", "#inline")
    }
}
