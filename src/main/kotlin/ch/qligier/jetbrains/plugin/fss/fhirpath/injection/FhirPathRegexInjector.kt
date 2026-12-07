/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fhirpath.injection

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexerAdapter
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathInvocation
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathLiteral
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTokenSets
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathStringLiteral
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import com.intellij.lang.injection.MultiHostInjector
import com.intellij.lang.injection.MultiHostRegistrar
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import org.intellij.lang.regexp.RegExpLanguage

/**
 * Injects regular expressions in the first argument of `matches()`, `matchesFull()` and `replaceMatches()`, when it is a string
 * literal: `code.matches('^756[0-9]{10}$')`.
 *
 * The platform does not inject into injected files, so this works in `.fhirpath` files only. In FSH, the FHIRPath injector puts
 * the regular expressions in the FSH string itself ([ch.qligier.jetbrains.plugin.fss.fsh.injection.FshFhirPathInjector]), found by
 * [regexArguments].
 */
class FhirPathRegexInjector : MultiHostInjector {
    override fun elementsToInjectIn(): List<Class<out PsiElement>> = listOf(FhirPathStringLiteral::class.java)

    override fun getLanguagesToInject(
        registrar: MultiHostRegistrar,
        context: PsiElement,
    ) {
        val string = context as? FhirPathStringLiteral ?: return
        if (!isRegexArgument(string)) return
        registrar
            .startInjecting(RegExpLanguage.INSTANCE)
            .addPlace(null, null, string, string.contentRange)
            .doneInjecting()
    }

    companion object {
        /** The functions whose first argument is a regular expression (spec §5.6). */
        val REGEX_FUNCTIONS: Set<String> = setOf("matches", "matchesFull", "replaceMatches")

        fun isRegexArgument(string: FhirPathStringLiteral): Boolean {
            // literal_expr > argument_list > invocation_expr
            val literal = string.parent as? FhirPathLiteral ?: return false
            val invocation = literal.parent?.parent as? FhirPathInvocation ?: return false
            return invocation.getFunctionName() in REGEX_FUNCTIONS && invocation.getArguments().firstOrNull() == literal
        }

        /**
         * The same strings as [isRegexArgument], found in FHIRPath text with the lexer alone: a regex function's name, `(`, a string
         * and `,` or `)` (comments and whitespace skipped). Returns the strings' content ranges, without their quotes. Used where
         * the text is not FHIRPath PSI, such as an FSH string, in which the platform does not inject in the injected FHIRPath.
         */
        fun regexArguments(text: CharSequence): List<TextRange> {
            val tokens = ArrayList<Pair<IElementType, TextRange>>()
            val lexer = FhirPathLexerAdapter()
            lexer.start(text)
            while (true) {
                val type = lexer.tokenType ?: break
                if (type != TokenType.WHITE_SPACE && type !in FhirPathTokenSets.COMMENTS) {
                    tokens += type to TextRange(lexer.tokenStart, lexer.tokenEnd)
                }
                lexer.advance()
            }
            val ranges = ArrayList<TextRange>()
            for (i in 0 until tokens.size - 3) {
                val (name, nameRange) = tokens[i]
                if (name != FhirPathTypes.IDENTIFIER && name != FhirPathTypes.DELIMITED_IDENTIFIER) continue
                if (FhirPathText.identifier(nameRange.substring(text.toString())) !in REGEX_FUNCTIONS) continue
                if (tokens[i + 1].first != FhirPathTypes.LPAREN || tokens[i + 2].first != FhirPathTypes.STRING) continue
                if (tokens[i + 3].first != FhirPathTypes.COMMA && tokens[i + 3].first != FhirPathTypes.RPAREN) continue
                val string = tokens[i + 2].second
                ranges += FhirPathText.stringContentRange(string.subSequence(text)).shiftRight(string.startOffset)
            }
            return ranges
        }
    }
}
