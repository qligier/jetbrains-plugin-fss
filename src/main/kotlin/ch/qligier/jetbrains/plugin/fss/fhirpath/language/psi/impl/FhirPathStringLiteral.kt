/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import com.intellij.lang.ASTFactory
import com.intellij.openapi.util.TextRange
import com.intellij.psi.AbstractElementManipulator
import com.intellij.psi.LiteralTextEscaper
import com.intellij.psi.PsiLanguageInjectionHost
import com.intellij.psi.impl.source.tree.LeafElement
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.tree.IElementType

/**
 * A FHIRPath `STRING` token, as a leaf that can host injected languages (regular expressions in `matches()`, …).
 *
 * The platform does not inject into injected files: inside an FSH string, where FHIRPath is itself injected, this host gets no
 * injection.
 */
class FhirPathStringLiteral(
    type: IElementType,
    text: CharSequence,
) : LeafPsiElement(type, text),
    PsiLanguageInjectionHost {
    /** The opening quote: `'`, or `"` for a double-quoted string (an error that the lexer lets through, F7). */
    val quote: Char get() = text.firstOrNull() ?: '\''

    /** The range of the content, without the quotes ([FhirPathText.stringContentRange]). */
    val contentRange: TextRange get() = FhirPathText.stringContentRange(text)

    override fun isValidHost(): Boolean = true

    override fun updateText(text: String): PsiLanguageInjectionHost = replaceWithText(text) as PsiLanguageInjectionHost

    override fun createLiteralTextEscaper(): LiteralTextEscaper<FhirPathStringLiteral> = FhirPathStringLiteralEscaper(this)
}

/** Creates [FhirPathStringLiteral] leaves for the FHIRPath `STRING` tokens. */
class FhirPathAstFactory : ASTFactory() {
    override fun createLeaf(
        type: IElementType,
        text: CharSequence,
    ): LeafElement? = if (type == FhirPathTypes.STRING) FhirPathStringLiteral(type, text) else null
}

/**
 * Decodes the content of a FHIRPath string as [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText.unescape]
 * does (spec §1.4): `\f`, `\n`, `\r`, `\t` and `\uXXXX`; any other escaped character stands for itself, and a `\u` without four
 * hex digits for `u`. Each decoded character maps to its source (an escape to its backslash).
 */
class FhirPathStringLiteralEscaper(
    host: FhirPathStringLiteral,
) : LiteralTextEscaper<FhirPathStringLiteral>(host) {
    /** For each decoded character (and the end), its offset in the decoded range. */
    private var offsets: IntArray = IntArray(0)

    override fun decode(
        rangeInsideHost: TextRange,
        outChars: StringBuilder,
    ): Boolean {
        offsets = FhirPathText.unescapeWithOffsets(rangeInsideHost.subSequence(myHost.text), outChars)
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
 * Replaces a range of a FHIRPath string with decoded text (the platform passes the injected fragment's text), re-encoding it:
 * `\` and the string's quote are escaped, and line breaks are written as `\n` and `\r`.
 */
class FhirPathStringLiteralManipulator : AbstractElementManipulator<FhirPathStringLiteral>() {
    override fun handleContentChange(
        element: FhirPathStringLiteral,
        range: TextRange,
        newContent: String,
    ): FhirPathStringLiteral = element.replaceWithText(range.replace(element.text, encode(newContent, element.quote))) as FhirPathStringLiteral

    override fun getRangeInElement(element: FhirPathStringLiteral): TextRange = element.contentRange

    companion object {
        fun encode(
            text: String,
            quote: Char,
        ): String =
            buildString(text.length) {
                for (c in text) {
                    when (c) {
                        '\\' -> append("\\\\")
                        quote -> append('\\').append(quote)
                        '\n' -> append("\\n")
                        '\r' -> append("\\r")
                        else -> append(c)
                    }
                }
            }
    }
}
