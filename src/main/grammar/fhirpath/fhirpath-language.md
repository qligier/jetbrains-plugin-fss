# FHIRPath for grammar writers

This document describes FHIRPath for parsing purposes: what the language looks like at the token and expression level,
which parts
are hard to parse, and how often each construct occurs in real expressions. It then records the design of the JFlex
lexer and the
Grammar-Kit grammar. FHIRPath is much smaller than FSH, so this one document covers what `fsh-language.md` and
`grammar-kit-design.md` cover for FSH.

**Sources:**

- **The grammar**: `fhirpath.g4` of `HL7/FHIRPath` at `0e05192`, identical to the published 3.1.0-ballot grammar. That
  version is the
  target (PLAN-fhirpath.md, decision 1), and it accepts every 2.0.0 expression with the same tree. The spec text,
  `input/pages/index.md`, is read at the same commit. Where the text and the grammar disagree, §1.9 says so.
- **The expression corpus**: 11,302 unique expressions (35,433 occurrences). They
  come from FSH projects (5,239), the HL7, fhirpath.js and Firely test suites (3,335), the spec examples (638) and the
  FHIR core
  packages (2,362).
- **Three reference parsers**:
    - **O1**, the spec grammar (ANTLR);
    - **O2**, fhirpath.js 5.2.3;
    - **O3**, the HL7 Java engine (`org.hl7.fhir.r5` 7.0.9), which the IG Publisher runs.

  Where they disagree:
- **123 hand-written edge cases** (85, then 17 term kinds for M2 and 21 cases of 3.1 syntax for M3)

Counts are of unique expressions unless they say "occurrences". An expression counts as "FSH" when at least one of its
occurrences is
in FSH. The examples are hand-written; corpus expressions are not committed.

## 1. Lexical structure

### 1.1 Whitespace and comments

- **Whitespace** is space, tab, CR and LF (`WS: [ \r\n\t]+`). Newlines carry no meaning: 352 expressions span several
  lines (FSH 293). Other Unicode spaces are not whitespace.
- **Comments** are `//` to the end of the line, and `/* … */`. Outside the spec examples they are rare: 519 expressions
  have a line
  comment, 506 of them spec statements with a trailing comment. 44 have a block comment, 36 of them FSH.
- `a//b` is `a` followed by a comment: outside strings, `//` always starts one. An unquoted URL breaks there (5 FSH
  expressions,
  §4.4).
- An unterminated `/*` is a syntax error for all three oracles.

### 1.2 Identifiers

- `IDENTIFIER: ([A-Za-z] | '_')([A-Za-z0-9] | '_')*`, ASCII only. Non-ASCII characters are valid in strings, delimited
  identifiers
  and comments (44 expressions contain one).
- O3 rejects a leading `_` (3 expressions, 1 FSH).
- **Delimited identifiers** `` `…` `` take the string escapes and may span lines (31 expressions). They name what is not
  an identifier:
  `` text.`div` ``, `` %`vs-1` ``.

### 1.3 Keywords

The grammar has no keyword list. ANTLR turns every word written in a parser rule into its own token, so none of these
words is an
`IDENTIFIER`. The `identifier` rule then takes seven of them back as names: `as`, `contains`, `in`, `is`, `asc`, `desc`,
`sort`.

| Words                                                                                       | Role                                                         | Name in the spec grammar | Corpus                                                           |
|---------------------------------------------------------------------------------------------|--------------------------------------------------------------|--------------------------|------------------------------------------------------------------|
| `and`, `or`, `xor`, `implies`                                                               | logical operators                                            | no, needs backticks      | operators in 1,128 / 1,239 / 89 / 1,073 expressions; never names |
| `div`, `mod`                                                                                | arithmetic operators                                         | no                       | operators in 109; `div` as a member in 5 (`text.div`)            |
| `is`, `as`                                                                                  | type operators, and the functions `is()` and `as()`          | yes                      | §2.3                                                             |
| `in`, `contains`                                                                            | membership operators; `contains()` is also a string function | yes                      | §2.3                                                             |
| `true`, `false`                                                                             | boolean literals                                             | no                       | never names                                                      |
| `sort`, `asc`, `desc`                                                                       | 3.x: `sort()` with directions                                | yes                      | `sort()` in 18, directions in 4                                  |
| `year`, `month`, `week`, `day`, `hour`, `minute`, `second`, `millisecond` and their plurals | calendar units of quantities                                 | no                       | units in 338; never names                                        |
| `$this`, `$index`, `$total`                                                                 | special variables                                            | (not words)              | 507 expressions (FSH 298)                                        |

Engines are more lenient than the grammar. O3 accepts any keyword as a member name (`a.div`, `a.true`, `a.year`), and
the r6 tests
expect `text.div` to parse: 4 tests labelled valid that O1 rejects. The spec asks for backticks: `` text.`div` ``.

### 1.4 Strings and escapes

- **Strings** are single-quoted and may span lines (23 expressions, FSH 1).
- **Listed escapes**: `` \` `` `\'` `\"` `\\` `\/` `\f` `\n` `\r` `\t` `\uXXXX`. `\"` is new in 3.x; the 2.0.0 lexer
  already accepted
  it.
- **Any other escaped character** is lexically valid: the grammar's `(ESC | .)*?` lets `.` take the backslash. The spec
  text says the
  backslash is then ignored, so `'\p'` is `'p'`. O3 rejects such strings, and also a `\u` without four hexadecimal
  digits: 18
  expressions, 6 of them FSH. In FSH these are regexes: an author who writes `\d` gets `d` by the spec and a syntax
  error in the IG
  Publisher. 59 expressions (FSH 33) escape the backslash properly (`'\\d'`), and 331 call `matches()`,
  `replaceMatches()` or
  `matchesFull()` (FSH 243).
- **`'\'`**: the spec text calls it an empty string. The grammar's non-greedy loop reads `\'` as an escape when a later
  quote closes
  the string, and otherwise ends the string at its last `\'`, the backslash as a plain character: `'a\' + b` and
  `'a\'.length()`
  parse (one string, then `+ b`), while in `'a\' + 'b'` the string runs on to the second quote and the last one is
  unterminated (checked on O2).
- **Double quotes** do not make a string. 4 expressions use them (FSH 2), and all three oracles reject them. O3's lexer
  has an
  option for them (`allowDoubleQuotes`), off in the oracle runs.

### 1.5 Numbers

- `INTEGER: [0-9]+`, `DECIMAL: [0-9]+ '.' [0-9]+`, and in 3.x `LONGNUMBER: [0-9]+ 'L'` (95 expressions, tests and spec
  only; O3
  rejects them).
- No sign (that is the polarity operator), no exponent (`1e5` is `1` then the name `e5`), and no `.5`.
- `5.toString()` is a call on `5`, because `5.` is not a decimal.
- Leading zeros are valid in the grammar ("like CQL and XSD", says its comment). O3 rejects them in decimals (4
  expressions, tests
  only).

### 1.6 Dates and times

| Token      | Pattern                                                                    | Example                             |
|------------|----------------------------------------------------------------------------|-------------------------------------|
| `DATE`     | `@YYYY(-MM(-DD)?)?`                                                        | `@2015-02`                          |
| `DATETIME` | a date, `T`, then an optional time with an optional zone (`Z` or `±hh:mm`) | `@2015T`, `@2015-02-04T14:34-01:00` |
| `TIME`     | `@T hh(:mm(:ss(.fff)?)?)?`, no zone                                        | `@T14:30`                           |

- `@2015T` is a datetime with no time.
- After a time, `-01:00` is a zone, not a subtraction.
- Corpus: dates in 276 expressions (FSH 4), datetimes in 223, times in 146; none of the datetimes or times are in FSH.
- **Times with a zone**: the spec text's table of lexical elements shows one, the grammar does not, and the 2 test
  expressions with
  `@T…Z` expect an error. O3 accepts them.

### 1.7 Quantities

- **Shape**: `(INTEGER | DECIMAL) unit?`, where the unit is a string (UCUM) or one of the 16 calendar words. `5 mg` is
  an error.
