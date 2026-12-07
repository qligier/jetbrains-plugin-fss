/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathExpr
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathInvocationExpr
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathSortArgument
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.tree.TokenSet

/** Base class of `invocation_expr` (fhirpath.bnf): [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathInvocation]. */
abstract class FhirPathInvocationMixin(
    node: ASTNode,
) : FhirPathExprImpl(node),
    FhirPathInvocationExpr {
    override fun getQualifier(): FhirPathExpr? = expr

    override fun getNameElement(): PsiElement? = node.findChildByType(NAME_TOKENS)?.psi

    override fun getInvokedName(): String? {
        val name = getNameElement() ?: return null
        val text = FhirPathText.text(name)
        return if (name.node.elementType == FhirPathTypes.SPECIAL_VARIABLE) text else FhirPathText.identifier(text)
    }

    override fun isSpecialVariable(): Boolean = node.findChildByType(FhirPathTypes.SPECIAL_VARIABLE) != null

    override fun isFunctionCall(): Boolean = argumentList != null

    override fun getArguments(): List<PsiElement> =
        argumentList?.children?.filter { it is FhirPathExpr || it is FhirPathSortArgument } ?: emptyList()

    internal companion object {
        /** Name tokens. Keywords used as names are remapped to IDENTIFIER (F4): the keywords here only cover a tree that is not. */
        val NAME_TOKENS: TokenSet =
            TokenSet.create(
                FhirPathTypes.IDENTIFIER,
                FhirPathTypes.DELIMITED_IDENTIFIER,
                FhirPathTypes.SPECIAL_VARIABLE,
                FhirPathTypes.KW_IS,
                FhirPathTypes.KW_AS,
                FhirPathTypes.KW_IN,
                FhirPathTypes.KW_CONTAINS,
            )

        /** The tokens of a name that is not an invocation's (a type segment, a selector element). */
        val IDENTIFIERS: TokenSet = TokenSet.andNot(NAME_TOKENS, TokenSet.create(FhirPathTypes.SPECIAL_VARIABLE))
    }
}
