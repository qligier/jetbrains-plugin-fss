/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathExpr
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathLiteral
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathLiteralKind
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import com.intellij.lang.ASTNode

/**
 * Base class of `literal_expr` and `quantity_expr` (fhirpath.bnf): [FhirPathLiteral]. A quantity's unit is a `STRING`, or an
 * `IDENTIFIER` that is a calendar word (F11).
 */
abstract class FhirPathLiteralMixin(
    node: ASTNode,
) : FhirPathExprImpl(node),
    FhirPathExpr,
    FhirPathLiteral {
    private val isQuantity: Boolean get() = node.elementType == FhirPathTypes.QUANTITY_EXPR

    private fun unitNode(): ASTNode? =
        if (isQuantity) {
            node.findChildByType(FhirPathTypes.STRING)
                ?: node.findChildByType(FhirPathTypes.IDENTIFIER)
        } else {
            null
        }

    override fun getLiteralKind(): FhirPathLiteralKind? {
        if (isQuantity) {
            return when (unitNode()?.elementType) {
                FhirPathTypes.STRING -> FhirPathLiteralKind.QUANTITY
                FhirPathTypes.IDENTIFIER -> FhirPathLiteralKind.CALENDAR_DURATION
                else -> null
            }
        }
        var child = node.firstChildNode
        while (child != null) {
            KINDS[child.elementType]?.let { return it }
            child = child.treeNext
        }
        return null
    }

    override fun getStringValue(): String? {
        if (isQuantity) return null
        val string = node.findChildByType(FhirPathTypes.STRING) ?: return null
        return FhirPathText.string(FhirPathText.text(string.psi))
    }

    override fun getQuantityUnit(): String? {
        val unit = unitNode() ?: return null
        val text = FhirPathText.text(unit.psi)
        return if (unit.elementType == FhirPathTypes.STRING) FhirPathText.string(text) else text
    }

    private companion object {
        val KINDS =
            mapOf(
                FhirPathTypes.STRING to FhirPathLiteralKind.STRING,
                FhirPathTypes.KW_TRUE to FhirPathLiteralKind.BOOLEAN,
                FhirPathTypes.KW_FALSE to FhirPathLiteralKind.BOOLEAN,
                FhirPathTypes.INTEGER to FhirPathLiteralKind.INTEGER,
                FhirPathTypes.LONG_NUMBER to FhirPathLiteralKind.LONG,
                FhirPathTypes.DECIMAL to FhirPathLiteralKind.DECIMAL,
                FhirPathTypes.DATE to FhirPathLiteralKind.DATE,
                FhirPathTypes.DATETIME to FhirPathLiteralKind.DATETIME,
                FhirPathTypes.TIME to FhirPathLiteralKind.TIME,
                FhirPathTypes.LBRACE to FhirPathLiteralKind.EMPTY,
            )
    }
}
