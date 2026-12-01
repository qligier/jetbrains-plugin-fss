/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.language.psi.stubs

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshNamedElement
import com.intellij.openapi.project.Project
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.stubs.StringStubIndexExtension
import com.intellij.psi.stubs.StubIndex
import com.intellij.psi.stubs.StubIndexKey

/**
 * Project-wide index of FSH entities by their `Id:` metadata value, as written. Only explicit ids are indexed: an entity without
 * `Id:` has its name as id, which [FshEntityNameIndex] already finds. Registered as a `stubIndex` in plugin.xml.
 *
 * @see [Stub Indexes](https://plugins.jetbrains.com/docs/intellij/stub-indexes.html#stub-indexes)
 */
internal class FshEntityIdIndex : StringStubIndexExtension<FshNamedElement>() {
    override fun getKey(): StubIndexKey<String, FshNamedElement> = KEY

    companion object {
        @JvmField
        val KEY: StubIndexKey<String, FshNamedElement> = StubIndexKey.createIndexKey("fsh.entity.id")

        /** The entities declared with the `Id:` [id] in [scope]. */
        fun find(
            project: Project,
            id: String,
            scope: GlobalSearchScope = GlobalSearchScope.allScope(project),
        ): Collection<FshNamedElement> = StubIndex.getElements(KEY, id, project, scope, FshNamedElement::class.java)
    }
}