- **The space before the unit is optional**: `5'mg'` is valid, though no corpus expression leaves it out.
- **Corpus**: UCUM units in 390 expressions (FSH 10), calendar units in 338 (FSH 60).

### 1.8 Variables

**Environment variables** follow `externalConstant: '%' (identifier | STRING)`:

- **Two tokens in the grammar**, so `% resource` is valid. The spec text calls `%name` a token, and O3 rejects the
  space. No corpus
  expression has one.
- **`%'vs-1'`**, a string after `%`, is kept by the spec for backward compatibility. O3 rejects it (2 expressions);
  backticks work
  everywhere: `` %`vs-1` ``.
- **Hyphens**: `%vs-1` is `%vs - 1` in the spec grammar, but one variable for O3. 42 FSH expressions in 3 projects (94
  occurrences)
  have such names, with prefixes like `ValueSet-`.
- **Names**: 515 distinct. The most frequent (expressions in all sources / in FSH): `%resource` 623/565, `%factory`
  96/4, `%context`
  68/42, `%patient` 68/68, `%age` 55/55.

**Special variables** are `$this`, `$index` and `$total`, each its own token. `$foo` is a lexer error for all three
oracles.
Grammatically they are invocations: `a.$this` is valid.

### 1.9 Where the spec text and the grammar disagree

| Topic                    | Spec text                              | Grammar                                            | O3                      | We follow                                   |
|--------------------------|----------------------------------------|----------------------------------------------------|-------------------------|---------------------------------------------|
| Keywords usable as names | `as`, `contains`, `is`                 | also `in`, `asc`, `desc`, `sort`                   | any keyword after `.`   | the grammar, plus O3's names after `.` (F4) |
| Time literals            | the lexical table shows a zone         | no zone                                            | accepts a zone          | the grammar, leniently (F8)                 |
| `'\'`                    | an empty string                        | a backslash, when no later quote closes the string | error                   | neither: an unterminated string (F7)        |
| Unknown escapes          | the backslash is ignored               | accepted                                           | error                   | the grammar, with a warning (F13)           |
| `%name`                  | a token                                | two tokens                                         | one token, with hyphens | one token (F5)                              |
| Empty collection         | written `{ }` in the table of literals | `'{' '}'`: two tokens                              | `{}` only               | the grammar, with a warning (F13)           |

---

## 2. Syntax

### 2.1 Precedence and associativity

From highest to lowest, as in the grammar's alternatives and the spec's precedence table:

| Level | Operators           | Spec alternative            | Our node (F10)        |
|-------|---------------------|-----------------------------|-----------------------|
| 1     | `.` invocation      | `#invocationExpression`     | `invocation_expr`     |
| 2     | `[]` indexer        | `#indexerExpression`        | `index_expr`          |
| 3     | unary `+` `-`       | `#polarityExpression`       | `polarity_expr`       |
| 4     | `*` `/` `div` `mod` | `#multiplicativeExpression` | `multiplicative_expr` |
| 5     | `+` `-` `&`         | `#additiveExpression`       | `additive_expr`       |
| 6     | `is` `as`           | `#typeExpression`           | `type_expr`           |
| 7     | `\|`                | `#unionExpression`          | `union_expr`          |
| 8     | `<` `>` `<=` `>=`   | `#inequalityExpression`     | `inequality_expr`     |
| 9     | `=` `~` `!=` `!~`   | `#equalityExpression`       | `equality_expr`       |
| 10    | `in` `contains`     | `#membershipExpression`     | `membership_expr`     |
| 11    | `and`               | `#andExpression`            | `and_expr`            |
| 12    | `xor` `or`          | `#orExpression`             | `or_expr`             |
| 13    | `implies`           | `#impliesExpression`        | `implies_expr`        |

- **Every binary operator is left-associative**, `implies` included: `a = b = c` is `(= (= a b) c)`, and
  `a implies b implies c` is
  `(implies (implies a b) c)`.
- **Some levels differ from other languages**:
    - `a | b = c` is `(= (| a b) c)`;
    - `a xor b or c` is `(or (xor a b) c)`;
    - `-5.abs()` is `(neg (. 5 (call abs)))`.
- **No other operators**: `!a`, `a <> b`, `a == b` and `a && b` are errors.
- **Chains are long, nesting is shallow** (§2.6). The longest chain of one operator has 67 operands (`|`, a package
  expression).

### 2.2 Invocations, functions and indexers

- **After `.` comes an invocation**: a name, a function call or a special variable. `a.(b)` is an error (O3 accepts it:
  1 FSH
  expression), and so is `a..b`.
- **A term that starts with a name** is an invocation on the implicit focus: `where(x)`, `name`, `$this`.
- **Arguments are expressions**, even when they name a type (§2.4). A trailing comma is an error; O3 accepts it.
- **Argument counts are not syntax.** O3 checks them while parsing, against the functions it knows, and stops at the
  first wrong one (102 expressions). `functions.json` in the spec repository has the signatures for an annotator.
- **Indexers chain**: `x[0][1]` is valid. O3 rejects it.

### 2.3 Keywords used as names

Expressions using each word in each role, by the O1 tree:

| Word       | Operator | Function | Member after `.` |
|------------|---------:|---------:|-----------------:|
| `in`       |      178 |        5 |                0 |
| `contains` |       42 |       64 |                3 |
| `is`       |      277 |      105 |                0 |
| `as`       |      163 |      100 |                0 |
| `sort`     |        — |       18 |                0 |

- **Position decides.** After a complete operand, these words can only be operators. At the start of a term or after
  `.`, they can
  only be names. Nothing in between is ambiguous, since FHIRPath has no juxtaposition. `contains('x')` is a call on the
  focus, and
  `a contains 'x'` a membership test.
- **Reserved words after `.`**: `div` as a member name occurs in 5 expressions (1 FSH, 4 r6 tests). No expression uses
  `and`, `or`,
  `implies`, `true`, `false` or a calendar unit as a name.

### 2.4 Type specifiers

- **After `is` and `as` comes a qualified name**, not an expression (`typeSpecifier: qualifiedIdentifier`). The name is
  greedy:
  `a as T.b` is `(as a T.b)`, not member `b` of `a as T`. `(a as T).b` takes the member, and `a is (T)` is an error.
- **Corpus**: `is`/`as` operators occur in 436 expressions; 14 qualify the type (`FHIR.string`). None has a lowercase
  last segment
  outside the `FHIR.` and `System.` primitives, so no corpus expression seems to have meant a member access there.
- **As function arguments**, type names are ordinary expressions: `a.ofType(FHIR.Patient)` passes `(. FHIR Patient)`.
  The calls
  `ofType()`, `is()` and `as()` occur in 1,165 expressions, 38 of them with a qualified argument.
- O3 keeps only two segments of a qualified type (`a is T.b.c` checks `T.b`). It also loses the type when another
  operator follows (§3.2).

### 2.5 3.x syntax

- **Sort directions**: `sort(a asc, b desc)`. The grammar has a rule of its own for `sort`. Elsewhere, `asc` and `desc`
  are names.
- **Instance selectors**:
    - with a type name: `Coding { code: 'x', system: 'y' }`. The type may be qualified: `a.T { … }` is a selector of
      type `a.T`;
    - anonymous (3.1): `{ a: 1 }`;
    - empty: `{:}`.

  `{}` is still the empty collection, and `T {}` is an error.
- **Long numbers**: `5L`.
- **Corpus**: 109 expressions, all in tests and spec examples (95 long numbers, 10 selectors, 4 directions). O3 knows
  none of these.
  O2 lacks the anonymous selector.

### 2.6 Sizes and nesting

Tokens and O1 tree depth per expression, and the deepest parenthesis nesting:

