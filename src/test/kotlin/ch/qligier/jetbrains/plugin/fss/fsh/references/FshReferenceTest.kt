/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.references

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshNamedElement
import com.intellij.psi.PsiPolyVariantReference
import com.intellij.psi.PsiReference
import com.intellij.psi.impl.source.PsiFileImpl
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class FshReferenceTest : BasePlatformTestCase() {
    override fun setUp() {
        super.setUp()
        myFixture.addFileToProject("definitions.fsh", DEFINITIONS)
    }

    fun testResolvesThroughTheStubIndexWithoutParsingTheTargetFile() {
        assertResolves("Profile: P\nParent: My<caret>Patient\n", FshEntityKind.PROFILE, "MyPatient")
        val definitions = myFixture.findFileInTempDir("definitions.fsh").let { psiManager.findFile(it) }
        assertFalse((definitions as PsiFileImpl).isContentsLoaded)
    }

    fun testCtrlClickTarget() {
        myFixture.configureByText("uses.fsh", "Instance: I\nInstanceOf: My<caret>Patient\n")
        val target = myFixture.elementAtCaret as FshNamedElement
        assertEquals("MyPatient", target.name)
    }

    fun testDefinitionInTheSameFile() {
        assertResolves("Profile: Base\n\nProfile: Derived\nParent: Ba<caret>se\n", FshEntityKind.PROFILE, "Base")
    }

    fun testParentAndInstanceOf() {
        assertResolves("Extension: E\nParent: My<caret>Extension\n", FshEntityKind.EXTENSION, "MyExtension")
        assertResolves("Instance: I\nInstanceOf: My<caret>Patient\n", FshEntityKind.PROFILE, "MyPatient")
        assertResolves("Mapping: M\nSource: My<caret>Logical\n", FshEntityKind.LOGICAL, "MyLogical")
    }

    fun testById() {
        assertResolves("Instance: I\nInstanceOf: my-<caret>patient\n", FshEntityKind.PROFILE, "MyPatient")
        assertResolves("Profile: P\n* code from my-<caret>vs\n", FshEntityKind.VALUE_SET, "MyValueSet")
    }

    fun testOnlyTheKindsOfTheContext() {
        assertResolves("Profile: P\n* code from My<caret>ValueSet (required)\n", FshEntityKind.VALUE_SET, "MyValueSet")
        // An Instance is not a value set
        assertUnresolved("Profile: P\n* code from Patient<caret>Example\n")
        // The first kind with a match wins: a canonical prefers the ValueSet, a name value is an Instance
        assertResolves("Instance: I\nInstanceOf: MyPatient\n* url = Canonical(Sha<caret>red)\n", FshEntityKind.VALUE_SET, "Shared")
        assertResolves("Instance: I\nInstanceOf: MyPatient\n* contained[0] = Sha<caret>red\n", FshEntityKind.INSTANCE, "Shared")
    }

    fun testValueSetComponents() {
        assertResolves("ValueSet: VS\n* include codes from valueset My<caret>ValueSet\n", FshEntityKind.VALUE_SET, "MyValueSet")
        assertResolves("ValueSet: VS\n* include codes from system My<caret>CodeSystem\n", FshEntityKind.CODE_SYSTEM, "MyCodeSystem")
        assertResolves("ValueSet: VS\n* include My<caret>CodeSystem#a\n", FshEntityKind.CODE_SYSTEM, "MyCodeSystem")
        assertResolves("ValueSet: VS\n* \$s<caret>ct#123 \"Display\"\n", FshEntityKind.ALIAS, "\$sct")
    }

    fun testObeysAndInsert() {
        assertResolves("Profile: P\n* obeys inv<caret>-1\n", FshEntityKind.INVARIANT, "inv-1")
        assertResolves("Profile: P\n* insert My<caret>RuleSet\n", FshEntityKind.RULE_SET, "MyRuleSet")
        assertResolves("Profile: P\n* insert MyParam<caret>RuleSet(code)\n", FshEntityKind.RULE_SET, "MyParamRuleSet")
    }

    fun testTypes() {
        assertResolves("Profile: P\n* subject only Reference(My<caret>Patient)\n", FshEntityKind.PROFILE, "MyPatient")
        assertResolves("Logical: L\n* item 0..1 My<caret>Logical \"Item\"\n", FshEntityKind.LOGICAL, "MyLogical")
        assertResolves("Profile: P\n* extension only My<caret>Extension\n", FshEntityKind.EXTENSION, "MyExtension")
    }

    fun testValues() {
        val instance = "Instance: I\nInstanceOf: MyPatient\n"
        assertResolves("$instance* link.other = Reference(Patient<caret>Example)\n", FshEntityKind.INSTANCE, "PatientExample")
        assertResolves("$instance* code = \$s<caret>ct#123\n", FshEntityKind.ALIAS, "\$sct")
        assertResolves("$instance* code = My<caret>CodeSystem|1.0#a\n", FshEntityKind.CODE_SYSTEM, "MyCodeSystem")
        val reference = referenceAtCaret("$instance* url = Canonical(My<caret>ValueSet|1.0.0)\n")
        assertEquals("MyValueSet", reference!!.canonicalText)
        assertResolved(reference, FshEntityKind.VALUE_SET, "MyValueSet")
    }

    fun testExtensions() {
        assertResolves("Profile: P\n* extension contains My<caret>Extension 0..1\n", FshEntityKind.EXTENSION, "MyExtension")
        assertResolves("Profile: P\n* extension contains My<caret>Extension named ext 0..1\n", FshEntityKind.EXTENSION, "MyExtension")
        assertResolves("Profile: P\n* extension[My<caret>Extension].valueString = \"x\"\n", FshEntityKind.EXTENSION, "MyExtension")
        assertResolves("Profile: P\n* extension[\$ext-al<caret>ias].valueString = \"x\"\n", FshEntityKind.ALIAS, "\$ext-alias")
        val context = referenceAtCaret("Extension: E\nContext: My<caret>Extension, Patient\n")
        assertEquals("MyExtension", context!!.canonicalText)
        assertResolved(context, FshEntityKind.EXTENSION, "MyExtension")
        // A slice name after `named`, and slices of other elements, are not extensions
        assertNull(referenceAtCaret("Profile: P\n* extension contains MyExtension named My<caret>Extension 0..1\n"))
        assertNull(referenceAtCaret("Profile: P\n* component contains My<caret>Extension 0..1\n"))
        assertNull(referenceAtCaret("Profile: P\n* identifier[My<caret>Extension].value = \"x\"\n"))
    }

    fun testUnresolvedNamesAreSoft() {
        val reference = referenceAtCaret("Profile: P\nParent: Pat<caret>ient\n")
        assertNotNull(reference)
        assertTrue(reference!!.isSoft)
        assertNull(reference.resolve())
    }

    fun testNoReferencesOnDeclaredValues() {
        assertNull(referenceAtCaret("Profile: P\nId: my-<caret>patient\n"))
        assertNull(referenceAtCaret("Profile: My<caret>Patient\n"))
        assertNull(referenceAtCaret("Alias: \$x = http://example.org/My<caret>Patient\n"))
    }

    private fun referenceAtCaret(text: String): PsiReference? {
        myFixture.configureByText("uses.fsh", text)
        return myFixture.file.findReferenceAt(myFixture.caretOffset)
    }

    private fun assertResolves(
        text: String,
        kind: FshEntityKind,
        name: String,
    ) {
        val reference = referenceAtCaret(text)
        assertNotNull("No reference at the caret in: $text", reference)
        assertResolved(reference!!, kind, name)
    }

    private fun assertResolved(
        reference: PsiReference,
        kind: FshEntityKind,
        name: String,
    ) {
        val targets = (reference as PsiPolyVariantReference).multiResolve(false).map { it.element as FshNamedElement }
        assertEquals("Targets of $reference", listOf(kind to name), targets.map { it.getEntityKind() to it.name })
    }

    private fun assertUnresolved(text: String) {
        val reference = referenceAtCaret(text)
        assertNotNull("No reference at the caret in: $text", reference)
        assertEmpty((reference as PsiPolyVariantReference).multiResolve(false))
    }

    companion object {
        private val DEFINITIONS =
            """
            Alias: ${'$'}sct = http://snomed.info/sct
            Alias: ${'$'}ext-alias = http://example.org/StructureDefinition/my-extension

            Profile: MyPatient
            Parent: Patient
            Id: my-patient

            Extension: MyExtension
            Id: my-extension

            Logical: MyLogical

            Instance: PatientExample
            InstanceOf: MyPatient

            Invariant: inv-1
            Description: "Invariant"
            Severity: #error

            ValueSet: MyValueSet
            Id: my-vs

            CodeSystem: MyCodeSystem
            * #a "A"

            RuleSet: MyRuleSet
            * status MS

            RuleSet: MyParamRuleSet(path)
            * {path} MS

            ValueSet: Shared

            Instance: Shared
            InstanceOf: MyPatient
            """.trimIndent() + "\n"
    }
}
