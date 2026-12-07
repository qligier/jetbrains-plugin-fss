/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi

import com.intellij.psi.PsiElement

/**
 * An element of an instance selector (`ELEMENT_SELECTOR`, 3.x): `value: 5` in `Quantity { value: 5, unit: 'mg' }`. Its value is
 * `getExpr()`.
 *
 * Implemented through `implements("element_selector")` and
 * [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathSelectorElementMixin].
 */
interface FhirPathSelectorElement : PsiElement {
    /** The element's name token. */
    fun getNameElement(): PsiElement?

    /** The element's name, decoded. */
    fun getElementName(): String?
}