| Group    | Tokens: median / p99 / max | Depth: median / p99 / max | Parentheses max |
|----------|----------------------------|---------------------------|----------------:|
| FSH      | 17 / 248 / 2,007           | 5 / 18 / 65               |              64 |
| Tests    | 7 / 38 / 208               | 2 / 8 / 18                |               6 |
| Spec     | 6 / 34 / 80                | 2 / 6 / 17                |               4 |
| Packages | 3 / 119 / 779              | 1 / 17 / 70               |               6 |
| All      | 10 / 187 / 2,007           | 3 / 17 / 70               |              64 |

FSH expressions are the long ones (median 88 characters, maximum 8,384). Performance tests need them; the test suites
never exceed
208 tokens.

---

## 3. Where implementations differ

Details and every category: [`SUMMARY.md`](../oracle/fhirpath/SUMMARY.md).

|          | O1 spec grammar | O2 fhirpath.js |             O3 HL7 Java engine |
|----------|----------------:|---------------:|-------------------------------:|
| Accepted |          11,248 |         11,246 |                         11,015 |
| Rejected |              54 |   56 (1 crash) | 287 (102 at an argument count) |

All three accept 11,007 expressions and reject 46. O1 and O2 build the same tree for all 11,007, and differ in verdict
only on the
anonymous selector. O3 differs from O1 on 249 verdicts and 87 trees.

### 3.1 Verdicts

| Category                                           | Example          | Expressions (FSH) | Who        | Our plan                                                |
|----------------------------------------------------|------------------|------------------:|------------|---------------------------------------------------------|
| Long literals, sort directions, instance selectors | `2 + 5L`         |           109 (0) | O3 rejects | accept; warn for the IG Publisher and for 2.0.0 targets |
| Unknown escapes                                    | `'\d'`, `'\u12'` |            18 (6) | O3 rejects | accept, warn (`\d` reads as `d`)                        |
| `{ }` with a space                                 | `{ }`            |             3 (0) | O3 rejects | accept, warn                                            |
| `%` and a string                                   | `%'vs-1'`        |             2 (0) | O3 rejects | accept, warn                                            |
| Leading zeros                                      | `00.5`           |             4 (0) | O3 rejects | accept, warn                                            |
| Leading `_`                                        | `_a`             |             3 (1) | O3 rejects | accept, warn                                            |
| Argument counts                                    | `(1).exp(2)`     |           102 (7) | O3 stops   | accept; an annotator from `functions.json`, later       |
| Reserved word after `.`                            | `text.div`       |             5 (1) | O3 accepts | accept, warn (decision 1)                               |
| Time with a zone                                   | `@T14:34:28Z`    |             2 (0) | O3 accepts | error, after lexing it as one token (F8)                |
| Parentheses after `.`                              | `a.(b)`          |             1 (1) | O3 accepts | reject                                                  |
| Anonymous selector                                 | `{ a: 1 }`       |             2 (0) | O2 rejects | accept, warn (O3 rejects it too)                        |

Our plan follows O1, with two exceptions:

- **Lenient where O3 is more lenient**: the names after `.`, decision 1.
- **One token, then an annotator error**, where the error is better reported on one token than in pieces: times with a
  zone.

### 3.2 Engine quirks

Five categories, where O3 accepts an expression but builds another tree:

- **Three evaluate wrongly** (the first three rows below). Evaluating examples confirmed them (6.7.11, 7.0.0 and 7.0.9
  agree), and so
  does the engine's source. The IG Publisher then checks an invariant other than the one written.
- **The other two** are a lost type name, and a variable that the spec grammar reads as a subtraction.

| Category                | Example                        | Evaluates as                           | Expressions (FSH) | Workaround                                 |
|-------------------------|--------------------------------|----------------------------------------|------------------:|--------------------------------------------|
| Dropped operators       | `name[0].family = 'Z' or true` | `name[0].family`                       |            19 (3) | `(name[0].family) = 'Z' or true` (checked) |
| Sign after an operator  | `1 + -1 = 0`                   | false: the sign becomes 0              |            15 (1) | `1 + (-1) = 0` (checked)                   |
| Leading sign over a sum | `-4.5 + 4.5 = 0`               | `-(4.5 + 4.5) = 0`, false              |             2 (0) | `(-4.5) + 4.5 = 0` (checked)               |
| Type operand            | `a as T + 1`                   | the type name is lost                  |             1 (1) | `(a as T) + 1`                             |
| Hyphenated variable     | `%vs-1`                        | one variable (the spec: a subtraction) |           42 (42) | `` %`vs-1` ``                              |

- **The operators are dropped only after a leading indexer**: when the first term of the expression carries one.
  Elsewhere, as in
  `Patient.name[0].family = 'Z' or true`, the engine gets it right.
- **A sixth category**, a leading sign over a product (`-2 * 3` read as `-(2 * 3)`), gives the same value and needs no
  warning.

### 3.3 What the test suites expect

- **Labelled valid**: 3,125 test expressions. O1 rejects 4 of them, all `.div`.
- **Labelled `syntax`**: 7. O1 accepts 5 of them: 4 argument-count errors and one malformed `\u`. The HL7 suites use
  `syntax` for
  errors that an engine finds while parsing, so the bench must not count these 5 as negatives for the grammar
  (PLAN-fhirpath.md,
  Phase 4).

---

## 4. FHIRPath inside FSH

### 4.1 Hosts

FSH occurrences per host. **Inserted** counts those in a RuleSet body; **substituted** counts those produced by a
parameterized RuleSet
substitution, which have no source text of their own.

| Host                        | FSH form                                                        | Occurrences | Inserted | Substituted |
|-----------------------------|-----------------------------------------------------------------|------------:|---------:|------------:|
| Slicing discriminator       | `* ^slicing.discriminator.path = "…"`                           |       8,022 |      918 |         793 |
| Invariant                   | `Expression: "…"`                                               |       4,487 |       11 |          11 |
| Expression datatype         | `….expression = "…"` with a sibling `language = #text/fhirpath` |       2,749 |       67 |          28 |
| `dynamicValue.path`         | PlanDefinition, ActivityDefinition                              |       1,543 |    1,294 |       1,294 |
| SearchParameter             | `* expression = "…"` in an Instance of SearchParameter          |       1,422 |        0 |           0 |
| TestScript                  | `assert.expression`, `variable.expression`, …                   |       1,321 |    1,178 |       1,127 |
| Other `expression` elements | kind unknown                                                    |          76 |        0 |           0 |
| Extension context           | quoted `Context:` items                                         |          27 |        0 |           0 |
| Constraint                  | `* ^constraint[+].expression = "…"`                             |          22 |        0 |           0 |
| OperationOutcome            | `issue.expression`                                              |          21 |        0 |           0 |
| GraphDefinition             | `link.path`                                                     |          11 |        0 |           0 |
| Context invariant           | `* ^contextInvariant = "…"`                                     |           9 |        0 |           0 |
| SubscriptionTopic           | `fhirPathCriteria`                                              |           4 |        0 |           0 |

- **Totals**: 19,714 occurrences in 909 projects. 16,461 have their own source text. 3,253 come from substitutions.
- **Host text that differs from the expression**: 92 occurrences are triple-quoted strings and 98 quoted strings with an
  FSH escape.
  32 are unquoted values, which SUSHI accepts (`* ^slicing.discriminator.path = coding`).
- **Recognition**: Phase 1 classified each string by the FHIR element it sets, with `corpus/fhirpath/scripts/hosts.mjs`.
  Many hosts
  are found by a path suffix alone. Others need the resource type (`SearchParameter.expression`, TestScript), and the
  Expression
  datatype needs its sibling `language`. 9,564 strings were left out because their host says they are not FHIRPath:
  extension
  contexts of type `element` (6,385), CQL (2,802), `x-fhir-query` (249) and a few others.

### 4.2 RuleSets

- **Plain RuleSets** hold FHIRPath whose host depends on where they are inserted. Phase 1 classified such a rule in the
  entity of the
  first `insert`, which an editor cannot afford for every string.
- **Parameterized RuleSets** hold `{param}` placeholders. The 3,253 substituted occurrences only exist after
  substitution: an
  expression like `{path}.exists()` is not FHIRPath until then. FHIRPath's own braces (`{}`, `T { a: 1 }`) do not help
  tell the two
  apart.

