/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.inspections

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class FshInstanceUsageInspectionTest : BasePlatformTestCase() {
    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(FshInstanceUsageInspection())
    }

    fun testValidUsages() {
        checkHighlighting(
            """
            Instance: I1
            Usage: #example

            Instance: I2
            Usage: #definition

            Instance: I3
            Usage: #inline

            Instance: I4
            Usage: #"example"
            """,
        )
    }

    fun testInvalidUsages() {
        checkHighlighting(
            """
            Alias: ${'$'}sys = http://example.org/usage

            Instance: I1
            Usage: <error descr="$INVALID">#Example</error>

            Instance: I2
            Usage: <error descr="$INVALID">definition</error>

            Instance: I3
            Usage: <error descr="$INVALID">"inline"</error>

            Instance: I4
            Usage: <error descr="$INVALID">#sample</error>

            Instance: I5
            Usage: <error descr="$INVALID">${'$'}sys#example</error>

            Instance: I6
            Usage: <error descr="$INVALID">#example "Example"</error>
            """,
        )
    }

    fun testSecondValue() {
        checkHighlighting(
            """
            Instance: I1
            Usage: #example , <error descr="$SINGLE">#inline</error>

            Instance: I2
            Usage: <error descr="$INVALID">#example,</error> <error descr="$SINGLE">#inline</error>
            """,
        )
    }

    fun testNotOutsideInstances() {
        checkHighlighting(
            """
            Profile: P
            Parent: Patient
            Usage: #sample

            Invariant: inv-1
            Usage: #sample

            Instance: I
            InstanceOf: Patient
            * usage = #sample
            """,
        )
    }

    fun testNotTheSeverity() {
        // Each property has its own inspection
        checkHighlighting("Invariant: inv-1\nSeverity: #fatal\n")
    }

    fun testReplaceWithTheIntendedCode() {
        doFixTest("Instance: I\nUsage: #Inl<caret>ine\n", "Replace with '#inline'", "Instance: I\nUsage: #inline\n")
        doFixTest("Instance: I\nUsage: defin<caret>ition\n", "Replace with '#definition'", "Instance: I\nUsage: #definition\n")
        doFixTest(
            "Instance: I\nUsage: #exa<caret>mple \"Example\" // a comment\nInstanceOf: Patient\n",
            "Replace with '#example'",
            "Instance: I\nUsage: #example // a comment\nInstanceOf: Patient\n",
        )
    }

    fun testOnlyTheIntendedCodeIsOffered() {
        myFixture.configureByText("test.fsh", "Instance: I\nUsage: #Inl<caret>ine\n")
        assertEquals(listOf("Replace with '#inline'"), replaceFixes())
    }

    fun testEveryCodeWhenNoneIsIntended() {
        myFixture.configureByText("test.fsh", "Instance: I\nUsage: #sam<caret>ple\n")
        assertSameElements(replaceFixes(), "Replace with '#example'", "Replace with '#definition'", "Replace with '#inline'")
        doFixTest("Instance: I\nUsage: #sam<caret>ple\n", "Replace with '#inline'", "Instance: I\nUsage: #inline\n")
    }

    private fun checkHighlighting(text: String) {
        myFixture.configureByText("test.fsh", text.trimIndent() + "\n")
        myFixture.checkHighlighting()
    }

    private fun replaceFixes(): List<String> = myFixture.availableIntentions.map { it.text }.filter { it.startsWith("Replace with") }

    private fun doFixTest(
        before: String,
        fixName: String,
        after: String,
    ) {
        myFixture.configureByText("test.fsh", before)
        val fix = myFixture.findSingleIntention(fixName)
        myFixture.checkPreviewAndLaunchAction(fix)
        myFixture.checkResult(after)
    }

    private companion object {
        const val INVALID = "The usage must be '#example', '#definition' or '#inline'"
        const val SINGLE = "An instance has a single usage"
    }
}
