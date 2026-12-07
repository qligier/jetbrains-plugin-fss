/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.injection

import ch.qligier.jetbrains.plugin.fss.fhirpath.injection.FhirPathRegexInjector
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.impl.FshStringLiteral
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.impl.decodeFshString
import com.intellij.openapi.util.TextRange

/**
 * An FSH string read as FHIRPath: its value places, the FHIRPath text they make (SUSHI's value), and the regular expressions in it.
 *
 * The platform does not inject into injected files, so the regular expressions of the FHIRPath (the first argument of `matches()`,
 * …) are injected in the FSH string itself, and cut out of the FHIRPath injection ([FshFhirPathInjector]). Their text goes through
 * two decodings, FSH's then FHIRPath's ([ch.qligier.jetbrains.plugin.fss.fsh.language.psi.impl.FshStringLiteralEscaper]).
 *
 * The layout depends on the string's text only, which a leaf never changes: [FshStringLiteral.fhirPathLayout] caches it.
 */
class FshFhirPathLayout(
    val places: List<FshStringLiteral.ValuePlace>,
    /** The FHIRPath text: the places decoded, with their prefixes and suffixes. */
    val text: String,
    val regexes: List<EmbeddedRegex>,
) {
    /** A FHIRPath string that holds a regular expression. */
    data class EmbeddedRegex(
        /** The FHIRPath string's content (without its quotes) in the FSH string, which must be in a single place. */
        val hostRange: TextRange,
        /** The same content in [text]. */
        val fhirPathRange: TextRange,
        /** The FHIRPath string's quote, which the manipulator escapes. */
        val quote: Char,
        /** The index of the place that holds it. */
        val place: Int,
    )

    fun regexAt(hostRange: TextRange): EmbeddedRegex? = regexes.firstOrNull { it.hostRange == hostRange }

    companion object {
        fun of(literal: FshStringLiteral): FshFhirPathLayout {
            val places = literal.valuePlaces()
            val hostText = literal.text
            val text = StringBuilder()
            // For each FHIRPath character: its offset in the FSH string (-1 for a prefix or suffix) and its place
            val hostOffsets = ArrayList<Int>()
            val placeIndexes = ArrayList<Int>()

            fun appendVirtual(
                virtual: String,
                place: Int,
            ) {
                text.append(virtual)
                repeat(virtual.length) {
                    hostOffsets += -1
                    placeIndexes += place
                }
            }

            places.forEachIndexed { index, place ->
                appendVirtual(place.prefix, index)
                val start = text.length
                val offsets = decodeFshString(place.range.subSequence(hostText), literal.isMultiline, text)
                for (i in start until text.length) {
                    hostOffsets += place.range.startOffset + offsets[i - start]
                    placeIndexes += index
                }
                appendVirtual(place.suffix, index)
            }

            val regexes =
                FhirPathRegexInjector.regexArguments(text).mapNotNull { range ->
                    if (range.isEmpty || range.startOffset == 0) return@mapNotNull null
                    val place = placeIndexes[range.startOffset]
                    // The content must be real text of a single place (a triple-quoted string can break a FHIRPath string in lines)
                    val inOnePlace = (range.startOffset until range.endOffset).all { hostOffsets[it] >= 0 && placeIndexes[it] == place }
                    if (!inOnePlace) return@mapNotNull null
                    val end = range.endOffset
                    val hostEnd =
                        if (end < text.length && placeIndexes[end] == place && hostOffsets[end] >= 0) {
                            hostOffsets[end]
                        } else {
                            places[place].range.endOffset
                        }
                    EmbeddedRegex(TextRange(hostOffsets[range.startOffset], hostEnd), range, text[range.startOffset - 1], place)
                }
            return FshFhirPathLayout(places, text.toString(), regexes)
        }
    }
}
