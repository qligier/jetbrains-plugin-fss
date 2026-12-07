/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser

import ch.qligier.jetbrains.plugin.fss.fhirpath.FhirPathFile
import ch.qligier.jetbrains.plugin.fss.fhirpath.FhirPathLanguage
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexerAdapter
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTokenSets
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import com.intellij.lang.ASTNode
import com.intellij.lang.ParserDefinition
import com.intellij.lang.PsiParser
import com.intellij.lexer.Lexer
import com.intellij.openapi.project.Project
import com.intellij.psi.FileViewProvider
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.TokenSet

class FhirPathParserDefinition : ParserDefinition {
    override fun createLexer(project: Project?): Lexer = FhirPathLexerAdapter()

    override fun createParser(project: Project?): PsiParser = FhirPathParser()

    override fun getFileNodeType(): IFileElementType = FILE

    override fun getCommentTokens(): TokenSet = FhirPathTokenSets.COMMENTS

    override fun getStringLiteralElements(): TokenSet = FhirPathTokenSets.STRINGS

    override fun createElement(node: ASTNode): PsiElement = FhirPathTypes.Factory.createElement(node)

    override fun createFile(viewProvider: FileViewProvider): PsiFile = FhirPathFile(viewProvider)

    companion object {
        @JvmField
        val FILE: IFileElementType = IFileElementType(FhirPathLanguage)
    }
}