### 4.3 Escaping layers

An expression in FSH passes through up to three escaping layers: the FSH string, the FHIRPath string, and the regex
inside it. SUSHI
decodes the FSH layer differently in quoted and triple-quoted strings:

| FSH string | SUSHI decodes                                                                                                                            | Host text → FHIRPath text                                 |
|------------|------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------|
| `"…"`      | `\"` `\\` `\n` `\r` `\t` `\uXXXX`; any other escape is an FSH error (D8)                                                                 | `"code.matches('^\\\\d+$')"` → `code.matches('^\\d+$')`   |
| `"""…"""`  | `\n` `\r` `\t` `\uXXXX` only: `\\` and `\"` stay as written. It also strips the common indentation and drops a blank first and last line | `"""code.matches('^\\d+$')"""` → `code.matches('^\\d+$')` |

In both rows the FHIRPath string `'^\\d+$'` is the regex `^\d+$`. A quoted host with only two backslashes,
`"code.matches('^\\d+$')"`, gives the FHIRPath text `code.matches('^\d+$')`: by the spec that string is the regex
`^d+$`, and for the
IG Publisher it is a syntax error (§1.4).

### 4.4 What the spec grammar rejects in FSH

39 FSH expressions, 37 of which O3 rejects too, so they fail in the IG Publisher:

| Cause                        | Expressions |
|------------------------------|------------:|
| Prose, XPath, typos          |          12 |
| Unbalanced parentheses       |          10 |
| Unquoted URL                 |           5 |
| Template placeholder `{{…}}` |           3 |
| FSH code with `#`            |           3 |
| List in braces `{'a', 'b'}`  |           2 |
| Double quotes                |           2 |
| Parentheses after `.`        |           1 |
| Reserved word after `.`      |           1 |

All of these are author mistakes or text that is not FHIRPath. The grammar must report each one locally (F12), without
hiding the
rest of the expression.

---

## 5. Decisions

### F1: classic `PsiBuilder` parser with expression parsing

- **Generated code**: classic `GeneratedParserUtilBase` code, for build 242 compatibility, as D1.
- **Expressions**: Grammar-Kit's priority-based expression parsing (HOWTO §2.4): an `expr` rule whose alternatives are
  listed from
  the lowest priority to the highest. Binary, prefix and postfix rules then become a Pratt-style loop: no left
  recursion, and
  linear time.
