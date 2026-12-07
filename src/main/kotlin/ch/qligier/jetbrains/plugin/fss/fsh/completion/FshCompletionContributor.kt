/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.completion

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshValue
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.util.FshCodedMetadata
import com.intellij.codeInsight.completion.CompletionContributor
import com.intellij.codeInsight.completion.CompletionParameters
import com.intellij.codeInsight.completion.CompletionProvider
import com.intellij.codeInsight.completion.CompletionResultSet
import com.intellij.codeInsight.completion.CompletionType
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.openapi.project.DumbAware
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.util.parentOfType
import com.intellij.util.ProcessingContext

/**
 * Completion in FSH files. Registered as a `completion.contributor` for FSH in plugin.xml.
 *
 * @see [Completion Contributor](https://plugins.jetbrains.com/docs/intellij/completion-contributor.html)
 */
internal class FshCompletionContributor :
    CompletionContributor(),
    DumbAware {
    init {
        extend(CompletionType.BASIC, PlatformPatterns.psiElement(), FshCodedMetadataCompletionProvider)
    }
}

/**
 * Completes the properties whose value is one code of a fixed list ([FshCodedMetadata]): the severity of an Invariant (`#error`,
 * `#warning`) and the usage of an Instance (`#example`, `#definition`, `#inline`). The codes match with or without the `#` typed
 * (`Severity: err`).
 */
internal object FshCodedMetadataCompletionProvider : CompletionProvider<CompletionParameters>() {
    /** A code being typed: an optional `#` and letters. Anything else (a string, a system before the `#`) gets no completion. */
    private val PREFIX = Regex("#?[A-Za-z]*")

    override fun addCompletions(
        parameters: CompletionParameters,
        context: ProcessingContext,
        result: CompletionResultSet,
    ) {
        val position = parameters.position
        val value = position.parentOfType<FshValue>() ?: return
        val metadata = FshCodedMetadata.of(value) ?: return
        // The whole token up to the caret, `#` included, so that it is replaced by the code
        val end = (parameters.offset - position.textRange.startOffset).coerceIn(0, position.textLength)
        val prefix = position.text.substring(0, end)
        if (!PREFIX.matches(prefix)) return

        val codes = result.withPrefixMatcher(prefix)
        for (code in metadata.codes) {
            codes.addElement(LookupElementBuilder.create("#$code").withLookupString(code))
        }
    }
}
