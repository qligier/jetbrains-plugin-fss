/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.igini.structure

import ch.qligier.jetbrains.plugin.fss.igini.language.psi.IniProperty
import ch.qligier.jetbrains.plugin.fss.igini.language.psi.IniSection
import com.intellij.ide.structureView.StructureViewModel
import com.intellij.ide.structureView.StructureViewModelBase
import com.intellij.ide.structureView.StructureViewTreeElement
import com.intellij.ide.util.treeView.smartTree.Sorter
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiFile

/**
 * The Structure View model of the ig.ini file. The suitable classes let the view follow the caret to the enclosing
 * property or section.
 *
 * @author Quentin Ligier
 **/
class IgIniStructureViewModel(
    psiFile: PsiFile,
    editor: Editor?,
) : StructureViewModelBase(psiFile, editor, IgIniStructureViewElement(psiFile)),
    StructureViewModel.ElementInfoProvider {
    init {
        withSorters(Sorter.ALPHA_SORTER)
        withSuitableClasses(IniProperty::class.java, IniSection::class.java)
    }

    override fun isAlwaysShowsPlus(element: StructureViewTreeElement): Boolean = false

    override fun isAlwaysLeaf(element: StructureViewTreeElement): Boolean = element.value is IniProperty
}