- **Toolchain facts**: the FSH findings apply as they are
  ([grammar-kit-design §1.2](grammar-kit-design.md#12-grammar-kit)):
    - `recoverWhile` runs even when its rule does not start;
    - a pinned rule reports an error only where expected variants exist;
    - `remapCurrentToken` survives a rollback;
    - rule names must not clash with `PsiElement` getters (`name`, `reference`, `context`).
- **Operators pin** (checked in grammar-kit 2023.3.4's `ExpressionGeneratorHelper`): the generated code exits an
  operator
  alternative pinned, `exit_section_(b, l, m, TYPE, r, true, null)`. `a and` thus keeps its `and_expr` node, with an
  error for the
  missing operand.

### F2: conventional tokens

FHIRPath needs no word-level tokens (D2): its spec lexer is conventional, with operators and names as separate tokens.
Our tokens
follow the spec's lexer rules, with three changes: one-token variables (F5), names after `.` (F4), and leniency (F7,
F8).

| Token                                                                                                                          | Shape                                                        | Notes                                                                 |
|--------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------|-----------------------------------------------------------------------|
| `WHITE_SPACE`                                                                                                                  | `[ \t\r\n]+`                                                 | the spec's set                                                        |
| `LINE_COMMENT`                                                                                                                 | `//` to the end of the line                                  |                                                                       |
| `BLOCK_COMMENT`                                                                                                                | `/* … */`                                                    | F7                                                                    |
| `KW_AND`, `KW_OR`, `KW_XOR`, `KW_IMPLIES`, `KW_DIV`, `KW_MOD`, `KW_IS`, `KW_AS`, `KW_IN`, `KW_CONTAINS`, `KW_TRUE`, `KW_FALSE` | the 12 reserved words                                        | F3; never after `.` (F4)                                              |
| `IDENTIFIER`                                                                                                                   | `[A-Za-z_][A-Za-z0-9_]*`                                     | any other word, and any word after `.`                                |
| `DELIMITED_IDENTIFIER`                                                                                                         | `` `…` `` with escapes, over several lines if needed         | F7                                                                    |
| `STRING`                                                                                                                       | `'…'` with escapes, over several lines if needed; also `"…"` | F7, F8                                                                |
| `INTEGER`, `DECIMAL`, `LONG_NUMBER`                                                                                            | `[0-9]+`, `[0-9]+\.[0-9]+`, `[0-9]+L`                        | leading zeros accepted                                                |
| `DATE`, `DATETIME`, `TIME`                                                                                                     | §1.6                                                         | `TIME` may carry a zone (F8)                                          |
| `ENV_VARIABLE`                                                                                                                 | `%` followed by a word, a delimited identifier or a string   | F5                                                                    |
| `SPECIAL_VARIABLE`                                                                                                             | `$[A-Za-z0-9_]*`                                             | F5                                                                    |
| `DOT` `COMMA` `LPAREN` `RPAREN` `LBRACKET` `RBRACKET` `LBRACE` `RBRACE` `COLON`                                                | `.` `,` `(` `)` `[` `]` `{` `}` `:`                          |                                                                       |
| `PLUS` `MINUS` `STAR` `SLASH` `AMP` `PIPE`                                                                                     | `+` `-` `*` `/` `&` `\|`                                     |                                                                       |
| `LT` `LE` `GT` `GE` `EQ` `EQUIV` `NE` `NEQUIV`                                                                                 | `<` `<=` `>` `>=` `=` `~` `!=` `!~`                          |                                                                       |
| `PERCENT`                                                                                                                      | `%` with no name after it                                    | F5                                                                    |
| `BAD_CHARACTER`                                                                                                                | anything else                                                | `!` alone, `@` without a date, non-ASCII outside strings and comments |

JFlex matches the longest token, and the first rule wins a tie, as in ANTLR. The spec's non-greedy `.*?` loops become
explicit
patterns. Tokens lexed in `YYINITIAL` are restart points: the editor re-lexes from one of them, two tokens or more
before a change.
The other states mark the tokens that depend on more than that:

- **`AFTER_DOT`**, for the word after a `.` and the whitespace and comments before it (F4);
- **`DIRTY` and `DIRTY_AFTER_DOT`**, for the rest of the input after an unterminated token (F7);
- **`LOOKAHEAD`**, for the tokens that a match read past its end before JFlex backed up. A date or time backs up over a
  longer form
  that failed: `@2015-02-04T14:34-01:0` is a `DATETIME` up to `14:34`, then `-`, `01`, `:` and `0`, and completing the
  zone changes
  the `DATETIME`. So does `@` before a broken date, and `%` before an unterminated string, which read to the end of the
  input. The
  bench's editor re-lexing check found these (M0); every other rule reads one character past its end, which the two
  tokens cover.

### F3: keywords

- **The 12 reserved words are keyword tokens**: `and or xor implies div mod is as in contains true false`. They are
  almost always
  operators or literals (§1.3), the highlighter colors them from the lexer, and binary rules match them directly.
- **`sort`, `asc`, `desc` and the calendar units are `IDENTIFIER`s.** They are names far more often than not, and the
  grammar needs
  them in only two places: a unit after a number (F6), and a direction after a `sort()` argument (F11). There the parser
  matches the
  text: a text-matched token (`'asc'`) or an external helper like FSH's `nameToken` (spike 5).
- **Calendar words follow the strict list**: `5 day` and `5 days` are quantities, while `5 mg` is a number followed by a
  stray name,
  so an error.

### F4: names after `.`

- **After `.`, the lexer enters `AFTER_DOT`**, which outlives whitespace and comments. In that state, any word is an
  `IDENTIFIER`,
  keyword or not, and any other token returns to `YYINITIAL`.
- **The parser needs no remapping after `.`**, and the lexer-based highlighter colors `text.div`, `a.is(T)` and
  `name.contains('x')`
  as names. The grammar allows only an invocation after `.` (§2.2), so this is exact, not a heuristic.
- **Reserved words used this way** (`div`, `true`, a calendar unit) are accepted, as decision 1 says. An annotator warns
  that the spec
  asks for backticks, and offers to add them.
- **At the start of a term**, the parser accepts `is`, `as`, `contains` and `in` as names (`is(T)`, `contains('x')`). It
  remaps them to
  `IDENTIFIER` with an external rule, as D14 does. This is safe because every alternative in term position reads these
  words as
  names, so a remap that survives a rollback changes nothing. The lexer still colors them as keywords; the annotator
  recolors them
  as names, as for FSH (grammar-kit-design §10, spike 4).
- **Other keywords at the start of a term are errors**, as in the spec grammar, except `true` and `false`, which are
  literals there.

### F5: variables

- **`ENV_VARIABLE` is one token**: `%`, then an identifier's characters, a delimited identifier or a string. This makes
  `%resource` one
  leaf for highlighting and completion. Keywords are not special there: `%in` is one token.
- **Hyphens are not part of the name.** `%vs-1` stays `ENV_VARIABLE MINUS INTEGER`, as in the spec grammar. An annotator
  warns when
  `-` touches both its neighbors after a variable, since O3 reads one name there. Its quick fix writes `` %`vs-1` `` (42
  FSH
  expressions).
- **`PERCENT` covers a `%` followed by anything else.** The parser accepts `PERCENT` followed by a name or a string, so
  the spec-valid
  `% resource` parses. An annotator warns that O3 rejects it. A `%` alone is a parse error, with a node to complete in.
- **`SPECIAL_VARIABLE` is `$` and any name**, even an empty one. The parser accepts it where an invocation name may
  stand, and an
  annotator reports names other than `this`, `index` and `total`. A half-typed `$` thus still has a token to complete.

### F6: literals

- **Numbers, dates and times** use the spec patterns (§1.5, §1.6). `5.toString()` lexes as `INTEGER DOT IDENTIFIER`,
  since `DECIMAL`
  needs digits after the point.
- **Quantities are parsed**: `quantity_expr ::= (INTEGER | DECIMAL) (STRING | calendar_unit)`. Whitespace and comments
  may separate the
  number and the unit, as in the spec, so a lexer token could not cover them.
- **`{}` is `LBRACE RBRACE`**, as in the spec grammar. `{ }` parses too, and an annotator warns that O3 needs `{}`.

### F7: unterminated tokens

- **Same rule as D7.** `STRING`, `DELIMITED_IDENTIFIER` and `BLOCK_COMMENT` each have a terminated pattern and an
  unterminated one. The
  unterminated pattern matches only when no closer follows anywhere; its action pushes back everything after the end of
  the first
  line.
- **Why it matters**: in a host string, typing `'` before the closing quote would otherwise turn the rest of the
  expression into one
  string.
- **Annotator, not parse error**: the parser reads an unterminated string as a string; the annotator reports it. A
  comment is trivia,
  so only the annotator can report it anyway.
- **`'\'`** is an unterminated string for us: the lexer always reads `\'` as an escape. O1 accepts such a string
  whenever no later
  quote closes it (§1.4: `'a\' + b`), and O3 rejects it. No corpus expression has one; the bench's mutants do (a deleted
  closing
  quote after `\'`), and they are the mutants O1 accepts on which we report an error.

### F8: leniency in the lexer

These are one token each, with an annotator error:

- **A double-quoted string** (`"a"`, 4 expressions). The quick fix switches to single quotes.
- **A time with a zone** (`@T14:34:28Z`). The spec grammar would read `@T14:34:28` and then a stray `Z`. One token gives
  one clear
  message. O3 accepts it, but the spec and its tests say no.
- **A `$` name** other than `this`, `index` and `total` (F5).
- **An unterminated string, delimited identifier or comment** (F7).

Two more are lexically valid but get a warning, since O3 rejects them:

- **unknown escapes** (`\d`): the spec drops the backslash. The quick fix writes `\\d`;
- **malformed `\u` escapes**.

`BAD_CHARACTER` is left for characters that no rule covers.

### F9: precedence encoding

One rule per spec level (§2.1), listed lowest first. Primaries come last:

```
{
  extends(".*_expr")=expr
}

fhirpath_file ::= expr?

expr ::= implies_expr
       | or_expr
       | and_expr
       | membership_expr
       | equality_expr
       | inequality_expr
       | union_expr
       | type_expr
       | additive_expr
       | multiplicative_expr
       | polarity_expr
       | index_expr
       | qualified_invocation_expr
       | primary_group

implies_expr ::= expr KW_IMPLIES expr
or_expr ::= expr (KW_OR | KW_XOR) expr
and_expr ::= expr KW_AND expr
membership_expr ::= expr (KW_IN | KW_CONTAINS) expr
equality_expr ::= expr (EQ | EQUIV | NE | NEQUIV) expr
inequality_expr ::= expr (LT | LE | GT | GE) expr
union_expr ::= expr PIPE expr
type_expr ::= expr type_tail                               // postfix: ends in a type, not an expression
additive_expr ::= expr (PLUS | MINUS | AMP) expr
multiplicative_expr ::= expr (STAR | SLASH | KW_DIV | KW_MOD) expr
polarity_expr ::= (PLUS | MINUS) expr                      // prefix
index_expr ::= expr index_tail                             // postfix
private type_tail ::= (KW_IS | KW_AS) type_specifier { pin=1 }
private index_tail ::= LBRACKET expr index_junk? RBRACKET { pin=1 }
```

- **One node per spec level, not per operator.** The operator leaf tells `+` from `-`. That halves the node types, and
  the
  normalized-AST printer (F15) reads the operator text anyway.
- **Left associativity** is Grammar-Kit's default for binary rules; no rule needs `rightAssociative`.
- **`type_expr` is postfix**: its right side is a `type_specifier`, a node that wraps a qualified name. After it, the
  loop goes on, so
  `a as T + 1` gives `(+ (as a T) 1)`, as in O1 (spike 2).
- **Postfix tails are private rules that pin on their first token** (M1). Written inline, `expr LBRACKET expr RBRACKET`
  is classified
  as a binary rule, which parses the index at the indexer's own priority (`a[b + 1]` fails), and an inline postfix
  sequence does not
  pin, so `a is` and `a.` would lose their node.
- **The type name is greedy, except for a name followed by `(`**: `a is T.b.where(x)` is
  `(. (is a T.b) (call where x))`, as O1's
  adaptive prediction decides (`type_specifier ::= identifier type_segment*`,
  `private type_segment ::= DOT identifier !LPAREN`).
- **`polarity_expr` is a prefix rule.** Its operand is parsed at its own level, so `-5.abs()` is
  `(neg (. 5 (call abs)))` and
  `-a * b` is `(* (neg a) b)`. Prefix rules start a term at any priority, so `a * -b` parses.
- **Recursion only nests through parentheses, arguments and right operands**: a chain of one operator is a loop. The
  deepest corpus
  tree has 70 levels, and 64 parentheses are the deepest nesting. `recursion_guard_` stops at 1,000 levels by default
  (property
  `grammar.kit.gpub.max.level`, read in 2025.3's `GeneratedParserUtilBase`). Spike 7 measures the margin.

### F10: PSI shape

| Node                                                                   | Spec                                       | Normalized AST (oracle/fhirpath/README.md)                      |
|------------------------------------------------------------------------|--------------------------------------------|-----------------------------------------------------------------|
| `implies_expr` … `multiplicative_expr`                                 | the binary alternatives                    | `(op left right)`                                               |
| `type_expr`                                                            | `#typeExpression`                          | `(is x T)`, `(as x T)`                                          |
| `polarity_expr`                                                        | `#polarityExpression`                      | `(neg x)`, `(pos x)`                                            |
| `index_expr`                                                           | `#indexerExpression`                       | `([] x i)`                                                      |
| `invocation_expr`                                                      | `#invocationExpression`, `#invocationTerm` | `(. x name)`, `(call f args…)`, `(. x (call f args…))`, `$this` |
| `paren_expr`                                                           | `#parenthesizedTerm`                       | none: the grouping shows in the tree                            |
| `literal_expr`                                                         | `#literalTerm`, except quantities          | `#true`, `"s"`, `5`, `@2015`, `#empty`                          |
| `quantity_expr`                                                        | `#quantityLiteral`                         | `(qty 5 "mg")`, `(qty 3 months)`                                |
| `env_variable_expr`                                                    | `#externalConstantTerm`                    | `%name`                                                         |
| `instance_selector_expr`                                               | `#instanceSelectorTerm`                    | `(new T (a v)…)`, `(new _ …)`                                   |
| `argument_list`, `sort_argument`, `type_specifier`, `element_selector` |                                            | `(asc x)`, `(desc x)` for `sort_argument`                       |

- **One invocation node.** Members, function calls and special variables are one node type, `invocation_expr`, with the
  HOWTO's fake
  rule pattern:

  ```
  fake invocation_expr ::= (expr DOT)? invocation_name argument_list?
  qualified_invocation_expr ::= expr invocation_tail { elementType=invocation_expr }                    // postfix
  private invocation_tail ::= DOT invocation_name argument_list? { pin=1 }
  simple_invocation_expr ::= invocation_name argument_list? { elementType=invocation_expr }             // primary
  private invocation_name ::= identifier | SPECIAL_VARIABLE
  argument_list ::= LPAREN [argument (COMMA argument)*] RPAREN { pin=1 }
  ```

  Completion, references and annotators then handle one node type with three accessors: the qualifier (`getExpr()`), the
  name leaf
  and the argument list. A call is an invocation with an argument list. `$this(x)` parses, and an annotator reports it
  (`FhirPathTreeChecks`, F15).
- **`identifier`** is private: `IDENTIFIER`, `DELIMITED_IDENTIFIER`, or `is`, `as`, `contains`, `in` remapped (F4). PSI
  utilities
  return a name's decoded text (backticks removed, escapes decoded), which is what the oracles print.
- **`paren_expr` is kept as a node**, although the AST does not show it: quick fixes add and remove parentheses (§3.2).
- **No rule is called `name`**, to avoid the getter clash (F1).

**PSI API (M6).** The terms that completion, references and annotators look at implement small interfaces, through
`implements`/`mixin` attributes in `fhirpath.bnf` (classes in `psi/` and `psi/impl/`). Names, strings and constants come
decoded:

| Interface                 | Nodes                           | Accessors                                                                                                                                                                                                                       |
|---------------------------|---------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `FhirPathInvocation`      | `invocation_expr`               | `getQualifier()`, `getNameElement()`, `getInvokedName()`, `isSpecialVariable()`, `isFunctionCall()`, `getFunctionName()` (null for a member or a special variable), `getArguments()` (expressions and sort keys, junk left out) |
| `FhirPathConstant`        | `env_variable_expr`             | `getConstantName()` (`%'us-zip'` is `us-zip`), `getConstantForm()` (`NAME`, `DELIMITED`, `STRING`)                                                                                                                              |
| `FhirPathLiteral`         | `literal_expr`, `quantity_expr` | `getLiteralKind()`, `getStringValue()`, `getQuantityUnit()`                                                                                                                                                                     |
| `FhirPathTypeName`        | `type_specifier`                | `getSegmentElements()`, `getSegments()`, `getQualifiedName()`                                                                                                                                                                   |
| `FhirPathSelectorElement` | `element_selector`              | `getNameElement()`, `getElementName()`                                                                                                                                                                                          |
| `FhirPathSortKey`         | `sort_argument`                 | `getDirectionElement()`, `isDescending()`                                                                                                                                                                                       |

- **Damaged trees**: every accessor returns null or an empty list for what is missing (`a.` has no name), and never
  throws.
- **Decoding** is `FhirPathText`: `identifier` (backquotes and escapes), `string` (lenient, as the lexer: a
  double-quoted or
  unterminated string still has a value), `externalConstant` and `unescape`. `FhirPathText.text(element)` is the
  FHIRPath text of an
  element, the host's text decoded in an injection (F14), so the accessors give the same values inside FSH strings.
- **Checked** on the whole corpus (bench/README.md): the AST printer decodes with `FhirPathText`, so AST agreement holds
  the decoders
  to O1's. The PSI API check calls every accessor on every tree, damaged ones included, and compares the API's terms
  with the tree's (FhirPathTerms, held to O1's) on every tree without errors.

### F11: terms decided by lookahead

The primaries, in order:

```
private primary_group ::= quantity_expr | literal_expr | env_variable_expr | paren_expr
                        | instance_selector_expr | simple_invocation_expr
literal_expr ::= STRING | INTEGER | DECIMAL | LONG_NUMBER | DATE | DATETIME | TIME | KW_TRUE | KW_FALSE | LBRACE RBRACE
instance_selector_expr ::= &(type_specifier? LBRACE) type_specifier? LBRACE selector_body RBRACE { pin=3 }
private argument ::= expr sort_argument? argument_junk? | argument_junk
left sort_argument ::= <<sortDirection>>
```

- **Quantities before numbers.** A number followed by a string or a calendar word can only be a quantity.
- **`{}` before selectors.** `literal_expr` takes `{` `}` as the empty collection. Any other `{` starts a selector,
  pinned on the
  brace, so a CQL-style list `{'a', 'b'}` (2 FSH expressions) gets one error inside the selector.
- **A selector type is found by lookahead.** At the start of a term, the lookahead reads a qualified name and checks for
  `{`. If one
  follows, the term is a selector: `T { a: 1 }`, `a.T { a: 1 }`, and `T {}`, which then gets its error inside the
  selector, where a
  `:` or an element name is missing. If not, it is an ordinary invocation chain. The lookahead reads each chain at most
  once more,
  so parsing stays linear.
- **Sort directions are a `left` rule**, which wraps the argument before it. It is accepted in any argument list, and an
  annotator
  reports directions outside `sort()` (`FhirPathTreeChecks`, F15). This keeps the grammar free of a special case for the
  name
  `sort`. In O1, `where(a asc)` is a parse error; for us it is an annotator error with a clearer message. Only a plain
  `sort` takes
  directions: `` `sort` `` is an ordinary name, as in O1, where `sort` is a keyword.

### F12: error recovery

| Construct                        | Pin                  | On damage                                                                                                                                   |
|----------------------------------|----------------------|---------------------------------------------------------------------------------------------------------------------------------------------|
| binary operators                 | the operator         | missing right operand: the node stays, with an error (`a and`)                                                                              |
| `qualified_invocation_expr`      | `DOT`                | missing name: the node keeps its qualifier (`a.`), and an argument list after it is still read (`a.(b)`)                                    |
| `argument_list`                  | `LPAREN`             | missing `)`: the call node stays (`a.where(`)                                                                                               |
| an argument                      | —                    | junk after an argument, up to the `,` or `)` of its list with brackets balanced, becomes one error element. The other arguments still parse |
| `index_expr`, `paren_expr`       | `LBRACKET`, `LPAREN` | missing `]` or `)`                                                                                                                          |
| `instance_selector_expr`         | `LBRACE`             | elements recover at `,` and `}`                                                                                                             |
| `type_expr`, `env_variable_expr` | `is`/`as`, `%`       | missing type or name                                                                                                                        |
| `fhirpath_file`                  | —                    | text left after the expression is one error element (`a.where(b))`: the stray `)` is the only error)                                        |

- **Balanced junk needs a helper.** `recoverWhile` cannot balance brackets, because its predicate sees one token at a
  time. A
  hand-written helper does it, like FSH's `junkTokens`: `argumentJunk`, `parenJunk`, `indexJunk` and `selectorJunk` in
  `FhirPathParserUtil`, up to the `,` or closer of their construct.
- **A closer is missing when the text lacks one** (M5). Junk that starts with an operator, `.` or `[` is not junk when
  the text
  after it closes fewer brackets than are open before it: the closer was deleted or is not typed yet, so the construct
  ends there
  and the text goes on outside it (`a.exists( and b`: the call misses its `)`, and `and b` is the right operand).
- **Nothing is reported twice at the end of the text** (M5, the `closer` and `swallowed` helpers):
    - after an unterminated string, delimited name or comment, a missing closer or name is no error of its own: the
      token swallowed
      it, and the lexical check reports the token (`a.where(b = 'abc`);
    - after junk that ran to the end, the closers still open are no errors either: the junk's message says what is
      expected (`a.where(code = 'x'().exists()`). The error state records it; junk is consumed only after a pin, so it
      is never rolled back.

  `swallowed` is not an operand alternative: a private alternative in `primary_group` that is not an expression rule
  turns off
  Grammar-Kit's expression parsing (`expr` becomes left-recursive). So an operand missing at the end still gets its
  error.
- **Text after the expression** is left to the generated root, which makes it one error element and reports no second
  error where
  one was already reported (`{'a', 'b'}`: the selector's error only).
- **Messages** (M5): Grammar-Kit names a token by its `toString()`, which the PSI dumps also use
  (`FhirPathTokenType.IDENTIFIER`).
  `FhirPathErrorState`, installed by `FhirPathParserUtil.adapt_builder_`, rewords the list: punctuation and keywords
  quoted (`')'`, `'and'`), named tokens as rule names (`<name>` for a plain or delimited name, `<string>`, `<number>`),
  and the postfix
  operators listed after a complete operand (`.`, `[`, `is`, `as`) as `<operator>`. So `a.where(b))` reads "`<operator>`
  expected,
  got ')'". One gap: inside an instance selector, Grammar-Kit drops the `'}'` from the list at the end of the text.
- **The goal is one error per damage**, close to it, with every node before the damage intact. The completion context of
  `name.where(` and `a.` depends on it. The bench measures it on every mutant against its corpus parent (M5,
  bench/README.md,
  "Recovery check"): every node settled before the damage is kept, and no error comes before it.
- **Empty input** parses without error. An annotator reports an empty injected expression, through
  `FhirPathLexicalChecks`
  (`EMPTY_EXPRESSION`, also for an expression of comments only); a scratch `.fhirpath` file may be empty.

### F13: one grammar; versions and engines in annotators

The parser follows 3.1.0-ballot, plus decision 1's names after `.`. Nothing in it depends on a FHIR or FHIRPath version,
or on an
engine. Annotators carry the rest:

| Group                                                  | Check                                                                                                                                                            | Severity | Quick fix                                |
|--------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------|------------------------------------------|
| Spec errors that the parser lets through (F7, F8, F11) | unterminated string, identifier or comment; double-quoted string; time with a zone; unknown `$` name; sort direction outside `sort()`; empty injected expression | error    | single quotes for a double-quoted string |
| Spec strictness (decision 1)                           | reserved word or calendar unit as a name (`a.div`, `year`)                                                                                                       | warning  | backticks                                |
| IG Publisher compatibility (O3)                        | unknown escape or malformed `\u`; hyphenated `%` name; `%'name'`; `% name`; `{ }`; leading zeros; leading `_`; `x[0][1]`; `--a`; 3.x syntax                      | warning  | `\\`; backticks; `{}`; …                 |
| IG Publisher quirks (O3, §3.2)                         | operators after a leading indexer; sign after an operator; leading sign over a sum; type operand                                                                 | warning  | parentheses                              |
| Target version                                         | 3.x syntax (long numbers, sort directions, instance selectors) when the IG's FHIR version references FHIRPath 2.0.0 (R4, R4B, R5), read from `sushi-config.yaml` | warning  | —                                        |
| Semantics, later                                       | argument counts and unknown functions, from `functions.json`                                                                                                     | error    | —                                        |

The IG Publisher checks matter most for FSH, where every injected expression goes through O3 at build time. Standalone
`.fhirpath`
files are sandbox-only, and default to 3.1.0 with the O3 checks on.

### F14: injection

Built in M4 (PLAN-fhirpath.md, M4 status). The FSH side is in the FSH PSI, and goes to the plugin as a patch
(handoff/plugin-m6.patch); the FHIRPath side is in the package `fhirpath.injection`, which the hand-off script copies.

**Host node in the FSH grammar.**

- `string_value ::= STRING | MULTILINE_STRING` is used in `value` and in `context_item`. It extends `value`, so a string
  value is
  one `STRING_VALUE` node (`FshStringValue`) with no extra level. The FSH golden PSI trees changed once; the FSH bench
  metrics did
  not.
- `FshStringValueMixin` makes it a `PsiLanguageInjectionHost`, with `FshStringEscaper` and `FshStringValueManipulator`
  (a
  `lang.elementManipulator`). The manipulator re-encodes an edit:
    - in a quoted string, it escapes `\`, `"` and line breaks;
    - in a triple-quoted string, it writes the text as is, with the line's indentation after each line break. It refuses
      text that
      such a string cannot hold (`IncorrectOperationException`): `"""`, an escape that SUSHI would decode (`\n`, `\r`,
      `\t`,
      `\uXXXX`), or a final backslash.

**Recognition.** `FhirPathInjector`, a `MultiHostInjector` on `FshStringValue`, asks `FshFhirPathHosts.recognize`, which
classifies
the host with `FhirPathHosts.classify(element, sibling)`, a port of `hosts.mjs`. Keep the two in step.

- **Hosts by themselves**: the first value of an Invariant's first `Expression:`, an Invariant rule at path
  `expression`, and the
  quoted items of an Extension's first `Context:`. SUSHI reports a second `Expression:` or `Context:` and ignores it.
- **The element path**, for other strings: assignment and caret value rules only.
    - The rule's full path comes from the indentation context (D12), with soft indexes resolved.
    - Its root is an Instance's `InstanceOf`, or a structure's `Parent` (or its kind's default). It is followed through
      local
      definitions up to 20 times, and the last segment of a URL is kept. Caret rules are rooted at `ElementDefinition`,
      `StructureDefinition`, and so on, as in the extractor.
- **Definitions**: aliases (SUSHI's `aliasAwareValue`, `$alias|version` too) and local structure definitions, by name or
  by `Id`,
  since SUSHI's importer resolves both. The plugin reads them from `FshEntityNameIndex` and `FshEntityIdIndex` (new in
  M4; the FSH
  stub version is now 2). The bench reads them from the parsed files.
- **`sibling`** (the `language` of an Expression, the `type` of an extension context) reads the code or string assigned
  at the
  sibling path in the same entity. Soft indexes are resolved as SUSHI's `resolveSoftIndexing` does (`SoftIndexing`,
  non-strict),
  over the rules as SUSHI's importer splits them:
    - a card rule with flags counts twice;
    - a contains rule counts as its path and one rule per item;
    - an obeys rule counts once per invariant;
    - path rules count in Instances only.
- **Not injected**:
    - discriminator paths (decision 3, later);
    - Expressions in another language, and extension contexts of another type;
    - `expression` elements of unknown kind, and extension contexts without a type;
    - empty strings.

**RuleSets.**

- RuleSet rules are rooted at `RuleSet`, or at `ElementDefinition` for a caret rule with a path. So in a plain RuleSet
  body, a
  string is injected only when its path alone identifies the host:
    - `fhirPathCriteria`, `contextInvariant`, `dynamicValue.path` and `constraint.expression`;
    - an `expression` with a `text/fhirpath` `language` sibling in the same RuleSet.
- The corpus classified RuleSet strings where they are inserted. 51 of them are TestScript hosts there, but their path
  alone does
  not say so, and they are not injected.
- In a parameterized RuleSet body, strings that contain one of the RuleSet's `{param}` placeholders are skipped.
- Unquoted values are not strings, and are never injected.

**Escaper.** It follows SUSHI's decoding (§4.3) and maps each decoded character to its source (an escape to its
backslash):

- **Quoted strings**: one injection place, the body without the quotes. `FshText.decodeString` decodes in SUSHI's order:
  split at
  `\\`, then `\uXXXX`, `\"`, `\n`, `\r` and `\t` in turn.
- **Triple-quoted strings**: one place per non-empty line, after the common indentation. Only `\uXXXX`, `\n`, `\r` and
  `\t` are
  decoded. The line breaks between lines are the places' prefixes (trailing ones are the last place's suffix), so the
  injected
  text is SUSHI's value, while the stripped indentation and the dropped first and last lines stay outside it.

