/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.highlighter

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import com.intellij.lang.BracePair
import com.intellij.lang.PairedBraceMatcher
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IElementType

/** Matches `()`, `[]` and `{}` in FHIRPath, also inside FSH strings. */
class FhirPathBraceMatcher : PairedBraceMatcher {
    override fun getPairs(): Array<BracePair> = PAIRS

    override fun isPairedBracesAllowedBeforeType(
        lbraceType: IElementType,
        contextType: IElementType?,
    ): Boolean = true

    override fun getCodeConstructStart(
        file: PsiFile?,
        openingBraceOffset: Int,
    ): Int = openingBraceOffset

    private companion object {
        val PAIRS =
            arrayOf(
                BracePair(FhirPathTypes.LPAREN, FhirPathTypes.RPAREN, false),
                BracePair(FhirPathTypes.LBRACKET, FhirPathTypes.RBRACKET, false),
                BracePair(FhirPathTypes.LBRACE, FhirPathTypes.RBRACE, false),
            )
    }
}
