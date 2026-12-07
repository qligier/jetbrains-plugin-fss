// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi;

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.*;
import com.intellij.lang.*;
import com.intellij.psi.*;
import com.intellij.psi.tree.*;

public interface FhirPathTypes {

    IElementType ADDITIVE_EXPR = new FhirPathElementType("ADDITIVE_EXPR");
    IElementType AND_EXPR = new FhirPathElementType("AND_EXPR");
    IElementType ARGUMENT_LIST = new FhirPathElementType("ARGUMENT_LIST");
    IElementType ELEMENT_SELECTOR = new FhirPathElementType("ELEMENT_SELECTOR");
    IElementType ENV_VARIABLE_EXPR = new FhirPathElementType("ENV_VARIABLE_EXPR");
    IElementType EQUALITY_EXPR = new FhirPathElementType("EQUALITY_EXPR");
    IElementType EXPR = new FhirPathElementType("EXPR");
    IElementType IMPLIES_EXPR = new FhirPathElementType("IMPLIES_EXPR");
    IElementType INDEX_EXPR = new FhirPathElementType("INDEX_EXPR");
    IElementType INEQUALITY_EXPR = new FhirPathElementType("INEQUALITY_EXPR");
    IElementType INSTANCE_SELECTOR_EXPR = new FhirPathElementType("INSTANCE_SELECTOR_EXPR");
    IElementType INVOCATION_EXPR = new FhirPathElementType("INVOCATION_EXPR");
    IElementType LITERAL_EXPR = new FhirPathElementType("LITERAL_EXPR");
    IElementType MEMBERSHIP_EXPR = new FhirPathElementType("MEMBERSHIP_EXPR");
    IElementType MULTIPLICATIVE_EXPR = new FhirPathElementType("MULTIPLICATIVE_EXPR");
    IElementType OR_EXPR = new FhirPathElementType("OR_EXPR");
    IElementType PAREN_EXPR = new FhirPathElementType("PAREN_EXPR");
    IElementType POLARITY_EXPR = new FhirPathElementType("POLARITY_EXPR");
    IElementType QUANTITY_EXPR = new FhirPathElementType("QUANTITY_EXPR");
    IElementType SORT_ARGUMENT = new FhirPathElementType("SORT_ARGUMENT");
    IElementType TYPE_EXPR = new FhirPathElementType("TYPE_EXPR");
    IElementType TYPE_SPECIFIER = new FhirPathElementType("TYPE_SPECIFIER");
    IElementType UNION_EXPR = new FhirPathElementType("UNION_EXPR");

