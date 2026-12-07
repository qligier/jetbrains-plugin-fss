/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathSortArgument
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement

/**
 * Base class of `sort_argument` (fhirpath.bnf): [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathSortKey]. The
 * direction is the node's own `IDENTIFIER` (the key is an expression node before it).
 */
abstract class FhirPathSortKeyMixin(
    node: ASTNode,
) : ASTWrapperPsiElement(node),
    FhirPathSortArgument {
    override fun getDirectionElement(): PsiElement? = node.findChildByType(FhirPathTypes.IDENTIFIER)?.psi

    override fun isDescending(): Boolean = getDirectionElement()?.let { FhirPathText.text(it) } == "desc"
}
