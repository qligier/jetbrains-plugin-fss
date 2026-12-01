/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.references

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.stubs.FshEntityLookup
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementResolveResult
import com.intellij.psi.PsiPolyVariantReferenceBase
import com.intellij.psi.ResolveResult
import com.intellij.psi.impl.source.resolve.ResolveCache

/**
 * A reference from a name in FSH text (an entity name or id, or an Alias) to the entity it designates, found project-wide through
 * the stub indexes. The position of the name decides the [kinds] it can refer to, in SUSHI's order: the first kind with a match
 * wins (see [FshEntityLookup]).
 *
 * Soft: most names are not entities of the project (FHIR core types, URLs, entities of dependencies), so an unresolved name is
 * not an error.
 *
 * @property kinds the kinds of entity the name can refer to, by priority
 * @see [References and Resolve](https://plugins.jetbrains.com/docs/intellij/references-and-resolve.html#resolving-to-multiple-targets)
 * @see [PSI References](https://plugins.jetbrains.com/docs/intellij/psi-references.html#references-with-optional-or-multiple-resolve-results)
 */
class FshEntityReference(
    element: PsiElement,
    rangeInElement: TextRange,
    val kinds: List<FshEntityKind>,
) : PsiPolyVariantReferenceBase<PsiElement>(element, rangeInElement, true) {
    override fun multiResolve(incompleteCode: Boolean): Array<ResolveResult> =
        ResolveCache.getInstance(element.project).resolveWithCaching(this, Resolver, false, incompleteCode)

    override fun toString(): String = "FshEntityReference($value -> $kinds)"

    private object Resolver : ResolveCache.PolyVariantResolver<FshEntityReference> {
        override fun resolve(
            reference: FshEntityReference,
            incompleteCode: Boolean,
        ): Array<ResolveResult> =
            PsiElementResolveResult.createResults(
                FshEntityLookup.find(reference.element.project, reference.value, reference.kinds),
            )
    }
}