**The text of injected PSI.** The platform parses the decoded text, then gives each injected leaf the host's text for
its range (escapes as written), so that offsets in the injected tree are those of the host.

- So `getText()` on injected FHIRPath is the FSH source, and `InjectedLanguageManager.getUnescapedText(element)` is the
  FHIRPath
  text.
- Code that reads token text must use the unescaped text in an injection. That includes the lexical checks
  (`FhirPathLexicalChecks.check(type, text)`) and a literal's value: the raw `\"x\"` of `Expression: "name = \"x\""`
  does not
  start with a double quote.
- A problem's offsets inside a leaf are then in decoded characters. They differ from the leaf's range when the leaf
  holds an
  escape.

**Caching and staleness.**

- An entity's rule paths are cached per entity, until the next PSI change.
- Definitions in other files are read when a host's injection is computed. A host is computed again when its file
  changes, not
  when another file's profile or alias does.
- In dumb mode there are no definitions, so a string under an Instance of a local profile is recognized only by its
  path.

**Checked.**

- The bench's injection check (bench/README.md) covers the whole FSH corpus. All 9,104 FHIRPath hosts it should inject
  are
  injected, with the corpus expression's text and tree and offsets that map back. It has no false positive, and our
  element path
  agrees with the corpus on all 20,456 strings.
