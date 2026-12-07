/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi

import com.intellij.psi.PsiElement

/**
 * A sort key with a direction (`SORT_ARGUMENT`, 3.x): `name desc` in `sort(name desc)`. The key is `getExpr()`. The parser accepts a
 * direction after any argument, and an annotator reports it outside `sort()` (docs/fhirpath-language.md F11).
 *
 * Implemented through `implements("sort_argument")` and [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathSortKeyMixin].
 */
interface FhirPathSortKey : PsiElement {
    /** The `asc` or `desc` token. */
    fun getDirectionElement(): PsiElement?

    /** The direction is `desc`. */
    fun isDescending(): Boolean
}
