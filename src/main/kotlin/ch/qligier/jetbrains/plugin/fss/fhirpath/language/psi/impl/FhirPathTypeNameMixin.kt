/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypeSpecifier
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement

/** Base class of `type_specifier` (fhirpath.bnf): [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypeName]. */
abstract class FhirPathTypeNameMixin(
    node: ASTNode,
) : ASTWrapperPsiElement(node),
    FhirPathTypeSpecifier {
    override fun getSegmentElements(): List<PsiElement> = node.getChildren(FhirPathInvocationMixin.IDENTIFIERS).map { it.psi }

    override fun getSegments(): List<String> = getSegmentElements().map { FhirPathText.identifier(FhirPathText.text(it)) }
}
