/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.inspections

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class FshInvariantSeverityInspectionTest : BasePlatformTestCase() {
    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(FshInvariantSeverityInspection())
    }

    fun testValidSeverities() {
        checkHighlighting(
            """
            Invariant: inv-1
            Severity: #error

            Invariant: inv-2
            Severity: #warning

            Invariant: inv-3
            Severity: #"error"

            Invariant: inv-4
            * severity = #warning
            """,
        )
    }

    fun testInvalidMetadata() {
        checkHighlighting(
            """
            Alias: ${'$'}sys = http://hl7.org/fhir/constraint-severity

            Invariant: inv-1
            Severity: <error descr="$INVALID">#Error</error>

            Invariant: inv-2
            Severity: <error descr="$INVALID">#fatal</error>

            Invariant: inv-3
            Severity: <error descr="$INVALID">error</error>

            Invariant: inv-4
            Severity: <error descr="$INVALID">"warning"</error>

            Invariant: inv-5
            Severity: <error descr="$INVALID">${'$'}sys#error</error>

            Invariant: inv-6
            Severity: <error descr="$INVALID">#error "Error"</error>

            Invariant: inv-7
            Severity: <error descr="$INVALID">true</error>
            """,
        )
    }

    fun testInvalidRule() {
        checkHighlighting(
            """
            Invariant: inv-1
            Description: "Some text"
            * severity = <error descr="$INVALID">#information</error>
            * requirements = "Not a severity"
            """,
        )
    }

    fun testSecondValue() {
        checkHighlighting(
            """
            Invariant: inv-1
            Severity: #error , <error descr="$SINGLE">#warning</error>

            Invariant: inv-2
            Severity: <error descr="$INVALID">#fatal</error> <error descr="$SINGLE">#error</error>
            """,
        )
    }

    fun testGluedComma() {
        // As in SUSHI, a comma glued to a code is part of it: the code is `error,`
        checkHighlighting(
            """
            Invariant: inv-1
            Severity: <error descr="$INVALID">#error,</error> <error descr="$SINGLE">#warning</error>
            """,
        )
        doFixTest("Invariant: inv-1\nSeverity: #err<caret>or,\n", "Replace with '#error'", "Invariant: inv-1\nSeverity: #error\n")
    }

    fun testNotOutsideInvariants() {
        checkHighlighting(
            """
            Profile: P
            Parent: Patient
            Severity: #fatal
            * severity = #fatal

            Instance: I
            InstanceOf: P
            * severity = #fatal

            RuleSet: R
            * severity = #fatal
            """,
        )
    }

    fun testReplaceWithTheIntendedCode() {
        doFixTest("Invariant: inv-1\nSeverity: #Err<caret>or\n", "Replace with '#error'", "Invariant: inv-1\nSeverity: #error\n")
        doFixTest("Invariant: inv-1\nSeverity: warn<caret>ing\n", "Replace with '#warning'", "Invariant: inv-1\nSeverity: #warning\n")
        doFixTest(
            "Invariant: inv-1\n* severity = \"err<caret>or\"\n",
            "Replace with '#error'",
            "Invariant: inv-1\n* severity = #error\n",
        )
        doFixTest(
            "Invariant: inv-1\nSeverity: #er<caret>ror \"Error\" // a comment\nExpression: \"true\"\n",
            "Replace with '#error'",
            "Invariant: inv-1\nSeverity: #error // a comment\nExpression: \"true\"\n",
        )
    }

    fun testOnlyTheIntendedCodeIsOffered() {
        myFixture.configureByText("test.fsh", "Invariant: inv-1\nSeverity: #Err<caret>or\n")
        assertEquals(listOf("Replace with '#error'"), replaceFixes())
    }

    fun testBothCodesWhenNoneIsIntended() {
        myFixture.configureByText("test.fsh", "Invariant: inv-1\nSeverity: #fat<caret>al\n")
        assertSameElements(replaceFixes(), "Replace with '#error'", "Replace with '#warning'")
        doFixTest("Invariant: inv-1\nSeverity: #fat<caret>al\n", "Replace with '#warning'", "Invariant: inv-1\nSeverity: #warning\n")
    }

    fun testNoFixForASecondValue() {
        myFixture.configureByText("test.fsh", "Invariant: inv-1\nSeverity: #error , #war<caret>ning\n")
        assertEmpty(replaceFixes())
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
        const val INVALID = "The severity must be '#error' or '#warning'"
        const val SINGLE = "An invariant has a single severity"
    }
}
