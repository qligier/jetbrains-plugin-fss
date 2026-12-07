/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexicalChecks
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import com.intellij.lang.PsiBuilder
import com.intellij.lang.parser.GeneratedParserUtilBase
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet

/**
 * Hand-written parsing helpers used as external rules by the generated FHIRPath parser (`parserUtilClass`). Decisions:
 * docs/fhirpath-language.md F4, F11 and F12.
 */
object FhirPathParserUtil : GeneratedParserUtilBase() {
    /** Reserved words that the spec grammar also accepts as names (`identifier`), for example `is(T)` or `contains('x')`. */
    private val KEYWORD_NAMES =
        TokenSet.create(FhirPathTypes.KW_IS, FhirPathTypes.KW_AS, FhirPathTypes.KW_IN, FhirPathTypes.KW_CONTAINS)

    /** The units of a time-valued quantity (`dateTimePrecision` and `pluralDateTimePrecision` in the spec grammar). */
    private val CALENDAR_UNITS =
        setOf("year", "month", "week", "day", "hour", "minute", "second", "millisecond")
            .flatMap { listOf(it, it + "s") }
            .toSet()

    private val SORT_DIRECTIONS = setOf("asc", "desc")

    private val OPENERS = TokenSet.create(FhirPathTypes.LPAREN, FhirPathTypes.LBRACKET, FhirPathTypes.LBRACE)
    private val CLOSERS = TokenSet.create(FhirPathTypes.RPAREN, FhirPathTypes.RBRACKET, FhirPathTypes.RBRACE)

    /** Tokens that continue an expression after a complete operand: binary and type operators, `.` and `[`. */
    private val CONTINUATIONS =
        TokenSet.create(
            FhirPathTypes.DOT,
            FhirPathTypes.LBRACKET,
            FhirPathTypes.KW_IMPLIES,
            FhirPathTypes.KW_OR,
            FhirPathTypes.KW_XOR,
            FhirPathTypes.KW_AND,
            FhirPathTypes.KW_IN,
            FhirPathTypes.KW_CONTAINS,
            FhirPathTypes.EQ,
            FhirPathTypes.EQUIV,
            FhirPathTypes.NE,
            FhirPathTypes.NEQUIV,
            FhirPathTypes.LT,
            FhirPathTypes.LE,
            FhirPathTypes.GT,
            FhirPathTypes.GE,
            FhirPathTypes.PIPE,
            FhirPathTypes.KW_IS,
            FhirPathTypes.KW_AS,
            FhirPathTypes.PLUS,
            FhirPathTypes.MINUS,
            FhirPathTypes.AMP,
            FhirPathTypes.STAR,
            FhirPathTypes.SLASH,
            FhirPathTypes.KW_DIV,
            FhirPathTypes.KW_MOD,
        )

    private val UNTERMINATED =
        setOf(
            FhirPathLexicalChecks.Kind.UNTERMINATED_STRING,
            FhirPathLexicalChecks.Kind.UNTERMINATED_IDENTIFIER,
            FhirPathLexicalChecks.Kind.UNTERMINATED_COMMENT,
        )

    /**
     * At the start of a term, `is`, `as`, `in` and `contains` can only be names (F4): consumes one and remaps it to IDENTIFIER, so
     * that names are uniform in the PSI. Safe across rollbacks (`remapCurrentToken` survives them), since every rule that reaches a
     * term reads these words as names.
     */

    /**
     * The generated parser's first call: the same builder as `GeneratedParserUtilBase.adapt_builder_`, with [FhirPathErrorState] for
     * readable "expected" messages. Through the static import of this class, the generated call picks this overload as the more
     * specific one (it passes a [FhirPathParser]); Kotlin forbids the base's exact signature here.
     */
    @Suppress("FunctionName")
    @JvmStatic
    fun adapt_builder_(
        root: IElementType,
        builder: PsiBuilder,
        parser: FhirPathParser,
        extendsSets: Array<TokenSet>?,
    ): PsiBuilder {
        val state = FhirPathErrorState()
        ErrorState.initState(state, builder, root, extendsSets)
        return Builder(builder, state, parser)
    }

    @JvmStatic
    fun keywordName(
        builder: PsiBuilder,
        level: Int,
    ): Boolean {
        if (!KEYWORD_NAMES.contains(builder.tokenType)) return false
        builder.remapCurrentToken(FhirPathTypes.IDENTIFIER)
        builder.advanceLexer()
        return true
    }

    /** A calendar unit after a number (`5 days`): an IDENTIFIER matched by its text (F3, F6). */
    @JvmStatic
    fun calendarUnit(
        builder: PsiBuilder,
        level: Int,
    ): Boolean = consumeIdentifier(builder, CALENDAR_UNITS)

    /** A sort direction after an argument (`sort(a desc)`): an IDENTIFIER matched by its text (F11). */
    @JvmStatic
    fun sortDirection(
        builder: PsiBuilder,
        level: Int,
    ): Boolean = consumeIdentifier(builder, SORT_DIRECTIONS)

