// Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.

// This is a generated file. Not intended for manual editing.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser;

import static ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser.FhirPathParserUtil.*;
import static ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes.*;
import com.intellij.lang.*;
import com.intellij.lang.PsiBuilder.*;
import com.intellij.psi.tree.*;

@SuppressWarnings({"SimplifiableIfStatement", "UnusedAssignment"})
public class FhirPathParser implements PsiParser, LightPsiParser {

    public static final TokenSet[] EXTENDS_SETS_ = new TokenSet[]{
            create_token_set_(ADDITIVE_EXPR, AND_EXPR, ENV_VARIABLE_EXPR, EQUALITY_EXPR,
                              EXPR, IMPLIES_EXPR, INDEX_EXPR, INEQUALITY_EXPR,
                              INSTANCE_SELECTOR_EXPR, INVOCATION_EXPR, LITERAL_EXPR, MEMBERSHIP_EXPR,
                              MULTIPLICATIVE_EXPR, OR_EXPR, PAREN_EXPR, POLARITY_EXPR,
                              QUANTITY_EXPR, TYPE_EXPR, UNION_EXPR),
    };
    static final Parser RBRACE_parser_ = (b, l) -> consumeTokenSmart(b, RBRACE);
    static final Parser RBRACKET_parser_ = (b, l) -> consumeToken(b, RBRACKET);
    static final Parser RPAREN_parser_ = (b, l) -> consumeToken(b, RPAREN);

    static boolean parse_root_(IElementType t, PsiBuilder b, int l) {
        return fhirpath_file(b, l + 1);
    }

