/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi

import com.intellij.psi.tree.TokenSet

object FhirPathTokenSets {
    @JvmField
    val COMMENTS: TokenSet = TokenSet.create(FhirPathTypes.LINE_COMMENT, FhirPathTypes.BLOCK_COMMENT)

    @JvmField
    val STRINGS: TokenSet = TokenSet.create(FhirPathTypes.STRING)

    /** The 12 reserved words (docs/fhirpath-language.md F3). After `.`, the lexer returns them as `IDENTIFIER` (F4). */
    @JvmField
    val KEYWORDS: TokenSet =
        TokenSet.create(
            FhirPathTypes.KW_AND,
            FhirPathTypes.KW_OR,
            FhirPathTypes.KW_XOR,
            FhirPathTypes.KW_IMPLIES,
            FhirPathTypes.KW_DIV,
            FhirPathTypes.KW_MOD,
            FhirPathTypes.KW_IS,
            FhirPathTypes.KW_AS,
            FhirPathTypes.KW_IN,
            FhirPathTypes.KW_CONTAINS,
            FhirPathTypes.KW_TRUE,
            FhirPathTypes.KW_FALSE,
        )

    /** Numbers, dates and times. */
    @JvmField
    val LITERALS: TokenSet =
        TokenSet.create(
            FhirPathTypes.INTEGER,
            FhirPathTypes.DECIMAL,
            FhirPathTypes.LONG_NUMBER,
            FhirPathTypes.DATE,
            FhirPathTypes.DATETIME,
            FhirPathTypes.TIME,
        )

    @JvmField
    val VARIABLES: TokenSet =
        TokenSet.create(FhirPathTypes.ENV_VARIABLE, FhirPathTypes.SPECIAL_VARIABLE, FhirPathTypes.PERCENT)
}
