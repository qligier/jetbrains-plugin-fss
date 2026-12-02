/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.igini.structure

import com.intellij.ide.structureView.StructureViewBuilder
import com.intellij.ide.structureView.StructureViewModel
import com.intellij.ide.structureView.TreeBasedStructureViewBuilder
import com.intellij.lang.PsiStructureViewFactory
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiFile

/**
 * Factory for creating a structure view for the ig.ini file.
 * This fills the "Structure" tool window (and the File Structure popup) with the sections of the file and their
 * properties.
 *
 * @see [Structure View](https://plugins.jetbrains.com/docs/intellij/structure-view.html)
 * @see [Structure View Factory](https://plugins.jetbrains.com/docs/intellij/structure-view-factory.html)
 */
internal class IgIniStructureViewFactory : PsiStructureViewFactory {
    override fun getStructureViewBuilder(psiFile: PsiFile): StructureViewBuilder =
        object : TreeBasedStructureViewBuilder() {
            override fun createStructureViewModel(editor: Editor?): StructureViewModel = IgIniStructureViewModel(psiFile, editor)
        }
}
