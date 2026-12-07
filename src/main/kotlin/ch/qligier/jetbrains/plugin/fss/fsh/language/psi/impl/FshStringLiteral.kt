/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.language.psi.impl

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathStringLiteralManipulator
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import ch.qligier.jetbrains.plugin.fss.fsh.injection.FshFhirPathLayout
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshTypes
import com.intellij.lang.ASTFactory
import com.intellij.openapi.util.TextRange
import com.intellij.psi.AbstractElementManipulator
import com.intellij.psi.LiteralTextEscaper
import com.intellij.psi.PsiLanguageInjectionHost
import com.intellij.psi.impl.source.tree.LeafElement
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.tree.IElementType
import com.intellij.util.IncorrectOperationException

/**
 * A `STRING` or `MULTILINE_STRING` token. It is a leaf (strings are tokens, see fsh-language.md §1.5) that can host injected
 * languages, such as FHIRPath in invariant expressions.
 *
 * The leaf is created by [FshAstFactory], so that the generated parser needs no change.
 */
class FshStringLiteral(
    type: IElementType,
    text: CharSequence,
) : LeafPsiElement(type, text),
    PsiLanguageInjectionHost {
    val isMultiline: Boolean get() = elementType == FshTypes.MULTILINE_STRING

    /** The range of the content, without the quotes (an unterminated string has no closing quotes). */
    val contentRange: TextRange
        get() {
            val quotes = if (isMultiline) 3 else 1
            val text = text
            val end = if (text.length >= 2 * quotes && text.endsWith("\"".repeat(quotes))) text.length - quotes else text.length
            return TextRange(minOf(quotes, end), end)
        }

    /** A range of the string whose decoded text, after [prefix] and before [suffix], is part of the string's value. */
    data class ValuePlace(
        val range: TextRange,
        val prefix: String = "",
        val suffix: String = "",
    )

    /**
     * The places that make up the value, as SUSHI reads it (fsh-language.md §1.5, fhirpath-language.md F14): the content of a quoted
     * string; for a triple-quoted string, one place per non-blank line after the common indentation, the line breaks between them
     * as prefixes (and trailing ones as the last place's suffix), so that the blank first and last lines and the indentation stay
     * outside. Empty when the value is empty.
     */
    fun valuePlaces(): List<ValuePlace> {
        val content = contentRange
        if (content.isEmpty) return emptyList()
        if (!isMultiline) return listOf(ValuePlace(content))

        // The lines of the body, without their line breaks
        val text = text
        val lines = ArrayList<TextRange>()
        var start = content.startOffset
        for (i in content.startOffset until content.endOffset) {
            if (text[i] == '\n') {
                lines += TextRange(start, if (i > start && text[i - 1] == '\r') i - 1 else i)
                start = i + 1
            }
        }
        lines += TextRange(start, content.endOffset)

        fun isBlank(line: TextRange) = (line.startOffset until line.endOffset).all { text[it].isWhitespaceJs() }
        var kept: List<TextRange> = lines
        if (kept.isNotEmpty() && isBlank(kept.first())) kept = kept.drop(1)
        if (kept.isNotEmpty() && isBlank(kept.last())) kept = kept.dropLast(1)
        val indentation =
            kept.filterNot(::isBlank).minOfOrNull { line ->
                (line.startOffset until line.endOffset).first { !text[it].isWhitespaceJs() } - line.startOffset
            } ?: return emptyList()

        val places = ArrayList<ValuePlace>()
        var breaks = 0
        for (line in kept) {
            if (isBlank(line)) {
                breaks++
                continue
            }
            if (places.isNotEmpty()) breaks++
            places += ValuePlace(TextRange(line.startOffset + indentation, line.endOffset), "\n".repeat(breaks))
            breaks = 0
        }
        if (breaks > 0) places[places.size - 1] = places.last().copy(suffix = "\n".repeat(breaks))
        return places
    }

    /** The string read as FHIRPath, with the regular expressions in it; meaningful for FHIRPath hosts only ([FshFhirPathLayout]). */
    val fhirPathLayout: FshFhirPathLayout by lazy { FshFhirPathLayout.of(this) }

    override fun isValidHost(): Boolean = true

    override fun updateText(text: String): PsiLanguageInjectionHost = replaceWithText(text) as PsiLanguageInjectionHost

    override fun createLiteralTextEscaper(): LiteralTextEscaper<FshStringLiteral> = FshStringLiteralEscaper(this)
}

