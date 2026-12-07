/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util

import com.intellij.lang.injection.InjectedLanguageManager
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement

/**
 * Decodes FHIRPath token text as the spec grammar's visitors do (docs/fhirpath-language.md F10): names without their backquotes,
 * strings without their quotes, escapes decoded. The bench checks these decoders against O1 on the whole corpus, through the AST
 * printer (bench/README.md, "AST agreement").
 *
 * Inside an FSH string the injected leaves keep the host's text, escapes as written (F14): [text] gives the FHIRPath text of an
 * element in both cases, and the decoders take that text.
 */
object FhirPathText {
    /** The FHIRPath text of [element]: in an injected fragment, the host's text decoded (F14); elsewhere the element's own text. */
    fun text(element: PsiElement): String {
        val file = element.containingFile
        if (file?.context == null) return element.text
        return InjectedLanguageManager.getInstance(element.project).getUnescapedText(element)
    }

    /**
     * A name: an identifier as written, or a delimited identifier without its backquotes and with its escapes decoded
     * (`` `given name` `` is `given name`). An unterminated delimited identifier keeps its text.
     */
    fun identifier(text: String): String =
        if (text.length >= 2 && text.startsWith("`") && text.endsWith("`")) {
            unescape(
                text.substring(
                    1,
                    text.length - 1,
                ),
            )
        } else {
            text
        }

    /**
     * A string literal's value: without its quotes and with its escapes decoded. Lenient, as the lexer is (F7, F8): a double-quoted
     * string, or an unterminated one, gives the text after its opening quote.
     */
    fun string(text: String): String {
        if (text.isEmpty()) return text
        val quote = text.first()
        // The closing quote is the first unescaped quote after the opening one
        var i = 1
        while (i < text.length && text[i] != quote) i += if (text[i] == '\\') 2 else 1
        val body = if (i == text.length - 1) text.substring(1, i) else text.drop(1)
        return unescape(body)
    }

    /**
     * The name of an external constant from its `ENV_VARIABLE` token (`%name`, `` %`name` ``, `%'name'`), or from the name or
     * string after a lone `%`: decoded, without the `%`.
     */
    fun externalConstant(text: String): String {
        val body = text.removePrefix("%")
        return if (body.length >= 2 && (body.startsWith("'") || body.startsWith("`")) && body.last() == body.first()) {
            unescape(body.substring(1, body.length - 1))
        } else {
            body
        }
    }

    /**
     * The range of a `STRING` token's content, without its quotes. The closing quote is the first unescaped one, as in [string]; an
     * unterminated string runs to the end of the token.
     */
    fun stringContentRange(token: CharSequence): TextRange {
        if (token.isEmpty()) return TextRange(0, 0)
        val quote = token[0]
        var i = 1
        while (i < token.length && token[i] != quote) i += if (token[i] == '\\') 2 else 1
        return TextRange(1, if (i == token.length - 1) i else token.length)
    }

    /**
     * Decodes a string body as [unescape] does, appending the result to [out]. Returns, for each decoded character and for the end,
     * its offset in [body] (an escape maps to its backslash).
     */
    fun unescapeWithOffsets(
        body: CharSequence,
        out: StringBuilder,
    ): IntArray {
        val offsets = ArrayList<Int>(body.length + 1)
        var i = 0
        while (i < body.length) {
            offsets += i
            val c = body[i]
            if (c != '\\' || i + 1 >= body.length) {
                out.append(c)
                i++
                continue
            }
            when (val next = body[i + 1]) {
                'f' -> {
                    out.append('\u000C')
                }

                'n' -> {
                    out.append('\n')
                }

                'r' -> {
                    out.append('\r')
                }

                't' -> {
                    out.append('\t')
                }

                'u' -> {
                    val hex = body.subSequence(i + 2, minOf(i + 6, body.length))
                    if (hex.length == 4 && hex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                        out.append(hex.toString().toInt(16).toChar())
                        i += 6
                        continue
                    }
                    out.append('u')
                }

                else -> {
                    out.append(next)
                }
            }
            i += 2
        }
        offsets += body.length
        return offsets.toIntArray()
    }

    /**
     * Decodes the escapes of a string or delimited identifier body (spec §1.4): `\'`, `` \` ``, `\"`, `\\`, `\/`, `\f`, `\n`, `\r`,
     * `\t` and `\uXXXX`. As in O1, any other escaped character stands for itself, and a `\u` without four hex digits for `u`.
     */
    fun unescape(body: String): String {
        if (body.indexOf('\\') < 0) return body
        val out = StringBuilder(body.length)
        var i = 0
        while (i < body.length) {
            val ch = body[i]
            if (ch != '\\' || i == body.length - 1) {
                out.append(ch)
                i++
                continue
            }
            when (val next = body[i + 1]) {
                'f' -> {
                    out.append('\u000C')
                }

                'n' -> {
                    out.append('\n')
                }

                'r' -> {
                    out.append('\r')
                }

                't' -> {
                    out.append('\t')
                }

                'u' -> {
                    val hex = body.substring(i + 2, minOf(i + 6, body.length))
                    if (hex.length == 4 && hex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                        out.append(hex.toInt(16).toChar())
                        i += 6
                        continue
                    }
                    out.append('u')
                }

                else -> {
                    out.append(next)
                }
            }
            i += 2
        }
        return out.toString()
    }
}
