/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.publicationrequest

import com.intellij.codeInspection.LocalQuickFix
import com.intellij.codeInspection.util.IntentionFamilyName
import com.intellij.json.JsonElementTypes
import com.intellij.json.psi.JsonElementGenerator
import com.intellij.json.psi.JsonObject
import com.intellij.json.psi.JsonProperty
import com.intellij.json.psi.JsonPsiUtil
import com.intellij.json.psi.JsonStringLiteral
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.psi.util.PsiTreeUtil

/** Adds the property [name] with an empty string value, and puts the caret in it. */
internal class AddJsonPropertyQuickFix(
    json: JsonObject,
    private val name: String,
) : PsiUpdateModCommandAction<JsonObject>(json) {
    override fun invoke(
        context: ActionContext,
        element: JsonObject,
        updater: ModPsiUpdater,
    ) {
        val property = JsonElementGenerator(context.project()).createProperty(name, "\"\"")
        val added = JsonPsiUtil.addProperty(element, property, false)
        CodeStyleManager.getInstance(context.project()).reformatNewlyAddedElement(element.node, added.node)
        element.findProperty(name)?.value?.let { updater.moveCaretTo(it.textRange.startOffset + 1) }
    }

    override fun getFamilyName(): @IntentionFamilyName String = "Add property"

    override fun getPresentation(
        context: ActionContext,
        element: JsonObject,
    ): Presentation = Presentation.of("Add property '$name'")
}

/** Removes the property, with the comma that separates it from the others. */
internal class RemoveJsonPropertyQuickFix(
    property: JsonProperty,
) : PsiUpdateModCommandAction<JsonProperty>(property) {
    private val name = property.name

    override fun invoke(
        context: ActionContext,
        element: JsonProperty,
        updater: ModPsiUpdater,
    ) {
        val parent = element.parent
        val next = PsiTreeUtil.skipWhitespacesAndCommentsForward(element)
        if (next.isComma()) {
            // `"a": 1, "b": 2` -> `"b": 2`: the comma and the white space after it go too
            val end = next!!.nextSibling as? PsiWhiteSpace ?: next
            parent.deleteChildRange(element, end)
            return
        }
        val previous = PsiTreeUtil.skipWhitespacesAndCommentsBackward(element)
        if (previous.isComma()) {
            // The last property: `"a": 1, "b": 2` -> `"a": 1`
            parent.deleteChildRange(previous!!, element)
            return
        }
        element.delete()
    }

    private fun PsiElement?.isComma(): Boolean = this?.node?.elementType == JsonElementTypes.COMMA

    override fun getFamilyName(): @IntentionFamilyName String = "Remove property"

    override fun getPresentation(
        context: ActionContext,
        element: JsonProperty,
    ): Presentation = Presentation.of("Remove property '$name'")
}

/** Replaces the string value of the property with [value]. */
internal class ReplaceJsonStringValueQuickFix(
    property: JsonProperty,
    private val value: String,
) : PsiUpdateModCommandAction<JsonProperty>(property) {
    override fun invoke(
        context: ActionContext,
        element: JsonProperty,
        updater: ModPsiUpdater,
    ) {
        val current = element.value as? JsonStringLiteral ?: return
        // The generator escapes the value
        current.replace(JsonElementGenerator(context.project()).createStringLiteral(value))
    }

    override fun getFamilyName(): @IntentionFamilyName String = "Replace the value"

    override fun getPresentation(
        context: ActionContext,
        element: JsonProperty,
    ): Presentation = Presentation.of("Replace with '$value'")
}

/** Wraps a ModCommand action so it can be passed to `ProblemsHolder.registerProblem`. */
internal fun PsiUpdateModCommandAction<*>.toQuickFix(): LocalQuickFix = LocalQuickFix.from(this)!!
