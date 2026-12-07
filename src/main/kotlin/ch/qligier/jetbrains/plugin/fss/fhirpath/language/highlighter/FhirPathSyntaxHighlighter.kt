/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.highlighter

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexerAdapter
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTokenSets
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import com.intellij.lexer.Lexer
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.openapi.editor.HighlighterColors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.editor.colors.TextAttributesKey.createTextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighter
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.openapi.fileTypes.SyntaxHighlighterFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet

/**
 * Lexical highlighting of FHIRPath, in `.fhirpath` files and inside FSH strings (injection, docs/fhirpath-language.md F14). The
 * lexer alone decides: names that act as keywords only in context (`sort`, `asc`, calendar units) are left to an annotator.
 */
class FhirPathSyntaxHighlighter : SyntaxHighlighterBase() {
    override fun getHighlightingLexer(): Lexer = FhirPathLexerAdapter()

    override fun getTokenHighlights(tokenType: IElementType): Array<TextAttributesKey> = pack(ATTRIBUTES[tokenType])

    companion object {
        @JvmField
        val KEYWORD = createTextAttributesKey("FHIRPATH_KEYWORD", DefaultLanguageHighlighterColors.KEYWORD)

        @JvmField
        val IDENTIFIER = createTextAttributesKey("FHIRPATH_IDENTIFIER", DefaultLanguageHighlighterColors.IDENTIFIER)

        @JvmField
        val ENV_VARIABLE =
            createTextAttributesKey("FHIRPATH_ENV_VARIABLE", DefaultLanguageHighlighterColors.GLOBAL_VARIABLE)

        @JvmField
        val SPECIAL_VARIABLE =
            createTextAttributesKey("FHIRPATH_SPECIAL_VARIABLE", DefaultLanguageHighlighterColors.PREDEFINED_SYMBOL)

        @JvmField
        val STRING = createTextAttributesKey("FHIRPATH_STRING", DefaultLanguageHighlighterColors.STRING)

        @JvmField
        val NUMBER = createTextAttributesKey("FHIRPATH_NUMBER", DefaultLanguageHighlighterColors.NUMBER)

        @JvmField
        val DATE_TIME = createTextAttributesKey("FHIRPATH_DATE_TIME", DefaultLanguageHighlighterColors.CONSTANT)

        @JvmField
        val OPERATOR = createTextAttributesKey("FHIRPATH_OPERATOR", DefaultLanguageHighlighterColors.OPERATION_SIGN)

        @JvmField
        val DOT = createTextAttributesKey("FHIRPATH_DOT", DefaultLanguageHighlighterColors.DOT)

        @JvmField
        val COMMA = createTextAttributesKey("FHIRPATH_COMMA", DefaultLanguageHighlighterColors.COMMA)

        @JvmField
        val PARENTHESES = createTextAttributesKey("FHIRPATH_PARENTHESES", DefaultLanguageHighlighterColors.PARENTHESES)

        @JvmField
        val BRACKETS = createTextAttributesKey("FHIRPATH_BRACKETS", DefaultLanguageHighlighterColors.BRACKETS)

        @JvmField
        val BRACES = createTextAttributesKey("FHIRPATH_BRACES", DefaultLanguageHighlighterColors.BRACES)

        @JvmField
        val LINE_COMMENT =
            createTextAttributesKey("FHIRPATH_LINE_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT)

        @JvmField
        val BLOCK_COMMENT =
            createTextAttributesKey("FHIRPATH_BLOCK_COMMENT", DefaultLanguageHighlighterColors.BLOCK_COMMENT)

        @JvmField
        val BAD_CHARACTER = createTextAttributesKey("FHIRPATH_BAD_CHARACTER", HighlighterColors.BAD_CHARACTER)

        private val OPERATORS =
            TokenSet.create(
                FhirPathTypes.PLUS,
                FhirPathTypes.MINUS,
                FhirPathTypes.STAR,
                FhirPathTypes.SLASH,
                FhirPathTypes.AMP,
                FhirPathTypes.PIPE,
                FhirPathTypes.LT,
                FhirPathTypes.LE,
                FhirPathTypes.GT,
                FhirPathTypes.GE,
                FhirPathTypes.EQ,
                FhirPathTypes.EQUIV,
                FhirPathTypes.NE,
                FhirPathTypes.NEQUIV,
                FhirPathTypes.COLON,
            )

        private val ATTRIBUTES: Map<IElementType, TextAttributesKey> =
            HashMap<IElementType, TextAttributesKey>().apply {
                fillMap(this, FhirPathTokenSets.KEYWORDS, KEYWORD)
                fillMap(this, OPERATORS, OPERATOR)
                fillMap(
                    this,
                    TokenSet.create(FhirPathTypes.INTEGER, FhirPathTypes.DECIMAL, FhirPathTypes.LONG_NUMBER),
                    NUMBER,
                )
                fillMap(
                    this,
                    TokenSet.create(FhirPathTypes.DATE, FhirPathTypes.DATETIME, FhirPathTypes.TIME),
                    DATE_TIME,
                )
                fillMap(this, TokenSet.create(FhirPathTypes.ENV_VARIABLE, FhirPathTypes.PERCENT), ENV_VARIABLE)
                fillMap(this, TokenSet.create(FhirPathTypes.IDENTIFIER, FhirPathTypes.DELIMITED_IDENTIFIER), IDENTIFIER)
                fillMap(this, TokenSet.create(FhirPathTypes.LPAREN, FhirPathTypes.RPAREN), PARENTHESES)
                fillMap(this, TokenSet.create(FhirPathTypes.LBRACKET, FhirPathTypes.RBRACKET), BRACKETS)
                fillMap(this, TokenSet.create(FhirPathTypes.LBRACE, FhirPathTypes.RBRACE), BRACES)
                put(FhirPathTypes.SPECIAL_VARIABLE, SPECIAL_VARIABLE)
                put(FhirPathTypes.STRING, STRING)
                put(FhirPathTypes.DOT, DOT)
                put(FhirPathTypes.COMMA, COMMA)
                put(FhirPathTypes.LINE_COMMENT, LINE_COMMENT)
                put(FhirPathTypes.BLOCK_COMMENT, BLOCK_COMMENT)
                put(TokenType.BAD_CHARACTER, BAD_CHARACTER)
            }

        /** The attribute key of every token type, for tests: null for whitespace only. */
        fun attributesOf(tokenType: IElementType): TextAttributesKey? = ATTRIBUTES[tokenType]
    }
}

class FhirPathSyntaxHighlighterFactory : SyntaxHighlighterFactory() {
    override fun getSyntaxHighlighter(
        project: Project?,
        virtualFile: VirtualFile?,
    ): SyntaxHighlighter = FhirPathSyntaxHighlighter()
}