/** JavaScript's `\s` (used by SUSHI's regular expressions) includes NBSP and the BOM. */
private fun Char.isWhitespaceJs(): Boolean = isWhitespace() || this == ' ' || this == '﻿'

/** Creates [FshStringLiteral] leaves for the FSH string tokens. */
class FshAstFactory : ASTFactory() {
    override fun createLeaf(
        type: IElementType,
        text: CharSequence,
    ): LeafElement? =
        if (type == FshTypes.STRING || type == FshTypes.MULTILINE_STRING) FshStringLiteral(type, text) else null
}

/**
 * Decodes FSH string text as SUSHI does ([ch.qligier.jetbrains.plugin.fss.fsh.language.psi.util.FshText]), appending the result to
 * [out]: `\"`, `\\`, `\n`, `\r`, `\t` and `\uXXXX` in a quoted string; `\n`, `\r`, `\t` and `\uXXXX` in a triple-quoted string.
 * Other backslashes are kept as written. Returns, for each decoded character and for the end, its offset in [text] (an escape maps
 * to its backslash).
 */
fun decodeFshString(
    text: CharSequence,
    multiline: Boolean,
    out: StringBuilder,
): IntArray {
    val offsets = ArrayList<Int>(text.length + 1)
    var i = 0
    while (i < text.length) {
        offsets += i
        val c = text[i]
        if (c != '\\' || i + 1 >= text.length) {
            out.append(c)
            i++
            continue
        }
        when (val next = text[i + 1]) {
            'n', 'r', 't' -> {
                out.append(if (next == 'n') '\n' else if (next == 'r') '\r' else '\t')
                i += 2
            }

            '"', '\\' -> {
                if (multiline) {
                    out.append(c)
                    i++
                } else {
                    out.append(next)
                    i += 2
                }
            }

            'u' -> {
                val hex = text.subSequence(i + 2, minOf(i + 6, text.length)).toString()
                if (hex.length == 4 && hex.all { it in UNICODE_ESCAPE_CHARS }) {
                    out.append(sushiUnicode(hex))
                    i += 6
                } else {
                    out.append(c)
                    i++
                }
            }

            else -> {
                out.append(c)
                i++
            }
        }
    }
    offsets += text.length
    return offsets.toIntArray()
}

/** The characters SUSHI's `unescapeUnicode` accepts after `\u` (a comma included). */
private const val UNICODE_ESCAPE_CHARS = "0123456789abcdefABCDEF,"

/** `String.fromCharCode(parseInt(hex, 16))`: `parseInt` stops at the first non-hex character. */
private fun sushiUnicode(escape: String): Char {
    val hex = escape.takeWhile { it != ',' }
    return if (hex.isEmpty()) '\u0000' else hex.toInt(16).toChar()
}

/**
 * Decodes any range of an FSH string with [decodeFshString]: the injection of a triple-quoted string has one place per line
 * ([FshStringLiteral.valuePlaces]). A regular expression embedded in the string's FHIRPath ([FshStringLiteral.fhirPathLayout]) is
 * then decoded as a FHIRPath string too. Each decoded character maps to its source (an escape to its backslash).
 */
