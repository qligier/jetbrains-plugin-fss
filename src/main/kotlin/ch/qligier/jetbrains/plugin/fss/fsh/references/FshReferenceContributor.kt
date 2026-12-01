/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.references

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.*
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.ALIAS
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.CODE_SYSTEM
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.EXTENSION
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.INSTANCE
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.INVARIANT
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.LOGICAL
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.PROFILE
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.RESOURCE
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.RULE_SET
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind.VALUE_SET
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.impl.FshReferenceHostMixin
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.util.FshText
import com.intellij.openapi.util.TextRange
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiReference
import com.intellij.psi.PsiReferenceContributor
import com.intellij.psi.PsiReferenceProvider
import com.intellij.psi.PsiReferenceRegistrar
import com.intellij.util.ProcessingContext

/**
 * Contributes the [FshEntityReference]s of the nodes that host references ([FshReferenceHostMixin]). Registered as a
 * `psi.referenceContributor` for FSH in plugin.xml.
 *
 * @see [PSI References](https://plugins.jetbrains.com/docs/intellij/psi-references.html#contributed-references)
 * @see [Reference Contributor](https://plugins.jetbrains.com/docs/intellij/reference-contributor.html)
 */
internal class FshReferenceContributor : PsiReferenceContributor() {
    override fun registerReferenceProviders(registrar: PsiReferenceRegistrar) {
        registrar.registerReferenceProvider(
            PlatformPatterns.psiElement(FshReferenceHostMixin::class.java),
            FshEntityReferenceProvider,
        )
    }
}

/**
 * The references of each host node, with the kinds of entity that SUSHI looks for at that position. An Alias comes first wherever
 * SUSHI replaces aliases (everywhere but `obeys` and `insert`), since SUSHI replaces them before looking for entities.
 *
 * Names are referenced without their `|version` suffix (`Canonical(MyValueSet|1.0.0)`). Alias values and `contentReference` targets
 * are URLs or element paths, not entity names: they have no references.
 */
internal object FshEntityReferenceProvider : PsiReferenceProvider() {
    private val VALUE_SETS = listOf(ALIAS, VALUE_SET)
    private val CODE_SYSTEMS = listOf(ALIAS, CODE_SYSTEM)
    private val EXTENSIONS = listOf(ALIAS, EXTENSION)
    private val INSTANCES = listOf(ALIAS, INSTANCE)
    private val INVARIANTS = listOf(INVARIANT)
    private val RULE_SETS = listOf(RULE_SET)
    private val ALIASES = listOf(ALIAS)

    /** Structure definitions: `Parent:`, `InstanceOf:` and `Source:` values, `only` and add-element types, `Canonical(…)` types. */
    private val STRUCTURES = listOf(ALIAS, PROFILE, EXTENSION, LOGICAL, RESOURCE)

    /** `Reference(…)` types: resources, their profiles, and logical models. */
    private val REFERENCE_TYPES = listOf(ALIAS, PROFILE, LOGICAL, RESOURCE)

    /** `Canonical(…)` values: any entity with a canonical URL, in the order SUSHI's tank tries them. */
    private val CANONICALS = listOf(ALIAS, PROFILE, EXTENSION, LOGICAL, RESOURCE, VALUE_SET, CODE_SYSTEM, INSTANCE)

    /** Elements whose slices are extensions, which SUSHI finds by slice name. */
    private val EXTENSION_ELEMENTS = setOf("extension", "modifierExtension")

    override fun getReferencesByElement(
        element: PsiElement,
        context: ProcessingContext,
    ): Array<PsiReference> = references(element).toTypedArray()

    fun references(element: PsiElement): List<PsiReference> =
        when (element) {
            is FshNameRef -> nameRefKinds(element)?.let { whole(element, it) }
            is FshValueSetRef -> whole(element, VALUE_SETS)
            is FshSystemRef -> whole(element, CODE_SYSTEMS)
            is FshInvariantRef -> whole(element, INVARIANTS)
            is FshRuleSetRef -> whole(element, RULE_SETS)
            is FshExtensionRef -> whole(element, EXTENSIONS)
            // `Reference(…)` and `Canonical(…)` types: their targets are the references
            is FshTypeRef -> if (element.referenceType == null && element.canonicalType == null) whole(element, STRUCTURES) else null
            is FshReferenceTarget -> targetKinds(element)?.let { whole(element, it) }
            is FshSliceName -> if (isExtensionSlice(element)) whole(element, EXTENSIONS) else null
            is FshContextItem -> contextItem(element)
            is FshCodeValue, is FshCodes -> codeSystems(element)
            is FshPath -> pathBrackets(element)
            else -> null
        } ?: emptyList()

