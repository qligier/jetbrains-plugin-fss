/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.language.psi.util

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshAssignmentRule
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshInstanceEntity
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshInvariantEntity
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshSeverityMetadata
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshUsageMetadata
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshValue
import com.intellij.psi.PsiElement

/**
 * An entity property whose value is one code of a fixed list, such as the severity of an Invariant. Shared by the completion and
 * the inspections, so that they look at the same places.
 */
enum class FshCodedMetadata(
    /** The property, in messages: `severity`. */
    val property: String,
    /** The entity, in messages: `invariant`. */
    val entity: String,
    /** The valid codes, without `#`. */
    val codes: List<String>,
) {
    /**
     * The `Severity:` metadata or a `* severity =` rule of an Invariant, with the codes of
     * http://hl7.org/fhir/ValueSet/constraint-severity (a required binding), the same in R4, R4B and R5.
     */
    INVARIANT_SEVERITY("severity", "invariant", listOf("error", "warning")) {
        override fun valuesOf(element: PsiElement): List<FshValue>? {
            if (element.parent !is FshInvariantEntity) return null
            return when (element) {
                is FshSeverityMetadata -> element.valueList
                is FshAssignmentRule -> if (element.path?.text == "severity") listOfNotNull(element.value) else null
                else -> null
            }
        }
    },

    /** The `Usage:` metadata of an Instance, with SUSHI's three usages. Instance rules set the resource, not the usage. */
    INSTANCE_USAGE("usage", "instance", listOf("example", "definition", "inline")) {
        override fun valuesOf(element: PsiElement): List<FshValue>? =
            if (element is FshUsageMetadata && element.parent is FshInstanceEntity) element.valueList else null
    },
    ;

    /**
     * The values of [element] when it sets this property: the metadata (which may have several values, an error) or a rule. Null for
     * any other element.
     */
    abstract fun valuesOf(element: PsiElement): List<FshValue>?

    /** "The severity must be '#error' or '#warning'". */
    val invalidMessage: String
        get() {
            val quoted = codes.map { "'#$it'" }
            return "The $property must be ${quoted.dropLast(1).joinToString(", ")} or ${quoted.last()}"
        }

    /** "An invariant has a single severity". */
    val singleMessage: String
        get() = "${if (entity.first() in "aeiou") "An" else "A"} $entity has a single $property"

    /** Whether [value] is valid: one of the [codes], without system or display (`#error`, or `#"error"`). */
    fun isValid(value: FshValue): Boolean {
        val code = value.codeValue ?: return false
        val parts = FshValues.code(code)
        return parts.parts.system == null && parts.display == null && parts.parts.codeText in codes
    }

    /**
     * The code that an invalid [value] most likely means, ignoring case, quotes, a missing `#`, a system and a glued comma: `#Error`,
     * `error`, `"error"`, `$sys#error` and `#error,` all mean `error`. Null when it is none of the [codes].
     */
    fun intendedCode(value: FshValue): String? {
        val text =
            value.codeValue?.let { FshValues.code(it).parts.codeText }
                ?: value.text.trim().removeSurrounding("\"")
        return text.removeSuffix(",").lowercase().takeIf { it in codes }
    }

    companion object {
        /** The property that [value] sets, or null when it is not one of them. */
        fun of(value: FshValue): FshCodedMetadata? = entries.firstOrNull { it.valuesOf(value.parent)?.contains(value) == true }
    }
}
