/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi

import com.intellij.psi.PsiElement

/** The kinds of literals (spec §1.5 to §1.7; the 3.x long numbers). */
enum class FhirPathLiteralKind {
    STRING,
    BOOLEAN,
    INTEGER,

    /** `5L` (3.x) */
    LONG,
    DECIMAL,

    /** `@2015-02-04` */
    DATE,

    /** `@2015-02-04T14:34:28Z`, `@2015T` */
    DATETIME,

    /** `@T14:34:28` */
    TIME,

    /** A number with a UCUM unit: `4 'mg'` */
    QUANTITY,

    /** A number with a calendar unit: `4 days`, `1 year` */
    CALENDAR_DURATION,

    /** `{}` */
    EMPTY,
}

/**
 * A literal: every `LITERAL_EXPR` and `QUANTITY_EXPR` node (docs/fhirpath-language.md F6, F10).
 *
 * Implemented through `implements("literal_expr|quantity_expr")` and
 * [ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathLiteralMixin].
 */
interface FhirPathLiteral : PsiElement {
    /** The kind, or null for a node without its token (which the parser does not make). */
    fun getLiteralKind(): FhirPathLiteralKind?

    /** A string literal's value: without its quotes and with its escapes decoded. Null for other literals. */
    fun getStringValue(): String?

    /** A quantity's unit: the UCUM string's value (`mg`), or the calendar word (`days`). Null for other literals. */
    fun getQuantityUnit(): String?
}
