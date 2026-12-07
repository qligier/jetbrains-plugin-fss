// JFlex lexer for FHIRPath (target: 3.1.0-ballot, a superset of 2.0.0), for the IntelliJ Platform (wrapped in FlexAdapter).
// Plan: PLAN-fhirpath.md, milestone M0. Decisions: docs/fhirpath-language.md F2-F8.
//
// Key points:
// - Conventional tokens, following the spec's lexer rules (F2). JFlex matches the longest token, and the first rule wins a tie, as in
//   ANTLR; the spec's non-greedy loops are explicit patterns here.
// - The 12 reserved words are keyword tokens (F3), except after '.', where any word is an IDENTIFIER (F4): after a DOT the lexer is in
//   AFTER_DOT, which outlives whitespace and comments.
// - '%name' (or %`name`, %'name') is one ENV_VARIABLE token, '$name' one SPECIAL_VARIABLE token, even for unknown names (F5).
// - Strings, delimited identifiers and block comments have a terminated and an unterminated pattern. The unterminated one matches
//   only when no closer follows anywhere, and keeps only its first line (F7). Double-quoted strings and times with a zone are
//   lexed leniently (F8). The errors are reported by FhirPathLexicalChecks, not here.
//
// Restart points: only tokens lexed in YYINITIAL (state 0). The editor re-lexes from such a token before a change, so:
// - tokens after a '.' (AFTER_DOT) are not restart points: deleting the '.' changes them;
// - after an unterminated token, the rest of the input is lexed in DIRTY or DIRTY_AFTER_DOT, which have no restart point: a closer
//   typed anywhere later changes the unterminated token, so the editor must re-lex from it;
// - a few matches read several tokens past their end before JFlex backs up: dates and times (`@2015-02-04T14:34-01:0` is a DATETIME
//   up to `14:34`, then `-`, `01`, `:` and `0`), `@` before a broken date, and `%` before an unterminated `'` or backtick (read up
//   to the end of the input). The tokens they may have read are lexed in LOOKAHEAD, which is YYINITIAL without restart points:
//   editing them can change the token before them. The editor itself re-lexes from two tokens before a change, which covers the
//   one-character look-ahead of every other rule.
// The state is all the lexer keeps, so FlexAdapter restarts it correctly.
package ch.qligier.jetbrains.plugin.fss.fhirpath.language;

import com.intellij.lexer.FlexLexer;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.TokenType;

import static ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.FhirPathTypes.*;

%%

%class FhirPathLexer
%implements FlexLexer
%unicode
%public
%function advance
%type IElementType

%{
  private boolean isDirty() {
    int state = yystate();
    return state == DIRTY || state == DIRTY_AFTER_DOT;
  }

  private boolean isAfterDot() {
    int state = yystate();
    return state == AFTER_DOT || state == DIRTY_AFTER_DOT;
  }

  /** Returns a token and sets the state for the next one. */
  private IElementType token(IElementType type) {
    return next(type, isDirty());
  }

  private IElementType next(IElementType type, boolean dirty) {
    boolean trivia = type == TokenType.WHITE_SPACE || type == LINE_COMMENT || type == BLOCK_COMMENT;
    boolean afterDot = type == DOT || (trivia && isAfterDot());
    if (dirty) yybegin(afterDot ? DIRTY_AFTER_DOT : DIRTY);
    else if (afterDot) yybegin(AFTER_DOT);
    else if (readsAhead(type)) yybegin(LOOKAHEAD);
    else yybegin(YYINITIAL);
    return type;
  }

  /**
   * True when the next token may lie within what this token's match read past its end. Dates and times back up over the
   * characters of a longer date or time that failed: '-', '+', ':', digits, '.' (lexed as DOT, so that what follows is in AFTER_DOT),
   * then one more character, which starts the token that ends LOOKAHEAD. `%` before an unterminated string or delimited identifier
   * read to the end of the input; the unterminated token after it then turns the rest of the input DIRTY.
   */
  private boolean readsAhead(IElementType type) {
    if (yycharat(0) == '@' || type == PERCENT) return true;
    return yystate() == LOOKAHEAD && (type == MINUS || type == PLUS || type == COLON || type == INTEGER);
  }

  /**
   * An unterminated token keeps only its first line; the rest is lexed again (F7). Nothing after the cut can pair with the opening
   * quote, since the unterminated pattern only matches when no closer follows. The rest of the input is lexed in the DIRTY states.
   */
  private IElementType cut(IElementType type) {
    for (int i = zzStartRead; i < zzMarkedPos; i++) {
      char c = zzBuffer.charAt(i);
      if (c == '\n' || c == '\r') {
        yypushback(zzMarkedPos - i);
        break;
      }
    }
    return next(type, true);
  }
%}

WHITE_SPACE             = [ \t\r\n]+
DIGIT                   = [0-9]
IDENTIFIER              = [A-Za-z_] [A-Za-z0-9_]*

// Block comments: the open form cannot contain "*/", so the terminated form wins when a closer exists
BLOCK_COMMENT_OPEN      = "/*" ([^*] | "*"+ [^*/])* "*"*

