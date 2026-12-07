/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTokenSets
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes
import com.intellij.lang.ASTNode
import com.intellij.openapi.util.TextRange
import com.intellij.psi.TokenType

/**
 * The syntax errors that the parser accepts on purpose, as a plain function over the tree (docs/fhirpath-language.md F15), as
 * [ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexicalChecks] is over tokens. The spec grammar rejects each of
 * them; the grammar accepts them so that the tree stays whole and the error message can be clear. An annotator calls [check] on each
 * node; the bench calls [checkTree], so that "we report an error" includes these. All are errors.
 */
object FhirPathTreeChecks {
    enum class Kind(
        val message: String,
    ) {
        /** F11: `where(a asc)`. The direction is a `left` rule in any argument list. */
        SORT_DIRECTION_OUTSIDE_SORT("Sort directions are only allowed in the arguments of sort()"),

        /** F10: `$this(x)`. A special variable is an invocation name, and any invocation name may take arguments. */
        SPECIAL_VARIABLE_CALL($$"$this, $index and $total are not functions"),
    }

    /** A problem at [range], in the file's offsets. */
    data class Problem(
        val kind: Kind,
        val range: TextRange,
    )

    /** The problems of one node: a sort argument outside `sort()`, or a special variable followed by an argument list. */
    fun check(node: ASTNode): List<Problem> =
        when (node.elementType) {
            FhirPathTypes.SORT_ARGUMENT -> {
                val name =
                    node.treeParent
                        ?.takeIf { it.elementType == FhirPathTypes.ARGUMENT_LIST }
                        ?.let(::previousSignificant)
                val sort = name != null && name.elementType == FhirPathTypes.IDENTIFIER && name.text == "sort"
                val direction = lastSignificant(node)
                if (sort || direction == null) {
                    emptyList()
                } else {
                    listOf(
                        Problem(
                            Kind.SORT_DIRECTION_OUTSIDE_SORT,
                            direction.textRange,
                        ),
                    )
                }
            }

            FhirPathTypes.SPECIAL_VARIABLE -> {
                if (nextSignificant(node)?.elementType == FhirPathTypes.ARGUMENT_LIST) {
                    listOf(
                        Problem(
                            Kind.SPECIAL_VARIABLE_CALL,
                            node.textRange,
                        ),
                    )
                } else {
                    emptyList()
                }
            }

            else -> {
                emptyList()
            }
        }

    /** The problems of every node under [root], in text order. Iterative: a chain of 5,000 members is a tree 5,000 levels deep. */
    fun checkTree(root: ASTNode): List<Problem> {
        val problems = ArrayList<Problem>()
        val stack = ArrayDeque<ASTNode>().apply { addLast(root) }
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            problems += check(node)
            var child = node.lastChildNode
            while (child != null) {
                stack.addLast(child)
                child = child.treePrev
            }
        }
        return problems
    }

    private fun isTrivia(node: ASTNode): Boolean =
        node.elementType == TokenType.WHITE_SPACE || node.elementType in FhirPathTokenSets.COMMENTS

    private fun previousSignificant(node: ASTNode): ASTNode? = generateSequence(node.treePrev) { it.treePrev }.firstOrNull { !isTrivia(it) }

    private fun nextSignificant(node: ASTNode): ASTNode? = generateSequence(node.treeNext) { it.treeNext }.firstOrNull { !isTrivia(it) }

    private fun lastSignificant(node: ASTNode): ASTNode? =
        generateSequence(node.lastChildNode) { it.treePrev }.firstOrNull { !isTrivia(it) }
}