    IElementType AMP = new FhirPathTokenType("&");
    IElementType BLOCK_COMMENT = new FhirPathTokenType("BLOCK_COMMENT");
    IElementType COLON = new FhirPathTokenType(":");
    IElementType COMMA = new FhirPathTokenType(",");
    IElementType DATE = new FhirPathTokenType("DATE");
    IElementType DATETIME = new FhirPathTokenType("DATETIME");
    IElementType DECIMAL = new FhirPathTokenType("DECIMAL");
    IElementType DELIMITED_IDENTIFIER = new FhirPathTokenType("DELIMITED_IDENTIFIER");
    IElementType DOT = new FhirPathTokenType(".");
    IElementType ENV_VARIABLE = new FhirPathTokenType("ENV_VARIABLE");
    IElementType EQ = new FhirPathTokenType("=");
    IElementType EQUIV = new FhirPathTokenType("~");
    IElementType GE = new FhirPathTokenType(">=");
    IElementType GT = new FhirPathTokenType(">");
    IElementType IDENTIFIER = new FhirPathTokenType("IDENTIFIER");
    IElementType INTEGER = new FhirPathTokenType("INTEGER");
    IElementType KW_AND = new FhirPathTokenType("and");
    IElementType KW_AS = new FhirPathTokenType("as");
    IElementType KW_CONTAINS = new FhirPathTokenType("contains");
    IElementType KW_DIV = new FhirPathTokenType("div");
    IElementType KW_FALSE = new FhirPathTokenType("false");
    IElementType KW_IMPLIES = new FhirPathTokenType("implies");
    IElementType KW_IN = new FhirPathTokenType("in");
    IElementType KW_IS = new FhirPathTokenType("is");
    IElementType KW_MOD = new FhirPathTokenType("mod");
    IElementType KW_OR = new FhirPathTokenType("or");
    IElementType KW_TRUE = new FhirPathTokenType("true");
    IElementType KW_XOR = new FhirPathTokenType("xor");
    IElementType LBRACE = new FhirPathTokenType("{");
    IElementType LBRACKET = new FhirPathTokenType("[");
    IElementType LE = new FhirPathTokenType("<=");
    IElementType LINE_COMMENT = new FhirPathTokenType("LINE_COMMENT");
    IElementType LONG_NUMBER = new FhirPathTokenType("LONG_NUMBER");
    IElementType LPAREN = new FhirPathTokenType("(");
    IElementType LT = new FhirPathTokenType("<");
    IElementType MINUS = new FhirPathTokenType("-");
    IElementType NE = new FhirPathTokenType("!=");
    IElementType NEQUIV = new FhirPathTokenType("!~");
    IElementType PERCENT = new FhirPathTokenType("%");
    IElementType PIPE = new FhirPathTokenType("|");
    IElementType PLUS = new FhirPathTokenType("+");
    IElementType RBRACE = new FhirPathTokenType("}");
    IElementType RBRACKET = new FhirPathTokenType("]");
    IElementType RPAREN = new FhirPathTokenType(")");
    IElementType SLASH = new FhirPathTokenType("/");
    IElementType SPECIAL_VARIABLE = new FhirPathTokenType("SPECIAL_VARIABLE");
    IElementType STAR = new FhirPathTokenType("*");
    IElementType STRING = new FhirPathTokenType("STRING");
    IElementType TIME = new FhirPathTokenType("TIME");

    class Factory {
        public static PsiElement createElement(ASTNode node) {
            IElementType type = node.getElementType();
            if (type == ADDITIVE_EXPR) {
                return new FhirPathAdditiveExprImpl(node);
            } else if (type == AND_EXPR) {
                return new FhirPathAndExprImpl(node);
            } else if (type == ARGUMENT_LIST) {
                return new FhirPathArgumentListImpl(node);
            } else if (type == ELEMENT_SELECTOR) {
                return new FhirPathElementSelectorImpl(node);
            } else if (type == ENV_VARIABLE_EXPR) {
                return new FhirPathEnvVariableExprImpl(node);
            } else if (type == EQUALITY_EXPR) {
                return new FhirPathEqualityExprImpl(node);
            } else if (type == IMPLIES_EXPR) {
                return new FhirPathImpliesExprImpl(node);
            } else if (type == INDEX_EXPR) {
                return new FhirPathIndexExprImpl(node);
            } else if (type == INEQUALITY_EXPR) {
                return new FhirPathInequalityExprImpl(node);
            } else if (type == INSTANCE_SELECTOR_EXPR) {
                return new FhirPathInstanceSelectorExprImpl(node);
            } else if (type == INVOCATION_EXPR) {
                return new FhirPathInvocationExprImpl(node);
            } else if (type == LITERAL_EXPR) {
                return new FhirPathLiteralExprImpl(node);
            } else if (type == MEMBERSHIP_EXPR) {
                return new FhirPathMembershipExprImpl(node);
            } else if (type == MULTIPLICATIVE_EXPR) {
                return new FhirPathMultiplicativeExprImpl(node);
            } else if (type == OR_EXPR) {
                return new FhirPathOrExprImpl(node);
            } else if (type == PAREN_EXPR) {
                return new FhirPathParenExprImpl(node);
            } else if (type == POLARITY_EXPR) {
                return new FhirPathPolarityExprImpl(node);
            } else if (type == QUANTITY_EXPR) {
                return new FhirPathQuantityExprImpl(node);
            } else if (type == SORT_ARGUMENT) {
                return new FhirPathSortArgumentImpl(node);
            } else if (type == TYPE_EXPR) {
                return new FhirPathTypeExprImpl(node);
            } else if (type == TYPE_SPECIFIER) {
                return new FhirPathTypeSpecifierImpl(node);
            } else if (type == UNION_EXPR) {
                return new FhirPathUnionExprImpl(node);
            }
            throw new AssertionError("Unknown element type: " + type);
        }
    }
}
