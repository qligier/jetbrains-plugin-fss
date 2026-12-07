/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.language.highlighter

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityName
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshParamRuleSetEntity
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshTypes
import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.editor.markup.TextAttributes
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.impl.source.tree.LeafPsiElement

/**
 * The syntax-aware part of FSH highlighting, on top of [FshSyntaxHighlighter]:
 * - keywords and numbers used as names or paths (`* system = …`, `Profile: MS`) are remapped to WORD by the parser,
 *   but the lexer-based highlighter still colors them: their color is reset to [FshSyntaxHighlighter.IDENTIFIER];
 * - entity names (`Profile: MyProfile`) get [FshSyntaxHighlighter.ENTITY_NAME];
 * - the parameters of a parameterized RuleSet, and their `{param}` placeholders in its body, get
 *   [FshSyntaxHighlighter.RULESET_PARAMETER]. The body is kept as raw text by the parser (design D13), since a placeholder can stand
 *   anywhere, even inside a string, a code or a word.
 */
internal class FshHighlightingAnnotator :
    Annotator,
    DumbAware {
    override fun annotate(
        element: PsiElement,
        holder: AnnotationHolder,
    ) {
        when {
            element is FshParamRuleSetEntity -> annotateParameters(element, holder)

            element is FshEntityName -> {
                holder
                    .newSilentAnnotation(HighlightSeverity.INFORMATION)
                    .textAttributes(FshSyntaxHighlighter.ENTITY_NAME)
                    .create()
            }

            element is LeafPsiElement && element.elementType == FshTypes.WORD && isLexedAsNonWord(element.text) -> {
                // Erase the lexer color, then apply the identifier color
                holder
                    .newSilentAnnotation(HighlightSeverity.INFORMATION)
                    .enforcedTextAttributes(TextAttributes.ERASE_MARKER)
                    .create()
                holder
                    .newSilentAnnotation(HighlightSeverity.INFORMATION)
                    .textAttributes(FshSyntaxHighlighter.IDENTIFIER)
                    .create()
            }
        }
    }

    /**
     * Colors the parameters of a RuleSet declaration, then their placeholders in its body. A placeholder is matched as SUSHI does
     * (`{\s*(p1|p2…)\s*}` in MiniFSHImporter): braces around a declared name, with optional whitespace. Other braces (FHIRPath, JSON in
     * strings) are left as they are, and so are placeholders in comments, which SUSHI does not substitute.
     */
    private fun annotateParameters(
        entity: FshParamRuleSetEntity,
        holder: AnnotationHolder,
    ) {
        val parameterList = entity.parameterList
        val parameters = parameterList.parameterList
        if (parameters.isEmpty()) return
        for (parameter in parameters) {
            holder
                .newSilentAnnotation(HighlightSeverity.INFORMATION)
                .range(parameter)
                .textAttributes(FshSyntaxHighlighter.RULESET_PARAMETER)
                .create()
        }

        val names = parameters.mapTo(HashSet()) { it.text }
        val text = entity.text
        val entityStart = entity.textRange.startOffset
        for (match in PLACEHOLDER.findAll(text, parameterList.textRangeInParent.endOffset)) {
            if (match.groupValues[1].trim() !in names) continue
            if (entity.findElementAt(match.range.first) is PsiComment) continue
            holder
                .newSilentAnnotation(HighlightSeverity.INFORMATION)
                .range(TextRange(entityStart + match.range.first, entityStart + match.range.last + 1))
                .textAttributes(FshSyntaxHighlighter.RULESET_PARAMETER)
                .create()
        }
    }

    companion object {
        /** A pair of braces, which is a placeholder if their content, trimmed, is the name of a parameter */
        private val PLACEHOLDER = Regex("""\{([^{}]*)}""")

        /** The texts of the keyword tokens that the parser accepts as names (FshParserUtil.NAME_TOKENS) */
        private val REMAPPABLE_KEYWORDS =
            setOf(
                "from",
                "contains",
                "named",
                "and",
                "or",
                "only",
                "obeys",
                "include",
                "exclude",
                "codes",
                "where",
                "valueset",
                "system",
                "contentReference",
                "true",
                "false",
                "MS",
                "SU",
                "TU",
                "N",
                "D",
            )

        /**
         * Whether the highlighting lexer gives this WORD leaf another token type: a remappable keyword, or a number, date or time. The
         * check on numbers is approximate (any word that starts like a number), which is harmless: resetting a plain word does nothing.
         */
        private fun isLexedAsNonWord(text: String): Boolean {
            if (text in REMAPPABLE_KEYWORDS) return true
            val first = text.firstOrNull() ?: return false
            if (first.isDigit()) return true
            return (first == '+' || first == '-') && text.length > 1 && text[1].isDigit()
        }
    }
}
