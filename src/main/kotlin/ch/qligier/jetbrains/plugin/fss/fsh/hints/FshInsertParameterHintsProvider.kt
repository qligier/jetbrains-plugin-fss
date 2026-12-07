/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.hints

import ch.qligier.jetbrains.plugin.fss.fsh.documentation.FshInsertExpansion
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshFile
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshInsertRule
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshParamRuleSetEntity
import com.intellij.codeInsight.hints.declarative.HintFormat
import com.intellij.codeInsight.hints.declarative.InlayActionData
import com.intellij.codeInsight.hints.declarative.InlayHintsCollector
import com.intellij.codeInsight.hints.declarative.InlayHintsProvider
import com.intellij.codeInsight.hints.declarative.InlayTreeSink
import com.intellij.codeInsight.hints.declarative.InlineInlayPosition
import com.intellij.codeInsight.hints.declarative.PsiPointerInlayActionNavigationHandler
import com.intellij.codeInsight.hints.declarative.PsiPointerInlayActionPayload
import com.intellij.codeInsight.hints.declarative.SharedBypassCollector
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.DumbService
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.SmartPointerManager

/**
 * Parameter name hints in insert rules: `insert bundleEntry(type = Ingredient, id = Histidinum)`, each argument preceded by the name
 * of its parameter in the RuleSet (Ctrl+click on a hint goes to the parameter). An argument that is already the parameter name, an
 * empty argument and an argument beyond the parameters get no hint. Registered as a `codeInsight.declarativeInlayProvider` in
 * plugin.xml, under Settings | Editor | Inlay Hints | Parameter names.
 *
 * @see [Inlay Hints](https://plugins.jetbrains.com/docs/intellij/inlay-hints.html)
 */
internal class FshInsertParameterHintsProvider : InlayHintsProvider {
    override fun createCollector(
        file: PsiFile,
        editor: Editor,
    ): InlayHintsCollector? = if (file is FshFile && !DumbService.isDumb(file.project)) Collector else null

    private object Collector : SharedBypassCollector {
        override fun collectFromElement(
            element: PsiElement,
            sink: InlayTreeSink,
        ) {
            if (element !is FshInsertRule) return
            val arguments = element.argumentList ?: return
            val ruleSet = FshInsertExpansion.ruleSet(element) as? FshParamRuleSetEntity ?: return
            val parameters = ruleSet.parameterList.parameterList
            for ((argument, parameter) in FshInsertExpansion.argumentSlots(arguments).zip(parameters)) {
                val name = parameter.text
                if (argument == null || argument.text == name) continue
                val navigation =
                    InlayActionData(
                        PsiPointerInlayActionPayload(SmartPointerManager.createPointer(parameter)),
                        PsiPointerInlayActionNavigationHandler.HANDLER_ID,
                    )
                sink.addPresentation(InlineInlayPosition(argument.textRange.startOffset, false), hintFormat = HintFormat.default) {
                    text("$name =", navigation)
                }
            }
        }
    }
}