    /** A name value: an Instance (or an Alias) in rules, a structure definition in `Parent:`, `InstanceOf:` and `Source:`. */
    private fun nameRefKinds(element: FshNameRef): List<FshEntityKind>? {
        val value = element.parent as? FshValue ?: return null
        return when (val owner = value.parent) {
            is FshParentMetadata -> parentKinds(owner.parent as? FshNamedElement)
            is FshInstanceOfMetadata, is FshSourceMetadata -> STRUCTURES
            is FshAssignmentRule, is FshCaretValueRule -> INSTANCES
            else -> null
        }
    }

    /** The parent of a structure definition: one of its own kind first (an Extension's parent is usually an Extension). */
    private fun parentKinds(entity: FshNamedElement?): List<FshEntityKind> {
        val kind = entity?.getEntityKind()?.takeIf { it in STRUCTURES } ?: return STRUCTURES
        return (listOf(ALIAS, kind) + STRUCTURES).distinct()
    }

    private fun targetKinds(element: FshReferenceTarget): List<FshEntityKind>? =
        when (element.parent) {
            is FshReferenceValue -> INSTANCES
            is FshReferenceType -> REFERENCE_TYPES
            is FshCanonicalValue -> CANONICALS
            is FshCanonicalType -> STRUCTURES
            else -> null
        }

    /** `* extension contains MyExtension 0..1`: the slice name is the extension (unlike in `X named slice`). */
    private fun isExtensionSlice(element: FshSliceName): Boolean {
        val item = element.parent as? FshContainsItem ?: return false
        if (item.extensionRef != null) return false
        val path = (item.parent as? FshContainsRule)?.path ?: return false
        val last = FshText.pathSegments(path.text).lastOrNull() ?: return false
        return last.base.substring(path.text) in EXTENSION_ELEMENTS
    }

    /** An unquoted `Context:` item names an extension (`MyExtension`, maybe with a glued comma) or an element (`url#path`). */
    private fun contextItem(element: FshContextItem): List<PsiReference> {
        if (element.node.firstChildNode?.elementType == FshTypes.STRING) return emptyList() // A FHIRPath expression
        val text = element.text
        var end = if (text.endsWith(',')) text.length - 1 else text.length
        val hash = text.indexOf('#')
        if (hash in 0 until end) end = hash
        return listOfNotNull(reference(element, TextRange(0, end), EXTENSIONS))
    }

    /** The system part of each `CODE` token (`$sct#123`, `MyCodeSystem|1.0#code`): an Alias or a CodeSystem. */
    private fun codeSystems(element: PsiElement): List<PsiReference> {
        val references = ArrayList<PsiReference>()
        var child = element.node.firstChildNode
        while (child != null) {
            if (child.elementType == FshTypes.CODE) {
                val system = FshText.codeParts(child.text).system
                if (system != null) reference(element, system.shiftRight(child.startOffsetInParent), CODE_SYSTEMS)?.let(references::add)
            }
            child = child.treeNext
        }
        return references
    }

    /**
     * The bracket contents of a path: extensions by slice name in `extension[MyExtension]` (as SUSHI finds them when no slice has
     * that name), and Aliases (`extension[$myExtension]`). Indexes (`[0]`, `[+]`, `[=]`) and other slice names have none.
     */
    private fun pathBrackets(element: FshPath): List<PsiReference> {
        val text = element.text
        val references = ArrayList<PsiReference>()
        for (segment in FshText.pathSegments(text)) {
            val inExtension = segment.base.substring(text) in EXTENSION_ELEMENTS
            for (bracket in segment.brackets) {
                val content = bracket.substring(text)
                if (content == "+" || content == "=" || content.all(Char::isDigit)) continue
                if (!inExtension && !content.startsWith('$')) continue
                reference(element, bracket, if (inExtension) EXTENSIONS else ALIASES)?.let(references::add)
            }
        }
        return references
    }

    private fun whole(
        element: PsiElement,
        kinds: List<FshEntityKind>,
    ): List<PsiReference> = listOfNotNull(reference(element, TextRange(0, element.textLength), kinds))

    /** A reference on [range] of [element], without its `|version` suffix, or null when no name is left. */
    private fun reference(
        element: PsiElement,
        range: TextRange,
        kinds: List<FshEntityKind>,
    ): PsiReference? {
        val bar = element.text.indexOf('|', range.startOffset)
        val end = if (bar in range.startOffset until range.endOffset) bar else range.endOffset
        return if (end > range.startOffset) FshEntityReference(element, TextRange(range.startOffset, end), kinds) else null
    }
}