    /* ********************************************************** */
    // expr sort_argument? argument_junk? | argument_junk
    static boolean argument(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "argument")) return false;
        boolean r;
        Marker m = enter_section_(b);
        r = argument_0(b, l + 1);
        if (!r) r = argument_junk(b, l + 1);
        exit_section_(b, m, null, r);
        return r;
    }

    // expr sort_argument? argument_junk?
    private static boolean argument_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "argument_0")) return false;
        boolean r;
        Marker m = enter_section_(b);
        r = expr(b, l + 1, -1);
        r = r && argument_0_1(b, l + 1);
        r = r && argument_0_2(b, l + 1);
        exit_section_(b, m, null, r);
        return r;
    }

    // sort_argument?
    private static boolean argument_0_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "argument_0_1")) return false;
        sort_argument(b, l + 1);
        return true;
    }

    // argument_junk?
    private static boolean argument_0_2(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "argument_0_2")) return false;
        argument_junk(b, l + 1);
        return true;
    }

    /* ********************************************************** */
    // <<argumentJunk>>
    static boolean argument_junk(PsiBuilder b, int l) {
        return argumentJunk(b, l + 1);
    }

    /* ********************************************************** */
    // LPAREN arguments? <<closer RPAREN>>
    public static boolean argument_list(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "argument_list")) return false;
        if (!nextTokenIs(b, LPAREN)) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_, ARGUMENT_LIST, null);
        r = consumeToken(b, LPAREN);
        p = r; // pin = 1
        r = r && report_error_(b, argument_list_1(b, l + 1));
        r = p && closer(b, l + 1, RPAREN_parser_) && r;
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    // arguments?
    private static boolean argument_list_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "argument_list_1")) return false;
        arguments(b, l + 1);
        return true;
    }

    /* ********************************************************** */
    // COMMA argument
    static boolean argument_tail(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "argument_tail")) return false;
        if (!nextTokenIs(b, COMMA)) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_);
        r = consumeToken(b, COMMA);
        p = r; // pin = 1
        r = r && argument(b, l + 1);
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    /* ********************************************************** */
    // argument argument_tail*
    static boolean arguments(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "arguments")) return false;
        boolean r;
        Marker m = enter_section_(b);
        r = argument(b, l + 1);
        r = r && arguments_1(b, l + 1);
        exit_section_(b, m, null, r);
        return r;
    }

    // argument_tail*
    private static boolean arguments_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "arguments_1")) return false;
        while (true) {
            int c = current_position_(b);
            if (!argument_tail(b, l + 1)) break;
            if (!empty_element_parsed_guard_(b, "arguments_1", c)) break;
        }
        return true;
    }

    /* ********************************************************** */
    // identifier COLON expr selector_junk?
    public static boolean element_selector(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "element_selector")) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_, ELEMENT_SELECTOR, "<element selector>");
        r = identifier(b, l + 1);
        r = r && consumeToken(b, COLON);
        p = r; // pin = 2
        r = r && report_error_(b, expr(b, l + 1, -1));
        r = p && element_selector_3(b, l + 1) && r;
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    // selector_junk?
    private static boolean element_selector_3(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "element_selector_3")) return false;
        selector_junk(b, l + 1);
        return true;
    }

    /* ********************************************************** */
    // PERCENT (identifier | STRING | swallowed)
    static boolean env_variable_percent(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "env_variable_percent")) return false;
        if (!nextTokenIs(b, PERCENT)) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_);
        r = consumeToken(b, PERCENT);
        p = r; // pin = 1
        r = r && env_variable_percent_1(b, l + 1);
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    // identifier | STRING | swallowed
    private static boolean env_variable_percent_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "env_variable_percent_1")) return false;
        boolean r;
        r = identifier(b, l + 1);
        if (!r) r = consumeToken(b, STRING);
        if (!r) r = swallowed(b, l + 1);
        return r;
    }

    /* ********************************************************** */
    // expr?
    static boolean fhirpath_file(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "fhirpath_file")) return false;
        expr(b, l + 1, -1);
        return true;
    }

    /* ********************************************************** */
    // IDENTIFIER | DELIMITED_IDENTIFIER | <<keywordName>>
    static boolean identifier(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "identifier")) return false;
        boolean r;
        Marker m = enter_section_(b);
        r = consumeToken(b, IDENTIFIER);
        if (!r) r = consumeToken(b, DELIMITED_IDENTIFIER);
        if (!r) r = keywordName(b, l + 1);
        exit_section_(b, m, null, r);
        return r;
    }

    /* ********************************************************** */
    // <<indexJunk>>
    static boolean index_junk(PsiBuilder b, int l) {
        return indexJunk(b, l + 1);
    }

    /* ********************************************************** */
    // LBRACKET expr index_junk? <<closer RBRACKET>>
    static boolean index_tail(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "index_tail")) return false;
        if (!nextTokenIs(b, LBRACKET)) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_);
        r = consumeToken(b, LBRACKET);
        p = r; // pin = 1
        r = r && report_error_(b, expr(b, l + 1, -1));
        r = p && report_error_(b, index_tail_2(b, l + 1)) && r;
        r = p && closer(b, l + 1, RBRACKET_parser_) && r;
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    // index_junk?
    private static boolean index_tail_2(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "index_tail_2")) return false;
        index_junk(b, l + 1);
        return true;
    }

    /* ********************************************************** */
    // identifier | SPECIAL_VARIABLE
    static boolean invocation_name(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "invocation_name")) return false;
        boolean r;
        r = identifier(b, l + 1);
        if (!r) r = consumeToken(b, SPECIAL_VARIABLE);
        return r;
    }

    /* ********************************************************** */
    // DOT (invocation_name | swallowed) argument_list?
    static boolean invocation_tail(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "invocation_tail")) return false;
        if (!nextTokenIs(b, DOT)) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_);
        r = consumeToken(b, DOT);
        p = r; // pin = 1
        r = r && report_error_(b, invocation_tail_1(b, l + 1));
        r = p && invocation_tail_2(b, l + 1) && r;
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    // invocation_name | swallowed
    private static boolean invocation_tail_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "invocation_tail_1")) return false;
        boolean r;
        r = invocation_name(b, l + 1);
        if (!r) r = swallowed(b, l + 1);
        return r;
    }

    // argument_list?
    private static boolean invocation_tail_2(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "invocation_tail_2")) return false;
        argument_list(b, l + 1);
        return true;
    }

    /* ********************************************************** */
    // <<parenJunk>>
    static boolean paren_junk(PsiBuilder b, int l) {
        return parenJunk(b, l + 1);
    }

    /* ********************************************************** */
    // STRING | <<calendarUnit>>
    static boolean quantity_unit(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "quantity_unit")) return false;
        boolean r;
        Marker m = enter_section_(b);
        r = consumeToken(b, STRING);
        if (!r) r = calendarUnit(b, l + 1);
        exit_section_(b, m, null, r);
        return r;
    }

    /* ********************************************************** */
    // COLON | element_selector selector_tail*
    static boolean selector_body(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "selector_body")) return false;
        boolean r;
        Marker m = enter_section_(b);
        r = consumeToken(b, COLON);
        if (!r) r = selector_body_1(b, l + 1);
        exit_section_(b, m, null, r);
        return r;
    }

    // element_selector selector_tail*
    private static boolean selector_body_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "selector_body_1")) return false;
        boolean r;
        Marker m = enter_section_(b);
        r = element_selector(b, l + 1);
        r = r && selector_body_1_1(b, l + 1);
        exit_section_(b, m, null, r);
        return r;
    }

    // selector_tail*
    private static boolean selector_body_1_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "selector_body_1_1")) return false;
        while (true) {
            int c = current_position_(b);
            if (!selector_tail(b, l + 1)) break;
            if (!empty_element_parsed_guard_(b, "selector_body_1_1", c)) break;
        }
        return true;
    }

    /* ********************************************************** */
    // <<selectorJunk>>
    static boolean selector_junk(PsiBuilder b, int l) {
        return selectorJunk(b, l + 1);
    }

    /* ********************************************************** */
    // COMMA element_selector
    static boolean selector_tail(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "selector_tail")) return false;
        if (!nextTokenIs(b, COMMA)) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_);
        r = consumeToken(b, COMMA);
        p = r; // pin = 1
        r = r && element_selector(b, l + 1);
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    /* ********************************************************** */
    // <<sortDirection>>
    public static boolean sort_argument(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "sort_argument")) return false;
        boolean r;
        Marker m = enter_section_(b, l, _LEFT_, SORT_ARGUMENT, "<sort argument>");
        r = sortDirection(b, l + 1);
        exit_section_(b, l, m, r, false, null);
        return r;
    }

    /* ********************************************************** */
    // <<swallowedAtEnd>>
    static boolean swallowed(PsiBuilder b, int l) {
        return swallowedAtEnd(b, l + 1);
    }

    /* ********************************************************** */
    // DOT identifier !LPAREN
    static boolean type_segment(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "type_segment")) return false;
        if (!nextTokenIs(b, DOT)) return false;
        boolean r;
        Marker m = enter_section_(b);
        r = consumeToken(b, DOT);
        r = r && identifier(b, l + 1);
        r = r && type_segment_2(b, l + 1);
        exit_section_(b, m, null, r);
        return r;
    }

    // !LPAREN
    private static boolean type_segment_2(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "type_segment_2")) return false;
        boolean r;
        Marker m = enter_section_(b, l, _NOT_);
        r = !consumeToken(b, LPAREN);
        exit_section_(b, l, m, r, false, null);
        return r;
    }

    /* ********************************************************** */
    // identifier type_segment*
    public static boolean type_specifier(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "type_specifier")) return false;
        boolean r;
        Marker m = enter_section_(b, l, _NONE_, TYPE_SPECIFIER, "<type specifier>");
        r = identifier(b, l + 1);
        r = r && type_specifier_1(b, l + 1);
        exit_section_(b, l, m, r, false, null);
        return r;
    }

    // type_segment*
    private static boolean type_specifier_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "type_specifier_1")) return false;
        while (true) {
            int c = current_position_(b);
            if (!type_segment(b, l + 1)) break;
            if (!empty_element_parsed_guard_(b, "type_specifier_1", c)) break;
        }
        return true;
    }

    /* ********************************************************** */
    // (KW_IS | KW_AS) (type_specifier | swallowed)
    static boolean type_tail(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "type_tail")) return false;
        if (!nextTokenIs(b, "", KW_AS, KW_IS)) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_);
        r = type_tail_0(b, l + 1);
        p = r; // pin = 1
        r = r && type_tail_1(b, l + 1);
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    // KW_IS | KW_AS
    private static boolean type_tail_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "type_tail_0")) return false;
        boolean r;
        r = consumeToken(b, KW_IS);
        if (!r) r = consumeToken(b, KW_AS);
        return r;
    }

    // type_specifier | swallowed
    private static boolean type_tail_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "type_tail_1")) return false;
        boolean r;
        r = type_specifier(b, l + 1);
        if (!r) r = swallowed(b, l + 1);
        return r;
    }

    /* ********************************************************** */
    // Expression root: expr
    // Operator priority table:
    // 0: BINARY(implies_expr)
    // 1: BINARY(or_expr)
    // 2: BINARY(and_expr)
    // 3: BINARY(membership_expr)
    // 4: BINARY(equality_expr)
    // 5: BINARY(inequality_expr)
    // 6: BINARY(union_expr)
    // 7: POSTFIX(type_expr)
    // 8: BINARY(additive_expr)
    // 9: BINARY(multiplicative_expr)
    // 10: PREFIX(polarity_expr)
    // 11: POSTFIX(index_expr)
    // 12: POSTFIX(qualified_invocation_expr)
    // 13: ATOM(quantity_expr) ATOM(literal_expr) ATOM(env_variable_expr) ATOM(paren_expr)
    //    ATOM(instance_selector_expr) ATOM(simple_invocation_expr)
    public static boolean expr(PsiBuilder b, int l, int g) {
        if (!recursion_guard_(b, l, "expr")) return false;
        addVariant(b, "<expression>");
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_, "<expression>");
        r = polarity_expr(b, l + 1);
        if (!r) r = quantity_expr(b, l + 1);
        if (!r) r = literal_expr(b, l + 1);
        if (!r) r = env_variable_expr(b, l + 1);
        if (!r) r = paren_expr(b, l + 1);
        if (!r) r = instance_selector_expr(b, l + 1);
        if (!r) r = simple_invocation_expr(b, l + 1);
        p = r;
        r = r && expr_0(b, l + 1, g);
        exit_section_(b, l, m, null, r, p, null);
        return r || p;
    }

    public static boolean expr_0(PsiBuilder b, int l, int g) {
        if (!recursion_guard_(b, l, "expr_0")) return false;
        boolean r = true;
        while (true) {
            Marker m = enter_section_(b, l, _LEFT_, null);
            if (g < 0 && consumeTokenSmart(b, KW_IMPLIES)) {
                r = expr(b, l, 0);
                exit_section_(b, l, m, IMPLIES_EXPR, r, true, null);
            } else if (g < 1 && or_expr_0(b, l + 1)) {
                r = expr(b, l, 1);
                exit_section_(b, l, m, OR_EXPR, r, true, null);
            } else if (g < 2 && consumeTokenSmart(b, KW_AND)) {
                r = expr(b, l, 2);
                exit_section_(b, l, m, AND_EXPR, r, true, null);
            } else if (g < 3 && membership_expr_0(b, l + 1)) {
                r = expr(b, l, 3);
                exit_section_(b, l, m, MEMBERSHIP_EXPR, r, true, null);
            } else if (g < 4 && equality_expr_0(b, l + 1)) {
                r = expr(b, l, 4);
                exit_section_(b, l, m, EQUALITY_EXPR, r, true, null);
            } else if (g < 5 && inequality_expr_0(b, l + 1)) {
                r = expr(b, l, 5);
                exit_section_(b, l, m, INEQUALITY_EXPR, r, true, null);
            } else if (g < 6 && consumeTokenSmart(b, PIPE)) {
                r = expr(b, l, 6);
                exit_section_(b, l, m, UNION_EXPR, r, true, null);
            } else if (g < 7 && type_tail(b, l + 1)) {
                r = true;
                exit_section_(b, l, m, TYPE_EXPR, r, true, null);
            } else if (g < 8 && additive_expr_0(b, l + 1)) {
                r = expr(b, l, 8);
                exit_section_(b, l, m, ADDITIVE_EXPR, r, true, null);
            } else if (g < 9 && multiplicative_expr_0(b, l + 1)) {
                r = expr(b, l, 9);
                exit_section_(b, l, m, MULTIPLICATIVE_EXPR, r, true, null);
            } else if (g < 11 && index_tail(b, l + 1)) {
                r = true;
                exit_section_(b, l, m, INDEX_EXPR, r, true, null);
            } else if (g < 12 && invocation_tail(b, l + 1)) {
                r = true;
                exit_section_(b, l, m, INVOCATION_EXPR, r, true, null);
            } else {
                exit_section_(b, l, m, null, false, false, null);
                break;
            }
        }
        return r;
    }

    // KW_OR | KW_XOR
    private static boolean or_expr_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "or_expr_0")) return false;
        boolean r;
        r = consumeTokenSmart(b, KW_OR);
        if (!r) r = consumeTokenSmart(b, KW_XOR);
        return r;
    }

    // KW_IN | KW_CONTAINS
    private static boolean membership_expr_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "membership_expr_0")) return false;
        boolean r;
        r = consumeTokenSmart(b, KW_IN);
        if (!r) r = consumeTokenSmart(b, KW_CONTAINS);
        return r;
    }

    // EQ | EQUIV | NE | NEQUIV
    private static boolean equality_expr_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "equality_expr_0")) return false;
        boolean r;
        r = consumeTokenSmart(b, EQ);
        if (!r) r = consumeTokenSmart(b, EQUIV);
        if (!r) r = consumeTokenSmart(b, NE);
        if (!r) r = consumeTokenSmart(b, NEQUIV);
        return r;
    }

    // LT | LE | GT | GE
    private static boolean inequality_expr_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "inequality_expr_0")) return false;
        boolean r;
        r = consumeTokenSmart(b, LT);
        if (!r) r = consumeTokenSmart(b, LE);
        if (!r) r = consumeTokenSmart(b, GT);
        if (!r) r = consumeTokenSmart(b, GE);
        return r;
    }

    // PLUS | MINUS | AMP
    private static boolean additive_expr_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "additive_expr_0")) return false;
        boolean r;
        r = consumeTokenSmart(b, PLUS);
        if (!r) r = consumeTokenSmart(b, MINUS);
        if (!r) r = consumeTokenSmart(b, AMP);
        return r;
    }

    // STAR | SLASH | KW_DIV | KW_MOD
    private static boolean multiplicative_expr_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "multiplicative_expr_0")) return false;
        boolean r;
        r = consumeTokenSmart(b, STAR);
        if (!r) r = consumeTokenSmart(b, SLASH);
        if (!r) r = consumeTokenSmart(b, KW_DIV);
        if (!r) r = consumeTokenSmart(b, KW_MOD);
        return r;
    }

    public static boolean polarity_expr(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "polarity_expr")) return false;
        if (!nextTokenIsSmart(b, MINUS, PLUS)) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_, null);
        r = polarity_expr_0(b, l + 1);
        p = r;
        r = p && expr(b, l, 10);
        exit_section_(b, l, m, POLARITY_EXPR, r, p, null);
        return r || p;
    }

    // PLUS | MINUS
    private static boolean polarity_expr_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "polarity_expr_0")) return false;
        boolean r;
        r = consumeTokenSmart(b, PLUS);
        if (!r) r = consumeTokenSmart(b, MINUS);
        return r;
    }

    // (INTEGER | DECIMAL) quantity_unit
    public static boolean quantity_expr(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "quantity_expr")) return false;
        if (!nextTokenIsSmart(b, DECIMAL, INTEGER)) return false;
        boolean r;
        Marker m = enter_section_(b, l, _COLLAPSE_, QUANTITY_EXPR, "<expression>");
        r = quantity_expr_0(b, l + 1);
        r = r && quantity_unit(b, l + 1);
        exit_section_(b, l, m, r, false, null);
        return r;
    }

    // INTEGER | DECIMAL
    private static boolean quantity_expr_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "quantity_expr_0")) return false;
        boolean r;
        r = consumeTokenSmart(b, INTEGER);
        if (!r) r = consumeTokenSmart(b, DECIMAL);
        return r;
    }

    // STRING | INTEGER | DECIMAL | LONG_NUMBER | DATE | DATETIME | TIME | KW_TRUE | KW_FALSE | LBRACE RBRACE
    public static boolean literal_expr(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "literal_expr")) return false;
        boolean r;
        Marker m = enter_section_(b, l, _NONE_, LITERAL_EXPR, "<expression>");
        r = consumeTokenSmart(b, STRING);
        if (!r) r = consumeTokenSmart(b, INTEGER);
        if (!r) r = consumeTokenSmart(b, DECIMAL);
        if (!r) r = consumeTokenSmart(b, LONG_NUMBER);
        if (!r) r = consumeTokenSmart(b, DATE);
        if (!r) r = consumeTokenSmart(b, DATETIME);
        if (!r) r = consumeTokenSmart(b, TIME);
        if (!r) r = consumeTokenSmart(b, KW_TRUE);
        if (!r) r = consumeTokenSmart(b, KW_FALSE);
        if (!r) r = parseTokensSmart(b, 0, LBRACE, RBRACE);
        exit_section_(b, l, m, r, false, null);
        return r;
    }

    // ENV_VARIABLE | env_variable_percent
    public static boolean env_variable_expr(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "env_variable_expr")) return false;
        if (!nextTokenIsSmart(b, ENV_VARIABLE, PERCENT)) return false;
        boolean r;
        Marker m = enter_section_(b, l, _NONE_, ENV_VARIABLE_EXPR, "<expression>");
        r = consumeTokenSmart(b, ENV_VARIABLE);
        if (!r) r = env_variable_percent(b, l + 1);
        exit_section_(b, l, m, r, false, null);
        return r;
    }

    // LPAREN expr paren_junk? <<closer RPAREN>>
    public static boolean paren_expr(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "paren_expr")) return false;
        if (!nextTokenIsSmart(b, LPAREN)) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_, PAREN_EXPR, "<expression>");
        r = consumeTokenSmart(b, LPAREN);
        p = r; // pin = 1
        r = r && report_error_(b, expr(b, l + 1, -1));
        r = p && report_error_(b, paren_expr_2(b, l + 1)) && r;
        r = p && closer(b, l + 1, RPAREN_parser_) && r;
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    // paren_junk?
    private static boolean paren_expr_2(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "paren_expr_2")) return false;
        paren_junk(b, l + 1);
        return true;
    }

    // &(type_specifier? LBRACE) type_specifier? LBRACE selector_body <<closer RBRACE>>
    public static boolean instance_selector_expr(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "instance_selector_expr")) return false;
        boolean r, p;
        Marker m = enter_section_(b, l, _NONE_, INSTANCE_SELECTOR_EXPR, "<expression>");
        r = instance_selector_expr_0(b, l + 1);
        r = r && instance_selector_expr_1(b, l + 1);
        r = r && consumeToken(b, LBRACE);
        p = r; // pin = 3
        r = r && report_error_(b, selector_body(b, l + 1));
        r = p && closer(b, l + 1, RBRACE_parser_) && r;
        exit_section_(b, l, m, r, p, null);
        return r || p;
    }

    // &(type_specifier? LBRACE)
    private static boolean instance_selector_expr_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "instance_selector_expr_0")) return false;
        boolean r;
        Marker m = enter_section_(b, l, _AND_);
        r = instance_selector_expr_0_0(b, l + 1);
        exit_section_(b, l, m, r, false, null);
        return r;
    }

    // type_specifier? LBRACE
    private static boolean instance_selector_expr_0_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "instance_selector_expr_0_0")) return false;
        boolean r;
        Marker m = enter_section_(b);
        r = instance_selector_expr_0_0_0(b, l + 1);
        r = r && consumeToken(b, LBRACE);
        exit_section_(b, m, null, r);
        return r;
    }

    // type_specifier?
    private static boolean instance_selector_expr_0_0_0(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "instance_selector_expr_0_0_0")) return false;
        type_specifier(b, l + 1);
        return true;
    }

    // type_specifier?
    private static boolean instance_selector_expr_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "instance_selector_expr_1")) return false;
        type_specifier(b, l + 1);
        return true;
    }

    // invocation_name argument_list?
    public static boolean simple_invocation_expr(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "simple_invocation_expr")) return false;
        boolean r;
        Marker m = enter_section_(b, l, _COLLAPSE_, INVOCATION_EXPR, "<expression>");
        r = invocation_name(b, l + 1);
        r = r && simple_invocation_expr_1(b, l + 1);
        exit_section_(b, l, m, r, false, null);
        return r;
    }

    // argument_list?
    private static boolean simple_invocation_expr_1(PsiBuilder b, int l) {
        if (!recursion_guard_(b, l, "simple_invocation_expr_1")) return false;
        argument_list(b, l + 1);
        return true;
    }

    public ASTNode parse(IElementType t, PsiBuilder b) {
        parseLight(t, b);
        return b.getTreeBuilt();
    }

    public void parseLight(IElementType t, PsiBuilder b) {
        boolean r;
        b = adapt_builder_(t, b, this, EXTENDS_SETS_);
        Marker m = enter_section_(b, 0, _COLLAPSE_, null);
        r = parse_root_(t, b);
        exit_section_(b, 0, m, t, r, true, TRUE_CONDITION);
    }

    protected boolean parse_root_(IElementType t, PsiBuilder b) {
        return parse_root_(t, b, 0);
    }
}