class FshStringLiteralEscaper(
    host: FshStringLiteral,
) : LiteralTextEscaper<FshStringLiteral>(host) {
    /** For each decoded character (and the end), its offset in the host range. */
    private var offsets: IntArray = IntArray(0)

    override fun decode(
        rangeInsideHost: TextRange,
        outChars: StringBuilder,
    ): Boolean {
        val text = rangeInsideHost.subSequence(myHost.text)
        if (rangeInsideHost == myHost.contentRange || myHost.fhirPathLayout.regexAt(rangeInsideHost) == null) {
            offsets = decodeFshString(text, myHost.isMultiline, outChars)
            return true
        }
        val fhirPath = StringBuilder()
        val fshOffsets = decodeFshString(text, myHost.isMultiline, fhirPath)
        val fhirPathOffsets = FhirPathText.unescapeWithOffsets(fhirPath, outChars)
        offsets = IntArray(fhirPathOffsets.size) { fshOffsets[fhirPathOffsets[it]] }
        return true
    }

    override fun getOffsetInHost(
        offsetInDecoded: Int,
        rangeInsideHost: TextRange,
    ): Int {
        if (offsetInDecoded < 0 || offsetInDecoded >= offsets.size) return -1
        return rangeInsideHost.startOffset + offsets[offsetInDecoded]
    }

    override fun getRelevantTextRange(): TextRange = myHost.contentRange

    override fun isOneLine(): Boolean = false
}

/**
 * Replaces a range of an FSH string with decoded text (the platform passes the injected fragment's text), re-encoding it
 * (fhirpath-language.md F14):
 * - in a quoted string, `\`, `"` and line breaks are escaped;
 * - in a triple-quoted string, the text is written as is, with the line's indentation after each line break. Text such a string
 *   cannot hold is refused: `"""`, an escape SUSHI would decode (`\n`, `\r`, `\t`, `\uXXXX`) or a final backslash.
 *
 * In a regular expression embedded in the string's FHIRPath ([FshStringLiteral.fhirPathLayout]), the text is first encoded as a
 * FHIRPath string's content.
 */
class FshStringLiteralManipulator : AbstractElementManipulator<FshStringLiteral>() {
    override fun handleContentChange(
        element: FshStringLiteral,
        range: TextRange,
        newContent: String,
    ): FshStringLiteral {
        val hostText = element.text
        // In an embedded regular expression, the text is a FHIRPath string's content before being FSH's
        val content = element.fhirPathLayout.regexAt(range)?.let { FhirPathStringLiteralManipulator.encode(newContent, it.quote) } ?: newContent
        val encoded = if (element.isMultiline) encodeMultiline(content, lineIndentation(hostText, range.startOffset)) else encode(content)
        return element.replaceWithText(range.replace(hostText, encoded)) as FshStringLiteral
    }

    override fun getRangeInElement(element: FshStringLiteral): TextRange = element.contentRange

    companion object {
        private val DECODED_ESCAPE = Regex("""\\([nrt]|u[A-Fa-f,0-9]{4})""")

        fun encode(text: String): String =
            buildString(text.length) {
                for (c in text) {
                    when (c) {
                        '\\' -> append("\\\\")
                        '"' -> append("\\\"")
                        '\n' -> append("\\n")
                        '\r' -> append("\\r")
                        else -> append(c)
                    }
                }
            }

        fun encodeMultiline(
            text: String,
            indentation: String,
        ): String {
            if ("\"\"\"" in text || DECODED_ESCAPE.containsMatchIn(text) || text.endsWith('\\')) {
                throw IncorrectOperationException("A triple-quoted FSH string cannot hold this text: $text")
            }
            return text.replace("\n", "\n" + indentation)
        }

        /** The leading whitespace of the line of [offset] in the string, or nothing on the line of the opening quotes. */
        private fun lineIndentation(
            hostText: String,
            offset: Int,
        ): String {
            val lineStart = hostText.lastIndexOf('\n', offset - 1)
            if (lineStart < 0) return ""
            return hostText.substring(lineStart + 1).takeWhile { it == ' ' || it == '\t' }
        }
    }
}
