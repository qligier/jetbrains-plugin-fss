/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

import com.intellij.json.psi.JsonBooleanLiteral
import com.intellij.json.psi.JsonObject
import com.intellij.json.psi.JsonProperty
import com.intellij.json.psi.JsonStringLiteral
import com.intellij.psi.PsiElement

/** The top-level object of a `publication-request.json` file, read as the IG Publisher reads it. */
internal class PublicationRequest(
    val json: JsonObject,
) {
    fun property(name: String): JsonProperty? = json.findProperty(name)

    fun has(name: String): Boolean = property(name) != null

    /** The value of a string property, or null when it is missing or not a string. */
    fun string(name: String): String? = (property(name)?.value as? JsonStringLiteral)?.value

    val mode: String? get() = string("mode")

    val isWithdrawal: Boolean get() = mode == PublicationRequestSpecs.MODE_WITHDRAWAL

    /** The IG Publisher reads `first` as a string: `true` and `"true"` both mean a first publication. */
    val isFirst: Boolean
        get() =
            when (val value = property("first")?.value) {
                is JsonBooleanLiteral -> value.value
                is JsonStringLiteral -> value.value == "true"
                else -> false
            }

    /** Where to report a problem about the whole request, such as a missing property: the opening brace. */
    val anchor: PsiElement get() = json.firstChild ?: json
}
