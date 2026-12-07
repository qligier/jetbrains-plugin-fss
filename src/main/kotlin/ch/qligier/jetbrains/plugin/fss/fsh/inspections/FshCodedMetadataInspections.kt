/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.inspections

import ch.qligier.jetbrains.plugin.fss.fsh.FshLanguage
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshValue
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.util.FshCodedMetadata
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
 * Base class of the inspections of [FshCodedMetadata]: reports a value other than the valid codes, with a quick fix to replace it,
 * and a second value of the metadata (SUSHI takes a single code). One inspection per property, so that each can be disabled.
 *
 * @see [Code Inspections](https://plugins.jetbrains.com/docs/intellij/code-inspections.html)
 */
abstract class FshCodedMetadataInspection(
    private val metadata: FshCodedMetadata,
) : LocalInspectionTool(),
    DumbAware {
    override fun buildVisitor(
        holder: ProblemsHolder,
        isOnTheFly: Boolean,
    ): PsiElementVisitor =
        object : PsiElementVisitor() {
            override fun visitElement(element: PsiElement) = check(element, holder)
        }

    private fun check(
        element: PsiElement,
        holder: ProblemsHolder,
    ) {
        val values = metadata.valuesOf(element) ?: return
        values.forEachIndexed { index, value ->
            when {
                index > 0 -> holder.registerProblem(value, metadata.singleMessage)
                !metadata.isValid(value) -> holder.registerProblem(value, metadata.invalidMessage, *fixes(value))
            }
        }
    }

    /** The code that the value most likely means, or every code when it means none. */
    private fun fixes(value: FshValue): Array<LocalQuickFix> {
        val codes = metadata.intendedCode(value)?.let(::listOf) ?: metadata.codes
        return codes.map { LocalQuickFix.from(ReplaceCodeQuickFix(value, it))!! }.toTypedArray()
    }
}

/**
 * Reports an Invariant severity, in its `Severity:` metadata or in a `* severity =` rule, other than `#error` and `#warning`: the
 * codes of FHIR's constraint-severity value set, which `ElementDefinition.constraint.severity` is bound to (required).
 */
class FshInvariantSeverityInspection : FshCodedMetadataInspection(FshCodedMetadata.INVARIANT_SEVERITY)

/** Reports an Instance `Usage:` other than `#example`, `#definition` and `#inline`, the usages SUSHI knows. */
class FshInstanceUsageInspection : FshCodedMetadataInspection(FshCodedMetadata.INSTANCE_USAGE)

/**
 * Replaces a value with the code `#`[code]. As a ModCommand action, it works on a copy of the file, which gives an accurate preview.
 */
internal class ReplaceCodeQuickFix(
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
                .createFileFromText("dummy.fsh", FshLanguage, "Instance: dummy\nUsage: #$code\n")
        val newValue = PsiTreeUtil.findChildOfType(dummy, FshValue::class.java) ?: return
        element.replace(newValue)
    }

    override fun getFamilyName(): @IntentionFamilyName String = "Replace the code"

    override fun getPresentation(
        context: ActionContext,
        element: FshValue,
    ): Presentation = Presentation.of("Replace with '#$code'")
}
