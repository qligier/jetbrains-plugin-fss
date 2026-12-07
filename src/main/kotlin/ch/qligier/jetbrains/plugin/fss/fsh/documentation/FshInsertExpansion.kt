/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.documentation

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshArgument
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshArgumentList
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntity
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshFile
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshInsertRule
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshParamRuleSetEntity
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshRule
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshTypes
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiPolyVariantReference
import com.intellij.psi.PsiRecursiveElementWalkingVisitor
import com.intellij.psi.TokenType
import com.intellij.psi.util.PsiTreeUtil

/**
 * An `insert` rule expanded as SUSHI applies it: the rules of the inserted RuleSet, with the arguments in place of the parameters of
 * a parameterized RuleSet.
 *
 * @property ruleSet the inserted RuleSet
 * @property parameters the parameters of a parameterized RuleSet, or null
 * @property arguments the arguments of the insert, or null when it has none
 * @property rules the rules, with their indentation, substituted when there is no [problem]
 * @property problem why SUSHI does not insert the RuleSet, or null
 */
internal class FshInsertExpansion(
    val ruleSet: FshEntity,
    val parameters: List<String>?,
    val arguments: List<String>?,
    val rules: List<String>,
    val problem: String?,
) {
    companion object {
        /** A plain argument escapes `,` and `)` with a backslash */
        private val PLAIN_ESCAPE = Regex("""\\([,)])""")

        /** A bracketed argument only escapes `]],` and `]])`; escaped backslashes are matched to be skipped */
        private val BRACKETED_ESCAPE = Regex("""(]]\s*)\\([,)])|(\\\\)""")

        /** A bracketed argument in a rule: `(` or `,`, then `[[…]]`, then `,` or `)` */
        private val BRACKETED_ZONE = Regex("""(?:,|\()\s*\[\[.+?]]\s*(?=,|\))""")

        /** The expansion of [insert], or null when its RuleSet cannot be found in the project. */
        fun of(insert: FshInsertRule): FshInsertExpansion? {
            val name = insert.ruleSetRef?.text ?: return null
            val ruleSet = ruleSet(insert) ?: return null
            val arguments = insert.argumentList?.let(::arguments)
            val parameters = (ruleSet as? FshParamRuleSetEntity)?.parameterList?.parameterList?.map { it.text }
            val rules = rules(ruleSet)
            val problem =
                when {
                    arguments != null && parameters == null -> {
                        "$name has no parameters, so SUSHI cannot insert it with arguments."
                    }

                    arguments == null && parameters != null -> {
                        "$name expects ${count(parameters.size)} (${parameters.joinToString(", ")}), so SUSHI cannot insert it without."
                    }

                    arguments != null && parameters != null && arguments.size != parameters.size -> {
                        "$name expects ${count(parameters.size)} (${parameters.joinToString(", ")}), not ${arguments.size}."
                    }

                    else -> {
                        null
                    }
                }
            val expanded =
                if (problem == null && parameters != null && arguments != null) {
                    rules.map { substitute(it, parameters, arguments) }
                } else {
                    rules
                }
            return FshInsertExpansion(ruleSet, parameters, arguments, expanded, problem)
        }

        /**
         * The RuleSet that [insert] inserts, or null when the project has none of that name. With arguments, SUSHI looks for a
         * parameterized RuleSet; without, for a RuleSet without parameters: that one is preferred when both exist. In a file that is
         * not indexed (the inlay hints preview, a scratch file), the RuleSets of the same file are used.
         */
        fun ruleSet(insert: FshInsertRule): FshEntity? {
            val reference = insert.ruleSetRef ?: return null
            val candidates =
                reference.references
                    .filterIsInstance<PsiPolyVariantReference>()
                    .flatMap { it.multiResolve(false).toList() }
                    .mapNotNull { it.element as? FshEntity }
                    .ifEmpty {
                        (insert.containingFile as? FshFile)
                            ?.getEntities()
                            .orEmpty()
                            .filterIsInstance<FshEntity>()
                            .filter { it.getEntityKind() == FshEntityKind.RULE_SET && it.name == reference.text }
                    }
            val withArguments = insert.argumentList != null
            return candidates.firstOrNull { (it is FshParamRuleSetEntity) == withArguments } ?: candidates.firstOrNull()
        }

        private fun count(size: Int) = if (size == 1) "1 argument" else "$size arguments"

        /** The rules of a RuleSet, as written but without comments, each with the indentation of its line. */
        fun rules(ruleSet: FshEntity): List<String> {
            val fileText = ruleSet.containingFile.viewProvider.contents
            return PsiTreeUtil.getChildrenOfTypeAsList(ruleSet, FshRule::class.java).map { rule ->
                indentation(fileText, rule.textRange.startOffset) + textWithoutComments(rule).trimEnd()
            }
        }

        /** The blanks before [offset] on its line, or nothing when [offset] does not start the line. */
        private fun indentation(
            text: CharSequence,
            offset: Int,
        ): String {
            var start = offset
            while (start > 0 && (text[start - 1] == ' ' || text[start - 1] == '\t')) start--
            return if (start == 0 || text[start - 1] == '\n' || text[start - 1] == '\r') text.substring(start, offset) else ""
        }

        private fun textWithoutComments(element: PsiElement): String {
            val text = StringBuilder()
            element.accept(
                object : PsiRecursiveElementWalkingVisitor() {
                    override fun visitElement(element: PsiElement) {
                        when {
                            element is PsiComment -> {}
                            element.firstChild == null -> text.append(element.text)
                            else -> super.visitElement(element)
                        }
                    }
                },
            )
            return text.toString()
        }

        /** The values of the arguments, as SUSHI reads them (`parseInsertRuleParams`): an empty argument is an empty value. */
        fun arguments(list: FshArgumentList): List<String> = argumentSlots(list).map { it?.let(::argumentValue).orEmpty() }

        /** The arguments of [list] in order, one per slot between the commas: null for an empty argument (`RS(a, , c)`). */
        fun argumentSlots(list: FshArgumentList): List<FshArgument?> {
            val slots = ArrayList<FshArgument?>()
            var current: FshArgument? = null
            var child = list.firstChild
            while (child != null) {
                if (child is FshArgument) {
                    current = child
                } else if (child.node.elementType == FshTypes.COMMA) {
                    slots += current
                    current = null
                }
                child = child.nextSibling
            }
            slots += current
            return slots
        }

        private fun argumentValue(argument: FshArgument): String {
            val tokens = argument.node.getChildren(null).filter { it.elementType != TokenType.WHITE_SPACE }
            val bracketed = tokens.size == 1 && tokens[0].elementType == FshTypes.ARG_BRACKETED
            return if (bracketed) bracketedValue(argument.text) else plainValue(argument.text)
        }

        /** A plain argument: trimmed, with `\,` and `\)` unescaped. */
        fun plainValue(text: String): String = text.trim().replace(PLAIN_ESCAPE) { it.groupValues[1] }

        /** A `[[…]]` argument: without its brackets, with `]]\,` and `]]\)` unescaped. */
        fun bracketedValue(text: String): String {
            val trimmed = text.trim()
            if (trimmed.length < 4) return trimmed
            return trimmed.substring(2, trimmed.length - 2).replace(BRACKETED_ESCAPE) {
                it.groupValues[1] + it.groupValues[2] + it.groupValues[3]
            }
        }

        /**
         * A rule of a parameterized RuleSet with each `{param}` (or `{ param }`) replaced by its value, as SUSHI's MiniFSHImporter
         * does. In an insert rule, a value goes into a `[[…]]` argument with its `]],` and `]])` escaped, and `[[{param}]]` becomes a
         * bracketed argument. Braces around anything else than a parameter are kept.
         */
        fun substitute(
            rule: String,
            parameters: List<String>,
            values: List<String>,
        ): String {
            if (parameters.isEmpty()) return rule
            val names = parameters.joinToString("|") { Regex.escape(it) }
            val parts = rule.trimStart().removePrefix("*").trim().split(Regex("\\s+"))
            val isInsert = (parts[0] == "insert" && parts.size > 1) || parts.getOrNull(1) == "insert"
            if (!isInsert) {
                return Regex("""\{\s*($names)\s*}""").replace(rule) { values[parameters.indexOf(it.groupValues[1])] }
            }
            val zones = BRACKETED_ZONE.findAll(rule).map { it.range }.toList()
            return Regex("""\[\[\{\s*($names)\s*}]]|\{\s*($names)\s*}""").replace(rule) { match ->
                if (match.value.startsWith('[')) {
                    "[[" + escapeBrackets(values[parameters.indexOf(match.groupValues[1])]) + "]]"
                } else {
                    val value = values[parameters.indexOf(match.groupValues[2])]
                    val start = match.range.first
                    if (zones.any { start > it.first && start <= it.last }) escapeBrackets(value) else value
                }
            }
        }

        private fun escapeBrackets(value: String) = value.replace("]],", "]]\\,").replace("]])", "]]\\)")
    }
}
