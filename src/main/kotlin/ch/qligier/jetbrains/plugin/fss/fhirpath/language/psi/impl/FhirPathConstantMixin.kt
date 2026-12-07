/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathConstantForm
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathEnvVariableExpr
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import com.intellij.lang.ASTNode
import com.intellij.psi.tree.TokenSet

/**
 * Base class of `env_variable_expr` (fhirpath.bnf): [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathConstant]. The
 * constant is one `ENV_VARIABLE` token, or a lone `%` and a name or string (F5).
 */
abstract class FhirPathConstantMixin(
    node: ASTNode,
) : FhirPathExprImpl(node),
    FhirPathEnvVariableExpr {
    private fun nameNode(): ASTNode? = node.findChildByType(NAMES)

    override fun getConstantName(): String? {
        val name = nameNode() ?: return null
        val text = FhirPathText.text(name.psi)
        return when (name.elementType) {
            FhirPathTypes.ENV_VARIABLE -> FhirPathText.externalConstant(text)
            FhirPathTypes.STRING -> FhirPathText.string(text)
            else -> FhirPathText.identifier(text)
        }
    }

    override fun getConstantForm(): FhirPathConstantForm? {
        val name = nameNode() ?: return null
        return when (name.elementType) {
            FhirPathTypes.STRING -> {
                FhirPathConstantForm.STRING
            }

            FhirPathTypes.DELIMITED_IDENTIFIER -> {
                FhirPathConstantForm.DELIMITED
            }

            FhirPathTypes.ENV_VARIABLE -> {
                when (FhirPathText.text(name.psi).getOrNull(1)) {
                    '\'' -> FhirPathConstantForm.STRING
                    '`' -> FhirPathConstantForm.DELIMITED
                    else -> FhirPathConstantForm.NAME
                }
            }

            else -> {
                FhirPathConstantForm.NAME
            }
        }
    }

    private companion object {
        val NAMES: TokenSet =
            TokenSet.orSet(
                TokenSet.create(FhirPathTypes.ENV_VARIABLE, FhirPathTypes.STRING),
                FhirPathInvocationMixin.IDENTIFIERS,
            )
    }
}
