/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.documentation

import ch.qligier.jetbrains.plugin.fss.common.FssIcons
import ch.qligier.jetbrains.plugin.fss.fsh.FshLanguage
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshFile
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshInsertRule
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshTypes
import com.intellij.lang.documentation.DocumentationMarkup
import com.intellij.model.Pointer
import com.intellij.openapi.editor.richcopy.HtmlSyntaxInfoUtil
import com.intellij.openapi.project.DumbService
import com.intellij.openapi.util.text.StringUtil
import com.intellij.platform.backend.documentation.DocumentationResult
import com.intellij.platform.backend.documentation.DocumentationTarget
import com.intellij.platform.backend.documentation.DocumentationTargetProvider
import com.intellij.platform.backend.presentation.TargetPresentation
import com.intellij.psi.PsiFile
import com.intellij.psi.SmartPointerManager
import com.intellij.psi.util.parentOfType

/**
 * The documentation of an `insert` rule (on hover, or with Quick Documentation): the rules it inserts, with the arguments in place of
 * the parameters. It covers the rule from its `insert` keyword to its last argument. Registered as a
 * `platform.backend.documentation.targetProvider` in plugin.xml.
 *
 * @see [Documentation](https://plugins.jetbrains.com/docs/intellij/documentation.html)
 */
internal class FshInsertDocumentationTargetProvider : DocumentationTargetProvider {
    override fun documentationTargets(
        file: PsiFile,
        offset: Int,
    ): List<DocumentationTarget> {
        if (file !is FshFile || DumbService.isDumb(file.project)) return emptyList()
        val insert = file.findElementAt(offset)?.parentOfType<FshInsertRule>(withSelf = true) ?: return emptyList()
        val keyword = insert.node.findChildByType(FshTypes.KW_INSERT) ?: return emptyList()
        if (offset < keyword.startOffset || FshInsertExpansion.of(insert) == null) return emptyList()
        return listOf(FshInsertDocumentationTarget(insert))
    }
}

/**
 * The documentation of one `insert` rule. Its hint (Ctrl+hover) is the declaration of the RuleSet; its documentation adds the
 * inserted rules, highlighted as FSH.
 */
internal class FshInsertDocumentationTarget(
    private val insert: FshInsertRule,
) : DocumentationTarget {
    override fun createPointer(): Pointer<out DocumentationTarget> {
        val pointer = SmartPointerManager.createPointer(insert)
        return Pointer { pointer.element?.let(::FshInsertDocumentationTarget) }
    }

    override fun computePresentation(): TargetPresentation =
        TargetPresentation
            .builder(insert.ruleSetRef?.text ?: "insert")
            .icon(FssIcons.FSH_RULESET)
            .presentation()

    override fun computeDocumentationHint(): String? {
        val expansion = FshInsertExpansion.of(insert) ?: return null
        return StringBuilder().code(expansion.signature()).toString()
    }

    override fun computeDocumentation(): DocumentationResult? = render()?.let(DocumentationResult::documentation)

    /** Appends FSH code, colored by the FSH lexer with the editor's color scheme */
    private fun StringBuilder.code(code: String): StringBuilder =
        HtmlSyntaxInfoUtil.appendHighlightedByLexerAndEncodedAsHtmlCodeSnippet(this, insert.project, FshLanguage, code, 1f)

    /** The declaration of the RuleSet: `RuleSet: Name(p1, p2)` */
    private fun FshInsertExpansion.signature(): String {
        val name = ruleSet.name ?: insert.ruleSetRef?.text.orEmpty()
        return "RuleSet: $name" + parameters?.joinToString(", ", "(", ")").orEmpty()
    }

    /** The declaration of the RuleSet, the rules it inserts and the file that declares it, or null when it cannot be found. */
    fun render(): String? {
        val expansion = FshInsertExpansion.of(insert) ?: return null
        val html = StringBuilder()
        html.append(DocumentationMarkup.DEFINITION_START).code(expansion.signature()).append(DocumentationMarkup.DEFINITION_END)
        html.append(DocumentationMarkup.CONTENT_START)
        val context = insertContext()
        if (context.isNotEmpty()) html.append("<p>Inserted at <code>").append(StringUtil.escapeXmlEntities(context)).append("</code>.</p>")
        expansion.problem?.let { html.append("<p>").append(StringUtil.escapeXmlEntities(it)).append("</p>") }
        if (expansion.rules.isEmpty()) {
            html.append("<p>The RuleSet has no rules.</p>")
        } else {
            html.append("<pre>").code(expansion.rules.joinToString("\n")).append("</pre>")
        }
        html.append(DocumentationMarkup.CONTENT_END)
        html
            .append(DocumentationMarkup.SECTIONS_START)
            .append(DocumentationMarkup.SECTION_HEADER_START)
            .append("Declared in:")
            .append(DocumentationMarkup.SECTION_SEPARATOR)
            .append("<p>")
            .append(StringUtil.escapeXmlEntities(expansion.ruleSet.containingFile.name))
            .append(DocumentationMarkup.SECTION_END)
            .append("</tr>")
            .append(DocumentationMarkup.SECTIONS_END)
        return html.toString()
    }

    /** What the rules are inserted at: the path (`* item insert …`) or the code (`* #code insert …`), or nothing. */
    private fun insertContext(): String {
        val keyword = insert.node.findChildByType(FshTypes.KW_INSERT) ?: return ""
        val star = insert.node.findChildByType(FshTypes.STAR) ?: return ""
        return insert.containingFile.viewProvider.contents
            .subSequence(star.textRange.endOffset, keyword.startOffset)
            .toString()
            .trim()
    }
}
