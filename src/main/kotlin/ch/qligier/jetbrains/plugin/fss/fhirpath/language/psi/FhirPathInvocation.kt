/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi

import com.intellij.psi.PsiElement

/**
 * A member, a function call or a special variable: every `INVOCATION_EXPR` node (docs/fhirpath-language.md F10), qualified or not.
 * `a.b`, `where(x)`, `a.where(x)` and `$this` are invocations; a call is an invocation with an argument list.
 *
 * Implemented through `implements("invocation_expr")` and [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathInvocationMixin].
 */
interface FhirPathInvocation : PsiElement {
    /** The expression before the `.`, or null for a term (`name`, `where(x)`, `$this`). */
    fun getQualifier(): FhirPathExpr?

    /**
     * The name token: an `IDENTIFIER` (keywords used as names are remapped to it, F4), a `DELIMITED_IDENTIFIER` or a
     * `SPECIAL_VARIABLE`. Null when the name is missing (`a.`).
     */
    fun getNameElement(): PsiElement?

    /**
     * The name, decoded: without backquotes and with escapes decoded (`` `given name` `` is `given name`). A special variable keeps
     * its `$` (`$this`). Null when the name is missing.
     */
    fun getInvokedName(): String?

    /** The name is a `$` variable (`$this`, `$index`, `$total`, or an unknown one, which the lexical check reports). */
    fun isSpecialVariable(): Boolean

    /** There is an argument list, empty or not: `where(x)`, `exists()`. */
    fun isFunctionCall(): Boolean

    /** The function's name when this is a call to a function (not to a special variable), or null. */
    fun getFunctionName(): String? = if (isFunctionCall() && !isSpecialVariable()) getInvokedName() else null

    /**
     * The arguments, in order: each is a [FhirPathExpr], or a [FhirPathSortArgument] for a sort key with a direction
     * (`sort(a desc)`). Empty for a member or a call without arguments; junk between them (F12) is left out.
     */
    fun getArguments(): List<PsiElement>
}
