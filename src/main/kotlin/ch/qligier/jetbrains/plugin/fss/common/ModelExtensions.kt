/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.common

import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Reference

fun List<Extension>.integerOrNull(url: String): Int? =
    firstOrNull { it.url == url }
        ?.value
        ?.asInteger()
        ?.value
        ?.value

/**
 * Returns the value of the first extension with the given URL as text, whatever its type (string, code, uri, …).
 */
fun List<Extension>.textOrNull(url: String): String? =
    firstOrNull { it.url == url }
        ?.value
        ?.displayString()

/**
 * Returns a short, human-readable representation of an extension value, or null if it can't be represented.
 *
 * Primitive values are rendered as-is, and a few common complex types (Quantity, Coding, CodeableConcept, Reference)
 * get a compact representation. Other complex types are rendered as their type name.
 */
fun Extension.Value.displayString(): String? {
    // All Extension.Value implementations wrap the actual element in a 'value' property
    val element = invokeGetter(this, "getValue") ?: return null
    return when (element) {
        is Quantity -> listOfNotNull(
            element.value?.let { decimalToString(it) },
            element.unit?.value ?: element.code?.value,
        ).joinToString(" ").ifEmpty { null }

        is Coding -> element.display()
        is CodeableConcept -> element.text?.value ?: element.coding.mapNotNull { it.display() }.joinToString(", ")
        is Reference -> element.reference?.value ?: element.display?.value
        is Decimal -> decimalToString(element)
        else -> {
            // Primitive types expose their raw value through a 'value' property too
            val raw = invokeGetter(element, "getValue")
            raw?.toString() ?: element.javaClass.simpleName
        }
    }
}

private fun Coding.display(): String? {
    val systemCode = listOfNotNull(system?.value, code?.value).joinToString("#").ifEmpty { null }
    val display = display?.value
    return when {
        systemCode != null && display != null -> "$systemCode ($display)"
        else -> systemCode ?: display
    }
}

private fun decimalToString(decimal: Decimal): String? {
    val bigDecimal = invokeGetter(decimal, "getValue") ?: return null
    // Prefer the plain (non-scientific) notation when the implementation offers it
    return (runCatching { bigDecimal.javaClass.getMethod("toStringExpanded").invoke(bigDecimal) }.getOrNull()
        ?: bigDecimal).toString()
}

private fun invokeGetter(target: Any, name: String): Any? =
    runCatching { target.javaClass.getMethod(name).invoke(target) }.getOrNull()