    private fun consumeIdentifier(
        builder: PsiBuilder,
        words: Set<String>,
    ): Boolean {
        if (builder.tokenType != FhirPathTypes.IDENTIFIER || builder.tokenText !in words) return false
        builder.advanceLexer()
        return true
    }

    /** Junk after an argument, or instead of one: up to the next `,` or closer. */
    @JvmStatic
    fun argumentJunk(
        builder: PsiBuilder,
        level: Int,
    ): Boolean = consumeJunk(builder, true, "Unexpected text in the argument list: ',' or ')' expected")

    /** Junk after the expression between parentheses: up to the next closer. */
    @JvmStatic
    fun parenJunk(
        builder: PsiBuilder,
        level: Int,
    ): Boolean = consumeJunk(builder, false, "Unexpected text: ')' expected")

    /** Junk after an index: up to the next closer. */
    @JvmStatic
    fun indexJunk(
        builder: PsiBuilder,
        level: Int,
    ): Boolean = consumeJunk(builder, false, "Unexpected text: ']' expected")

    /** Junk after the value of an instance selector element: up to the next `,` or closer. */
    @JvmStatic
    fun selectorJunk(
        builder: PsiBuilder,
        level: Int,
    ): Boolean = consumeJunk(builder, true, "Unexpected text in the instance selector: ',' or '}' expected")

    /**
     * Consumes the tokens up to the next closer (or `,`) outside nested brackets as one error element (F12). `recoverWhile` cannot
     * do this, since its predicate sees one token at a time. Consumes nothing, and fails, at such a token or at the end of the input.
     *
     * It also fails when the text lacks closers and the junk starts with an operator, `.` or `[`: a closer was deleted, or is not
     * typed yet (`a.exists( and b`), so the construct ends there with its closer missing, and the text goes on outside it.
     *
     * Junk that runs to the end of the text already says which closer is expected: the closers missing there are not reported again.
     */
    private fun consumeJunk(
        builder: PsiBuilder,
        stopAtComma: Boolean,
        message: String,
    ): Boolean {
        fun atStop(): Boolean = CLOSERS.contains(builder.tokenType) || (stopAtComma && builder.tokenType == FhirPathTypes.COMMA)
        if (builder.eof() || atStop()) return false
        if (CONTINUATIONS.contains(builder.tokenType) && closersMissing(builder)) return false
        val marker = builder.mark()
        var depth = 0
        while (!builder.eof() && (depth > 0 || !atStop())) {
            when {
                OPENERS.contains(builder.tokenType) -> depth++
                CLOSERS.contains(builder.tokenType) -> depth--
            }
            builder.advanceLexer()
        }
        marker.error(message)
        if (builder.eof()) errorState(builder)?.junkAtEnd = true
        return true
    }

    private fun errorState(builder: PsiBuilder): FhirPathErrorState? = (builder as? Builder)?.state as? FhirPathErrorState

    /**
     * A closer (`)`, `]` or `}`) of a pinned construct. At the end of the text, a missing closer is not an error after an
     * unterminated string, delimited name or comment (the unterminated token swallowed it, and the lexical check reports that token),
     * nor after junk that ran to the end (its error says what is expected).
     */
    @JvmStatic
    fun closer(
        builder: PsiBuilder,
        level: Int,
        token: Parser,
    ): Boolean =
        token.parse(builder, level) ||
            swallowedAtEnd(
                builder,
                level,
            ) || (builder.eof() && errorState(builder)?.junkAtEnd == true)

    /** At the end of the text, after an unterminated token: a missing name or closer is swallowed, not an error (F12). */
    @JvmStatic
    fun swallowedAtEnd(
        builder: PsiBuilder,
        level: Int,
    ): Boolean {
        if (!builder.eof()) return false
        var steps = -1
        while (builder.rawLookup(steps) == TokenType.WHITE_SPACE) steps--
        val type = builder.rawLookup(steps) ?: return false
        val text =
            builder.originalText.subSequence(builder.rawTokenTypeStart(steps), builder.rawTokenTypeStart(steps + 1))
        return FhirPathLexicalChecks.check(type, text).any { it.kind in UNTERMINATED }
    }

    /**
     * The text after the current token closes fewer brackets than are open before it (stray closers before it are ignored), so a
     * closer is missing. Scans the whole text: called only on junk, that is on damaged input.
     */
    private fun closersMissing(builder: PsiBuilder): Boolean {
        var open = 0
        for (k in builder.rawTokenIndex() downTo 1) {
            val type = builder.rawLookup(-k)
            when {
                OPENERS.contains(type) -> open++
                CLOSERS.contains(type) -> open = maxOf(0, open - 1)
            }
        }
        var inner = 0
        var steps = 0
        while (open > 0) {
            val type = builder.rawLookup(steps++) ?: break
            when {
                OPENERS.contains(type) -> inner++
                CLOSERS.contains(type) -> if (inner > 0) inner-- else open--
            }
        }
        return open > 0
    }
}
