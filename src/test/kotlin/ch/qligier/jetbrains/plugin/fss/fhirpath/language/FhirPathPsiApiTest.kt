/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser.FhirPathParserDefinition
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.*
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.util.FhirPathText
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.ParsingTestCase

/**
 * The PSI API (M6, docs/fhirpath-language.md F10): invocations, external constants, literals, type names, selector elements and sort
 * keys, with names and strings decoded. `FhirPathInjectionTest.testPsiApi` checks it on injected text, where the leaves keep the host's
 * escapes.
 */
class FhirPathPsiApiTest : ParsingTestCase("", "fhirpath", FhirPathParserDefinition()) {
    override fun getTestDataPath(): String = "src/test/testData/fhirpath"

    private inline fun <reified T : PsiElement> all(text: String): List<T> =
        PsiTreeUtil.findChildrenOfType(createPsiFile("api", text), T::class.java).toList()

    /** Each invocation as `qualifier|name|call|arguments`, in tree order (outermost first). */
    private fun invocations(text: String): List<String> =
        all<FhirPathInvocation>(text).map { i ->
            "${i.getQualifier()?.text}|${i.getInvokedName()}|${if (i.isFunctionCall()) "call" else "member"}|${
                i.getArguments().joinToString(",") { it.text }
            }"
        }

    fun testInvocations() {
        assertEquals(
            listOf(
                "Patient.name.where(use = 'official').given|first|call|",
                "Patient.name.where(use = 'official')|given|member|",
                "Patient.name|where|call|use = 'official'",
                "Patient|name|member|",
                "null|Patient|member|",
                "null|use|member|",
            ),
            invocations("Patient.name.where(use = 'official').given.first()"),
        )
        assertEquals(
            listOf("null|iif|call|a,b,c", "null|a|member|", "null|b|member|", "null|c|member|"),
            invocations("iif(a, b, c)"),
        )
    }

    /** Delimited names lose their backquotes and escapes; keywords at the start of a term or after `.` are names (F4). */
    fun testNames() {
        assertEquals(
            listOf("a`b", "given name"),
            all<FhirPathInvocation>("`given name`.`a\\`b`").map { it.getInvokedName() },
        )
        assertEquals(
            listOf("contains", "div", "is"),
            all<FhirPathInvocation>("contains('x').div.is(T)")
                .mapNotNull { it.getInvokedName() }
                .filter { it != "T" }
                .sorted(),
        )
        val delimited = all<FhirPathInvocation>("`a b`").single()
        assertEquals("`a b`", delimited.getNameElement()!!.text)
    }

    fun testSpecialVariables() {
        val (outer, inner) = all<FhirPathInvocation>("\$this.length()")
        assertEquals("length", outer.getFunctionName())
        assertTrue(inner.isSpecialVariable())
        assertEquals("\$this", inner.getInvokedName())
        assertNull(inner.getFunctionName())
        // `$this(x)` parses, and an annotator reports it (F10): a call, but not to a function
        val call = all<FhirPathInvocation>("\$this(x)").first()
        assertTrue(call.isFunctionCall())
        assertNull(call.getFunctionName())
    }

    /** Damaged invocations keep what they have (F12). */
    fun testDamage() {
        val missing = all<FhirPathInvocation>("a.").first()
        assertNull(missing.getNameElement())
        assertNull(missing.getInvokedName())
        assertEquals("a", missing.getQualifier()!!.text)
        // Junk between arguments is left out; an open call is still a call
        assertEquals(listOf("null|where|call|b,d", "null|b|member|", "null|d|member|"), invocations("where(b c, d)"))
        assertEquals(listOf("a|exists|call|"), invocations("a.exists(").take(1))
    }

    fun testSortKeys() {
        val sort = all<FhirPathInvocation>("sort(a desc, b asc, c)").first()
        val arguments = sort.getArguments()
        assertEquals(listOf("a desc", "b asc", "c"), arguments.map { it.text })
        assertEquals(listOf(true, false), arguments.filterIsInstance<FhirPathSortKey>().map { it.isDescending() })
        assertEquals("asc", (arguments[1] as FhirPathSortKey).getDirectionElement()!!.text)
    }

    fun testConstants() {
        val constants = all<FhirPathConstant>("%resource | %`us-zip` | %'a\\'b' | % name | % 'x' | %")
        assertEquals(listOf("resource", "us-zip", "a'b", "name", "x", null), constants.map { it.getConstantName() })
        assertEquals(
            listOf(
                FhirPathConstantForm.NAME,
                FhirPathConstantForm.DELIMITED,
                FhirPathConstantForm.STRING,
                FhirPathConstantForm.NAME,
                FhirPathConstantForm.STRING,
                null,
            ),
            constants.map { it.getConstantForm() },
        )
    }

    fun testLiterals() {
        val literals =
            all<FhirPathLiteral>("'a\\'b\\u0041' | true | 5 | 5L | 5.0 | @2015-02-04 | @2015-02-04T14:34 | @T14:34 | 4 'mg' | 4 days | {}")
        assertEquals(
            listOf(
                FhirPathLiteralKind.STRING,
                FhirPathLiteralKind.BOOLEAN,
                FhirPathLiteralKind.INTEGER,
                FhirPathLiteralKind.LONG,
                FhirPathLiteralKind.DECIMAL,
                FhirPathLiteralKind.DATE,
                FhirPathLiteralKind.DATETIME,
                FhirPathLiteralKind.TIME,
                FhirPathLiteralKind.QUANTITY,
                FhirPathLiteralKind.CALENDAR_DURATION,
                FhirPathLiteralKind.EMPTY,
            ),
            literals.map { it.getLiteralKind() },
        )
        assertEquals("a'bA", literals[0].getStringValue())
        assertNull(literals[1].getStringValue())
        assertEquals(listOf("mg", "days"), literals.mapNotNull { it.getQuantityUnit() })
        // Lenient, as the lexer: a double-quoted or unterminated string still has a value (the lexical check reports it, F7)
        assertEquals("x", all<FhirPathLiteral>("\"x\"").single().getStringValue())
        assertEquals("abc", all<FhirPathLiteral>("'abc").single().getStringValue())
    }

    fun testTypeNames() {
        val types = all<FhirPathTypeName>("a is FHIR.Patient or a as `System`.`String` or Quantity { value: 5 }")
        assertEquals(
            listOf(listOf("FHIR", "Patient"), listOf("System", "String"), listOf("Quantity")),
            types.map { it.getSegments() },
        )
        assertEquals("FHIR.Patient", types[0].getQualifiedName())
        assertEquals(listOf("`System`", "`String`"), types[1].getSegmentElements().map { it.text })
    }

    fun testSelectorElements() {
        val elements = all<FhirPathSelectorElement>("Quantity { value: 5, `the unit`: 'mg' }")
        assertEquals(listOf("value", "the unit"), elements.map { it.getElementName() })
        assertEquals("value", elements[0].getNameElement()!!.text)
    }

    fun testText() {
        assertEquals("a\nb\u000C/\\", FhirPathText.unescape("a\\nb\\f\\/\\\\"))
        assertEquals("u12", FhirPathText.unescape("\\u12"))
        assertEquals("a b", FhirPathText.identifier("`a b`"))
        assertEquals("`a", FhirPathText.identifier("`a"))
        assertEquals("us-zip", FhirPathText.externalConstant("%'us-zip'"))
        assertEquals("", FhirPathText.string(""))
    }
}
