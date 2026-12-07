/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi

import com.intellij.psi.PsiElement

/**
 * A type name (`TYPE_SPECIFIER`): after `is` and `as`, or before an instance selector's `{`. Qualified (`FHIR.Patient`,
 * `System.String`) or not (`Patient`).
 *
 * Implemented through `implements("type_specifier")` and [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathTypeNameMixin].
 */
interface FhirPathTypeName : PsiElement {
    /** The name tokens, one per segment. */
    fun getSegmentElements(): List<PsiElement>

    /** The segments, decoded (`` FHIR.`Patient` `` is `FHIR`, `Patient`). */
    fun getSegments(): List<String>

    /** The decoded segments joined with `.`. */
    fun getQualifiedName(): String = getSegments().joinToString(".")
}