- `FhirPathInjectionTest` covers the platform side on hand-written cases: the injected files, the manipulator and the
  highlighter.

### F15: testing hooks

| Hook                                           | Use                                                                                                                                                                                                                                                                                                                                                                   |
|------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| PSI → normalized AST printer                   | the bench's AST agreement with O1 (M1: at least 99%, reached 100%); same format as the oracles' `Ast.kt` (`oracle/fhirpath/src/main/kotlin/ch/qligier/fshgrammar/oracle/fhirpath/`)                                                                                                                                                                                   |
| PSI → terms                                    | the bench's term agreement with O1 (M2: "literal kinds agree with O1", reached 100%): the kind and span of each literal, external constant, special variable, name, type specifier and sort direction, as O1's `SpecTerms.kt` lists them (oracle/fhirpath/README.md, "Terms"). The AST compares text only: `` `a` `` and `a`, or `%'x'` and ``%`x` ``, print the same |
| lexical checks as a plain function over tokens | used by the annotator and by the bench, so that "we report an error" counts F7 and F8 errors without the IDE's annotator machinery                                                                                                                                                                                                                                    |
| tree checks as a plain function over nodes     | `FhirPathTreeChecks` (M3): the syntax the parser accepts on purpose and O1 rejects, a sort direction outside `sort()` (F11) and a call on a special variable (F10). Same use as the lexical checks                                                                                                                                                                    |
| edge cases                                     | every row of [`EDGE-CASES.md`](../oracle/fhirpath/EDGE-CASES.md) becomes a check: no parse error for `accept`, `warn` and `error`, at least one for `reject`, and a lexical error for `error`. Being hand-written, they can also be committed as golden lexer and PSI files in `grammar/src/test/testData/fhirpath/`                                                  |
| `LexerTestCase.checkCorrectRestart`            | restart from every `YYINITIAL` token; tokens in the other states (F2) are not restart points                                                                                                                                                                                                                                                                          |
| quirk check                                    | the IG Publisher quirk annotator agrees with O3's `quirks` field on the whole corpus                                                                                                                                                                                                                                                                                  |
| recovery check (M5)                            | each mutant against the corpus expression it was made from: the parent's nodes settled before the damage stay in the mutant's tree, no error comes before the damage, and the errors per mutant, their sites and their distance from the damage are counted (bench/README.md)                                                                                         |
| injection check (M4)                           | every string of the FSH files that hold a corpus host goes through `FshFhirPathHosts` as in the injector; the decisions must match the corpus labels, and each injected host must decode to the corpus expression, parse to its tree, and map its offsets back into the source (bench/README.md)                                                                      |
| PSI API check (M6)                             | every accessor of the PSI API (F10) on every tree, damaged ones included, must not throw; on trees without errors the API's terms must be FhirPathTerms's (bench/README.md)                                                                                                                                                                                           |