// Strings and delimited identifiers: a backslash escapes any character. The spec's `(ESC | .)*?` gives the same boundaries, except when
// no later quote closes the string: it then ends the string at its last \' (F7). The open forms cannot contain their closer, so the
// terminated forms win when a closer exists.
STRING_TERMINATED       = ' ([^'\\] | \\[^])* '
STRING_OPEN             = ' ([^'\\] | \\[^])* \\?
DQ_STRING_TERMINATED    = \" ([^\"\\] | \\[^])* \"
DQ_STRING_OPEN          = \" ([^\"\\] | \\[^])* \\?
DELIMITED_TERMINATED    = ` ([^`\\] | \\[^])* `
DELIMITED_OPEN          = ` ([^`\\] | \\[^])* \\?

// Dates and times (the spec's fragments); a time may carry a zone here, which FhirPathLexicalChecks reports (F8)
DATE_FORMAT             = {DIGIT}{4} ("-" {DIGIT}{2} ("-" {DIGIT}{2})?)?
TIME_FORMAT             = {DIGIT}{2} (":" {DIGIT}{2} (":" {DIGIT}{2} ("." {DIGIT}+)?)?)?
ZONE                    = "Z" | [+\-] {DIGIT}{2} ":" {DIGIT}{2}

%state AFTER_DOT, LOOKAHEAD, DIRTY, DIRTY_AFTER_DOT

%%

// Reserved words (F3); not after '.', where they are names (F4). Before the IDENTIFIER rule, which they tie with.
<YYINITIAL, LOOKAHEAD, DIRTY> {
  "and"                     { return token(KW_AND); }
  "or"                      { return token(KW_OR); }
  "xor"                     { return token(KW_XOR); }
  "implies"                 { return token(KW_IMPLIES); }
  "div"                     { return token(KW_DIV); }
  "mod"                     { return token(KW_MOD); }
  "is"                      { return token(KW_IS); }
  "as"                      { return token(KW_AS); }
  "in"                      { return token(KW_IN); }
  "contains"                { return token(KW_CONTAINS); }
  "true"                    { return token(KW_TRUE); }
  "false"                   { return token(KW_FALSE); }
}

<YYINITIAL, AFTER_DOT, LOOKAHEAD, DIRTY, DIRTY_AFTER_DOT> {
  {WHITE_SPACE}             { return token(TokenType.WHITE_SPACE); }

  "//" [^\r\n]*             { return token(LINE_COMMENT); }
  "/*" ~"*/"                { return token(BLOCK_COMMENT); }
  {BLOCK_COMMENT_OPEN}      { return cut(BLOCK_COMMENT); }

  {STRING_TERMINATED}       { return token(STRING); }
  {STRING_OPEN}             { return cut(STRING); }
  {DQ_STRING_TERMINATED}    { return token(STRING); }
  {DQ_STRING_OPEN}          { return cut(STRING); }
  {DELIMITED_TERMINATED}    { return token(DELIMITED_IDENTIFIER); }
  {DELIMITED_OPEN}          { return cut(DELIMITED_IDENTIFIER); }

  // Variables (F5): `%` before anything else is PERCENT, so that `% name` and a half-typed `%` still parse
  "%" ({IDENTIFIER} | {DELIMITED_TERMINATED} | {STRING_TERMINATED})
                            { return token(ENV_VARIABLE); }
  "%"                       { return token(PERCENT); }
  "$" [A-Za-z0-9_]*         { return token(SPECIAL_VARIABLE); }

  "@" {DATE_FORMAT} "T" ({TIME_FORMAT} {ZONE}?)?
                            { return token(DATETIME); }
  "@" {DATE_FORMAT}         { return token(DATE); }
  "@T" {TIME_FORMAT} {ZONE}?
                            { return token(TIME); }

  {DIGIT}+ "L"              { return token(LONG_NUMBER); }
  {DIGIT}+ "." {DIGIT}+     { return token(DECIMAL); }
  {DIGIT}+                  { return token(INTEGER); }

  {IDENTIFIER}              { return token(IDENTIFIER); }

  "."                       { return token(DOT); }
  ","                       { return token(COMMA); }
  "("                       { return token(LPAREN); }
  ")"                       { return token(RPAREN); }
  "["                       { return token(LBRACKET); }
  "]"                       { return token(RBRACKET); }
  "{"                       { return token(LBRACE); }
  "}"                       { return token(RBRACE); }
  ":"                       { return token(COLON); }
  "+"                       { return token(PLUS); }
  "-"                       { return token(MINUS); }
  "*"                       { return token(STAR); }
  "/"                       { return token(SLASH); }
  "&"                       { return token(AMP); }
  "|"                       { return token(PIPE); }
  "<="                      { return token(LE); }
  "<"                       { return token(LT); }
  ">="                      { return token(GE); }
  ">"                       { return token(GT); }
  "="                       { return token(EQ); }
  "~"                       { return token(EQUIV); }
  "!="                      { return token(NE); }
  "!~"                      { return token(NEQUIV); }

  // `!` alone, `@` without a date, `\`, `#`, non-ASCII characters outside strings and comments, other Unicode spaces, ...
  [^]                       { return token(TokenType.BAD_CHARACTER); }
}
