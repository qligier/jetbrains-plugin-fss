/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.language.psi.stubs

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshEntityKind
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshNamedElement
import com.intellij.openapi.project.Project
import com.intellij.psi.search.GlobalSearchScope
import java.util.EnumSet

/**
 * Finds the entities that a name refers to, through the stub indexes (no file is parsed), the way SUSHI's `FSHTank.fish` does:
 * an entity matches by name, or by `Id:` for the kinds that have one, and the kinds are tried in order, so the first kind with a
 * match wins. SUSHI's third way, the canonical URL, needs the `canonical` of `sushi-config.yaml` and is not supported.
 *
 * @see [Accessing Stub Indexes](https://plugins.jetbrains.com/docs/intellij/stub-indexes.html#accessing-stub-indexes)
 */
internal object FshEntityLookup {
    /** The kinds that SUSHI also finds by id (`Id:`, or the name when there is none). */
    private val KINDS_WITH_ID: Set<FshEntityKind> =
        EnumSet.of(
            FshEntityKind.PROFILE,
            FshEntityKind.EXTENSION,
            FshEntityKind.LOGICAL,
            FshEntityKind.RESOURCE,
            FshEntityKind.INSTANCE,
            FshEntityKind.VALUE_SET,
            FshEntityKind.CODE_SYSTEM,
        )

    /**
     * The entities of the first kind in [kinds] that has an entity named [nameOrId] (or with that id); several only when the
     * project declares the same name more than once (which SUSHI reports).
     */
    fun find(
        project: Project,
        nameOrId: String,
        kinds: List<FshEntityKind>,
        scope: GlobalSearchScope = GlobalSearchScope.allScope(project),
    ): List<FshNamedElement> {
        if (nameOrId.isEmpty() || kinds.isEmpty()) return emptyList()
        val candidates = LinkedHashSet<FshNamedElement>()
        candidates += FshEntityNameIndex.find(project, nameOrId, scope)
        FshEntityIdIndex.find(project, nameOrId, scope).filterTo(candidates) { it.getEntityKind() in KINDS_WITH_ID }
        if (candidates.isEmpty()) return emptyList()
        for (kind in kinds) {
            val matches = candidates.filter { it.getEntityKind() == kind }
            if (matches.isNotEmpty()) return matches
        }
        return emptyList()
    }
}
