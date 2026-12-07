/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.injection

import ch.qligier.jetbrains.plugin.fss.fhirpath.FhirPathLanguage
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshExpressionMetadata
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshInvariantEntity
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshValue
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.impl.FshStringLiteral
import com.intellij.lang.injection.MultiHostInjector
import com.intellij.lang.injection.MultiHostRegistrar
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import org.intellij.lang.regexp.RegExpLanguage

/**
 * Injects FHIRPath in the `Expression:` string of `Invariant` entities:
 *
 * ```
 * Invariant: my-inv
 * Expression: "name.exists()"
 * ```
 *
 * Only the first value of the first `Expression:` is injected: SUSHI expects a single string, and reports and ignores a second
 * `Expression:`. Empty strings are not injected. The other FHIRPath hosts of fhirpath-language.md F14 (Invariant rules at path
 * `expression`, Extension contexts, element paths) are not handled yet.
 *
 * The regular expressions of the FHIRPath (`Expression: "value.matches('^756[0-9]{10}$')"`) are injected here too, in the FSH
 * string itself ([FshFhirPathLayout]): the platform does not inject into the injected FHIRPath.
 */
class FshFhirPathInjector : MultiHostInjector {
    override fun elementsToInjectIn(): List<Class<out PsiElement>> = listOf(FshStringLiteral::class.java)

    override fun getLanguagesToInject(
        registrar: MultiHostRegistrar,
        context: PsiElement,
    ) {
        val literal = context as? FshStringLiteral ?: return
        if (!isInvariantExpression(literal)) return
        val layout = literal.fhirPathLayout
        if (layout.places.isEmpty()) return

        registrar.startInjecting(FhirPathLanguage)
        for (place in fhirPathPlaces(layout)) {
            registrar.addPlace(place.prefix.ifEmpty { null }, place.suffix.ifEmpty { null }, literal, place.range)
        }
        registrar.doneInjecting()

        for (regex in layout.regexes) {
            registrar.startInjecting(RegExpLanguage.INSTANCE).addPlace(null, null, literal, regex.hostRange).doneInjecting()
        }
    }

    companion object {
        /**
         * The places of the FHIRPath injection: the value places, with the embedded regular expressions cut out (they get their own
         * injection, and the platform does not inject into injected files). A regular expression's FHIRPath text becomes the suffix
         * of the place before it, so the FHIRPath text stays whole and parses as before.
         */
        fun fhirPathPlaces(layout: FshFhirPathLayout): List<FshStringLiteral.ValuePlace> {
            val result = ArrayList<FshStringLiteral.ValuePlace>()
            layout.places.forEachIndexed { index, place ->
                val first = result.size
                var cursor = place.range.startOffset
                var pending = place.prefix
                for (regex in layout.regexes.filter { it.place == index }.sortedBy { it.hostRange.startOffset }) {
                    val regexText = regex.fhirPathRange.substring(layout.text)
                    if (regex.hostRange.startOffset > cursor) {
                        result += FshStringLiteral.ValuePlace(TextRange(cursor, regex.hostRange.startOffset), pending, regexText)
                        pending = ""
                    } else {
                        pending += regexText
                    }
                    cursor = regex.hostRange.endOffset
                }
                if (cursor < place.range.endOffset || result.size == first) {
                    result += FshStringLiteral.ValuePlace(TextRange(cursor, place.range.endOffset), pending, place.suffix)
                } else {
                    // The last regular expression runs to the end of the place (an unterminated FHIRPath string)
                    result[result.size - 1] = result.last().let { it.copy(suffix = it.suffix + pending + place.suffix) }
                }
            }
            return result
        }

        fun isInvariantExpression(literal: FshStringLiteral): Boolean {
            // The string must be the whole value (not the display of a code or a quantity)
            val value = literal.parent as? FshValue ?: return false
            if (value.firstChild != literal) return false
            val metadata = value.parent as? FshExpressionMetadata ?: return false
            if (metadata.valueList.firstOrNull() != value) return false
            val invariant = metadata.parent as? FshInvariantEntity ?: return false
            return PsiTreeUtil.getChildOfType(invariant, FshExpressionMetadata::class.java) == metadata
        }
    }
}
