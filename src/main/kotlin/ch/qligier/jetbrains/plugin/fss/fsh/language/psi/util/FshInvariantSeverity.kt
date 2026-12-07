/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.language.psi.util

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshAssignmentRule
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshInvariantEntity
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshSeverityMetadata
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshValue
import com.intellij.psi.PsiElement

/**
 * The severity of an Invariant, set by its `Severity:` metadata or by a `* severity =` rule. Shared by the completion and the
 * inspection, so that both look at the same places.
 */
object FshInvariantSeverity {
    /** The codes of http://hl7.org/fhir/ValueSet/constraint-severity (a required binding), the same in R4, R4B and R5. */
    val CODES: List<String> = listOf("error", "warning")

    /** The values written in FSH: a code without system. */
    val VALUES: List<String> = CODES.map { "#$it" }

    /**
     * The values of [element] when it sets an Invariant's severity: its `Severity:` metadata (which may have several values, an
     * error) or a `* severity =` rule. Null for any other element.
     */
    fun values(element: PsiElement): List<FshValue>? {
        if (element.parent !is FshInvariantEntity) return null
        return when (element) {
            is FshSeverityMetadata -> element.valueList
            is FshAssignmentRule -> if (element.path?.text == "severity") listOfNotNull(element.value) else null
            else -> null
        }
    }

    /** Whether [value] sets an Invariant's severity. */
    fun isSeverity(value: FshValue): Boolean = values(value.parent)?.contains(value) == true

    /** Whether [value] is a valid severity: one of the [CODES], without system or display (`#error`, or `#"error"`). */
    fun isValid(value: FshValue): Boolean {
        val code = value.codeValue ?: return false
        val parts = FshValues.code(code)
        return parts.parts.system == null && parts.display == null && parts.parts.codeText in CODES
    }

    /**
     * The code that an invalid [value] most likely means, ignoring case, quotes, a missing `#`, a system and a glued comma: `#Error`,
     * `error`, `"error"`, `$sys#error` and `#error,` all mean `error`. Null when it is none of the [CODES].
     */
    fun intendedCode(value: FshValue): String? {
        val text =
            value.codeValue?.let { FshValues.code(it).parts.codeText }
                ?: value.text.trim().removeSurrounding("\"")
        return text.removeSuffix(",").lowercase().takeIf { it in CODES }
    }
}
