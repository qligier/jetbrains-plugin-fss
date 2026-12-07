/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi

import com.intellij.psi.PsiElement

/** How an external constant's name is written. */
enum class FhirPathConstantForm {
    /** `%name`, or `% name` */
    NAME,

    /** `` %`name` `` */
    DELIMITED,

    /** `%'name'`, which the HL7 Java engine rejects (docs/fhirpath-language.md F13) */
    STRING,
}

/**
 * An external constant (`ENV_VARIABLE_EXPR`): `%resource`, `` %`us-zip` ``, `%'us-zip'` (docs/fhirpath-language.md F5).
 *
 * Implemented through `implements("env_variable_expr")` and [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathConstantMixin].
 */
interface FhirPathConstant : PsiElement {
    /** The constant's name, decoded and without the `%` (`%'us-zip'` is `us-zip`), or null when it is missing (`%` alone). */
    fun getConstantName(): String?

    /** How the name is written, or null when it is missing. */
    fun getConstantForm(): FhirPathConstantForm?
}
