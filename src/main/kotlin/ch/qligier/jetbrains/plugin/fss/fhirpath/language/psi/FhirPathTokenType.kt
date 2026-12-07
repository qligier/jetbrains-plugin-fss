/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi

import ch.qligier.jetbrains.plugin.fss.fhirpath.FhirPathLanguage
import com.intellij.psi.tree.IElementType

class FhirPathTokenType(
    debugName: String,
) : IElementType(debugName, FhirPathLanguage) {
    override fun toString(): String = "FhirPathTokenType." + super.toString()
}
