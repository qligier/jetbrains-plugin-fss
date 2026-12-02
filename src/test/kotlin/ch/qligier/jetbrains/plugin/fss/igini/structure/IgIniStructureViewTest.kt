/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.igini.structure

import ch.qligier.jetbrains.plugin.fss.igini.language.psi.IniProperty
import ch.qligier.jetbrains.plugin.fss.igini.language.psi.IniSection
import com.intellij.ide.structureView.StructureViewTreeElement
import com.intellij.openapi.util.Disposer
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class IgIniStructureViewTest : BasePlatformTestCase() {
    private val text =
        """
        ; A comment
        outside = yes
        [IG]
        ig = fsh-generated/resources/ImplementationGuide-example.json
        ; Another comment
        template = hl7.fhir.template#current
        [empty]
        """.trimIndent() + "\n"

    fun testTreeListsSectionsAndPropertiesInFileOrder() {
        myFixture.configureByText("ig.ini", text)
        myFixture.testStructureView { component ->
            PlatformTestUtil.expandAll(component.tree)
            PlatformTestUtil.assertTreeEqual(
                component.tree,
                """
                -ig.ini
                 outside
                 -[IG]
                  ig
                  template
                 [empty]
                """.trimIndent() + "\n",
            )
        }
    }

    fun testPresentation() {
        myFixture.configureByText("ig.ini", text)
        withModel { model ->
            val (outside, ig, empty) = model.root.children.map { it as StructureViewTreeElement }
            assertInstanceOf(outside.value, IniProperty::class.java)
            assertEquals("outside", outside.presentation.presentableText)
            assertEquals("yes", outside.presentation.locationString)
            assertTrue(model.isAlwaysLeaf(outside))

            assertInstanceOf(ig.value, IniSection::class.java)
            assertEquals("[IG]", ig.presentation.presentableText)
            assertNull(ig.presentation.locationString)
            assertFalse(model.isAlwaysLeaf(ig))

            val (igKey, template) = ig.children.map { it.presentation }
            assertEquals("ig", igKey.presentableText)
            assertEquals("fsh-generated/resources/ImplementationGuide-example.json", igKey.locationString)
            assertEquals("template", template.presentableText)
            assertEquals("hl7.fhir.template#current", template.locationString)

            assertEquals("[empty]", empty.presentation.presentableText)
            assertEmpty(empty.children)
        }
    }

    fun testCurrentElementFollowsTheCaret() {
        myFixture.configureByText("ig.ini", text.replace("template = hl7", "template = <caret>hl7"))
        withModel { model ->
            val element = model.currentEditorElement
            assertInstanceOf(element, IniProperty::class.java)
            assertEquals("template", (element as IniProperty).keyName)
        }

        myFixture.configureByText("ig.ini", text.replace("[empty]", "[em<caret>pty]"))
        withModel { model ->
            val element = model.currentEditorElement
            assertInstanceOf(element, IniSection::class.java)
            assertEquals("[empty]", (element as IniSection).sectionName)
        }
    }

    private fun withModel(block: (IgIniStructureViewModel) -> Unit) {
        val model = IgIniStructureViewModel(myFixture.file, myFixture.editor)
        try {
            block(model)
        } finally {
            Disposer.dispose(model)
        }
    }
}
