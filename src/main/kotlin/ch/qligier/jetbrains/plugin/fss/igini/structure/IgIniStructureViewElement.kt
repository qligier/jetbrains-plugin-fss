/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.igini.structure

import ch.qligier.jetbrains.plugin.fss.igini.language.psi.IniFile
import ch.qligier.jetbrains.plugin.fss.igini.language.psi.IniProperty
import ch.qligier.jetbrains.plugin.fss.igini.language.psi.IniSection
import com.intellij.icons.AllIcons
import com.intellij.ide.projectView.PresentationData
import com.intellij.ide.structureView.StructureViewTreeElement
import com.intellij.ide.util.treeView.smartTree.SortableTreeElement
import com.intellij.ide.util.treeView.smartTree.TreeElement
import com.intellij.navigation.ItemPresentation
import com.intellij.psi.NavigatablePsiElement
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil

/**
 * An element of the ig.ini Structure View tree: the file, a section or a property.
 *
 * The file lists its top-level properties and its sections, in the file order; a section lists its properties. A
 * property shows its key, followed by its value.
 *
 * @author Quentin Ligier
 **/
class IgIniStructureViewElement(
    private val element: NavigatablePsiElement,
) : StructureViewTreeElement,
    SortableTreeElement {
    override fun getValue(): Any = element

    override fun getPresentation(): ItemPresentation =
        when (element) {
            is IniSection -> {
                PresentationData(element.sectionName ?: "?", null, AllIcons.Json.Object, null)
            }

            is IniProperty -> {
                PresentationData(element.keyName ?: "?", element.value.text.trim(), AllIcons.Nodes.Property, null)
            }

            else -> {
                element.presentation ?: PresentationData()
            }
        }

    override fun getChildren(): Array<out TreeElement> {
        val children: List<PsiElement> =
            when (element) {
                is IniFile -> PsiTreeUtil.getChildrenOfAnyType(element, IniProperty::class.java, IniSection::class.java)
                is IniSection -> element.properties
                else -> emptyList()
            }
        return children
            .filterIsInstance<NavigatablePsiElement>()
            .map { IgIniStructureViewElement(it) }
            .toTypedArray()
    }

    override fun getAlphaSortKey(): String =
        when (element) {
            is IniSection -> element.sectionName
            is IniProperty -> element.keyName
            else -> element.name
        } ?: ""

    override fun navigate(requestFocus: Boolean) = element.navigate(requestFocus)

    override fun canNavigate(): Boolean = element.canNavigate()

    override fun canNavigateToSource(): Boolean = element.canNavigateToSource()
}
