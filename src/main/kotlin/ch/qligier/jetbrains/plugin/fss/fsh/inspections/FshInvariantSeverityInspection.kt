/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.inspections

import ch.qligier.jetbrains.plugin.fss.fsh.FshLanguage
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshAssignmentRule
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshSeverityMetadata
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshValue
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshVisitor
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.util.FshInvariantSeverity
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.LocalQuickFix
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.codeInspection.util.IntentionFamilyName
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.PsiFileFactory
import com.intellij.psi.util.PsiTreeUtil

/**
 * Reports an Invariant severity, in its `Severity:` metadata or in a `* severity =` rule, other than `#error` and `#warning`: the
 * codes of FHIR's constraint-severity value set, which `ElementDefinition.constraint.severity` is bound to (required). A second value
 * of `Severity:` is reported too: SUSHI takes a single code.
 *
 * @see [Code Inspections](https://plugins.jetbrains.com/docs/intellij/code-inspections.html)
 */
class FshInvariantSeverityInspection :
    LocalInspectionTool(),
    DumbAware {
    override fun buildVisitor(
        holder: ProblemsHolder,
        isOnTheFly: Boolean,
    ): PsiElementVisitor =
        object : FshVisitor() {
            override fun visitSeverityMetadata(o: FshSeverityMetadata) = check(o, holder)

            override fun visitAssignmentRule(o: FshAssignmentRule) = check(o, holder)
        }

    private fun check(
        element: PsiElement,
        holder: ProblemsHolder,
    ) {
        val values = FshInvariantSeverity.values(element) ?: return
        values.forEachIndexed { index, value ->
            when {
                index > 0 -> {
                    holder.registerProblem(value, "An invariant has a single severity")
                }

                !FshInvariantSeverity.isValid(value) -> {
                    holder.registerProblem(value, "The severity must be '#error' or '#warning'", *fixes(value))
                }
            }
        }
    }

    /** The code that the value most likely means, or both codes when it means none. */
    private fun fixes(value: FshValue): Array<LocalQuickFix> {
        val codes = FshInvariantSeverity.intendedCode(value)?.let(::listOf) ?: FshInvariantSeverity.CODES
        return codes.map { LocalQuickFix.from(ReplaceSeverityQuickFix(value, it))!! }.toTypedArray()
    }
}

/**
 * Replaces a severity value with `#`[code]. As a ModCommand action, it works on a copy of the file, which gives an accurate preview.
 */
internal class ReplaceSeverityQuickFix(
    value: FshValue,
    private val code: String,
) : PsiUpdateModCommandAction<FshValue>(value) {
    override fun invoke(
        context: ActionContext,
        element: FshValue,
        updater: ModPsiUpdater,
    ) {
        val dummy =
            PsiFileFactory
                .getInstance(context.project())
                .createFileFromText("dummy.fsh", FshLanguage, "Invariant: dummy\nSeverity: #$code\n")
        val newValue = PsiTreeUtil.findChildOfType(dummy, FshValue::class.java) ?: return
        element.replace(newValue)
    }

    override fun getFamilyName(): @IntentionFamilyName String = "Replace the severity"

    override fun getPresentation(
        context: ActionContext,
        element: FshValue,
    ): Presentation = Presentation.of("Replace with '#$code'")
}