### F16: incremental parsing

None. Expressions are short (median 10 tokens, maximum 2,007), and the platform re-injects a host's whole fragment when
the host
changes anyway.

---

## 6. Validation spikes for M1

These decisions rest on Grammar-Kit and JFlex behavior to confirm before building on them:

| # | Decision                     | Check                                                                                                                                           | Result (M1)                                                                                                                                            |
|---|------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1 | `left sort_argument` (F11)   | a `left` rule after an expression inside an argument list wraps that argument: `sort(a asc, b)` gives `(call sort (asc a) b)`                   | confirmed (golden `Sort`)                                                                                                                              |
| 2 | postfix `type_expr` (F9)     | `a as T + 1` gives `(+ (as a T) 1)`; `a is T is U` gives `(is (is a T) U)`; `a as T.b` keeps `T.b`                                              | confirmed (golden `TypeExpressions`), with the postfix tail as a pinned private rule                                                                   |
| 3 | fake `invocation_expr` (F10) | one generated interface for both rules; the qualifier getter works; `ParsingTestCase`'s reparse check passes                                    | confirmed (`FhirPathParserSpikesTest`)                                                                                                                 |
| 4 | pins in postfix rules (F12)  | `a.`, `x[` and `a.where(` keep their nodes, as the binary template does                                                                         | confirmed once the tails are private rules with `pin=1` (goldens `MissingMember`, `MissingIndex`, `OpenCall`)                                          |
| 5 | text-matched words (F3)      | `'asc'` and the calendar units as text-matched tokens, or an external helper; `5 mg` is one error at `mg`                                       | external helpers (`sortDirection`, `calendarUnit`); `5 mg` is one error (golden `UnitWord`)                                                            |
| 6 | term-position remap (F4)     | `is(T)`, `contains('x')`, `a contains 'x'` and `a.is(T)` give O1's trees; the annotator recolors the remapped leaves                            | trees confirmed (golden `Invocations`, and the bench); recoloring comes with the annotator                                                             |
| 7 | recursion (F9)               | the deepest corpus expressions parse; 300 nested parentheses give a parse error, not a crash                                                    | the guard (1,000 levels) allows about 490 nested parentheses or 120 nested calls, against 64 in the corpus; deeper input is a parse error, not a crash |
| 8 | performance                  | all 11,302 expressions; the 2,007-token one alone                                                                                               | the bench parses its 22,689 expressions in under a second, median 25 µs; the longest (2,326 tokens) in 2 ms                                            |
| 9 | `AFTER_DOT` (F4)             | `checkCorrectRestart` on the corpus; the editor highlighter after edits next to a `.`. Done in M0, with `LOOKAHEAD` and the `DIRTY` states (F2) | done in M0                                                                                                                                             |

The M1 exit criteria are met: 0 errors on O1-valid corpus expressions, and 100% AST agreement (PLAN-fhirpath.md, M1
status). So is
M2's: every term has the kind and span O1 gives it (PLAN-fhirpath.md, M2 status). And M3's: every test of the r6 suite
gets the
verdict its label asks for, and every spec example O1's verdict, tree and terms (PLAN-fhirpath.md, M3 status).
