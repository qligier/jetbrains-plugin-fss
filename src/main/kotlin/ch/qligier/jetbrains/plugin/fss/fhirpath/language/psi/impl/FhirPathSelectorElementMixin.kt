/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathElementSelector
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement

/** Base class of `element_selector` (fhirpath.bnf): [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathSelectorElement]. */
abstract class FhirPathSelectorElementMixin(
    node: ASTNode,
) : ASTWrapperPsiElement(node),
    FhirPathElementSelector {
    override fun getNameElement(): PsiElement? = node.findChildByType(FhirPathInvocationMixin.IDENTIFIERS)?.psi

    override fun getElementName(): String? = getNameElement()?.let { FhirPathText.identifier(FhirPathText.text(it)) }
}
