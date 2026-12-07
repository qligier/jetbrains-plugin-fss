/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath

import com.intellij.lang.Language

/**
 * The FHIRPath language (target: 3.1.0-ballot, a superset of 2.0.0).
 */
object FhirPathLanguage : Language("FHIRPath") {
    private fun readResolve(): Any = FhirPathLanguage
}
