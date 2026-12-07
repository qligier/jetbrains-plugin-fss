/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fsh.injection

import ch.qligier.jetbrains.plugin.fss.fhirpath.FhirPathFileType
import ch.qligier.jetbrains.plugin.fss.fhirpath.FhirPathLanguage
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.impl.FshStringLiteral
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.impl.FshStringLiteralManipulator
import com.intellij.lang.Language
import com.intellij.lang.injection.InjectedLanguageManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.ElementManipulators
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.util.IncorrectOperationException
import org.intellij.lang.regexp.RegExpLanguage

class FshFhirPathInjectionTest : BasePlatformTestCase() {
    private val injectedLanguageManager get() = InjectedLanguageManager.getInstance(project)

    private fun configure(text: String): PsiFile = myFixture.configureByText("test.fsh", text)

    private fun literals(file: PsiFile): List<FshStringLiteral> = PsiTreeUtil.collectElementsOfType(file, FshStringLiteral::class.java).toList()

    /** The injected files of [language] in [text], as their decoded text (a file has one entry per place in `getInjectedPsiFiles`). */
    private fun injected(
        text: String,
        language: Language = FhirPathLanguage,
    ): List<String> =
        literals(configure(text)).flatMap { literal ->
            injectedLanguageManager
                .getInjectedPsiFiles(literal)
                .orEmpty()
                .map { it.first as PsiFile }
                .distinct()
                .filter { it.language == language }
                .map { injectedLanguageManager.getUnescapedText(it) }
        }

    private fun regexes(text: String): List<String> = injected(text, RegExpLanguage.INSTANCE)

    private fun injectedFile(
        literal: FshStringLiteral,
        language: Language,
        filter: (PsiFile) -> Boolean = { true },
    ): PsiFile =
        injectedLanguageManager
            .getInjectedPsiFiles(literal)!!
            .map { it.first as PsiFile }
            .distinct()
            .single { it.language == language && filter(it) }

    fun testInvariantExpression() {
        assertEquals(
            listOf("name.exists() and name.where(use = 'official').count() = 1"),
            injected(
                """
                Invariant: my-inv
                Description: "A description"
                Expression: "name.exists() and name.where(use = 'official').count() = 1"
                Severity: #error
                """.trimIndent(),
            ),
        )
    }

    fun testInjectedFileIsFhirPath() {
        // With the caret inside an injected fragment, the fixture works in the injected file
        configure("Invariant: inv\nExpression: \"name.ex<caret>ists()\"\n")
        val injectedFile = myFixture.file
        assertTrue(injectedLanguageManager.isInjectedFragment(injectedFile))
        assertEquals("name.exists()", injectedFile.text)
        assertEquals(FhirPathLanguage, injectedFile.language)
        assertEquals(FhirPathFileType.INSTANCE, injectedFile.fileType)
        assertNull(PsiTreeUtil.findChildOfType(injectedFile, PsiErrorElement::class.java))
    }

    fun testNotInjectedElsewhere() {
        // Other metadata, other entities, a code display, a second value, a second Expression, an empty string
        assertEquals(
            listOf("first"),
            injected(
                """
                Profile: P
                Parent: Patient
                Description: "name.exists()"
                Expression: "name.exists()"
                * name = "name.exists()"

                Invariant: inv
                Description: "name.exists()"
                Expression: "first" "second"
                Expression: "third"

                Invariant: inv-code
                Expression: #code "display"

                Invariant: inv-empty
                Expression: ""
                """.trimIndent(),
            ),
        )
    }

    fun testEscapesAreDecoded() {
        val source = """Invariant: inv
Expression: "name = \"x\" and code.matches('\\d+') and text = 'a\nb'"
"""
        assertEquals(listOf("name = \"x\" and code.matches('\\d+') and text = 'a\nb'"), injected(source))

        // Offsets map back to the escapes in the host
        val file = myFixture.file
        val injectedFile = injectedFile(literals(file).single(), FhirPathLanguage)
        val quote = injectedLanguageManager.getUnescapedText(injectedFile).indexOf('"')
        assertEquals(source.indexOf("\\\"x"), injectedLanguageManager.injectedToHost(injectedFile, quote))
    }

    fun testUnterminatedString() {
        assertEquals(listOf("name.exists()"), injected("Invariant: inv\nExpression: \"name.exists()\nSeverity: #error\n"))
    }

    fun testTripleQuotedString() {
        val source = "Invariant: inv\n" +
            "Expression: \"\"\"\n" +
            "    name.exists()\n" +
            "\n" +
            "      and \"quoted\".exists()\n" +
            "    \"\"\"\n"
        // SUSHI's value: blank first and last lines dropped, common indentation removed, `"` not an escape
        assertEquals(listOf("name.exists()\n\n  and \"quoted\".exists()"), injected(source))
    }

    fun testTripleQuotedStringOnOneLine() {
        assertEquals(listOf("name.exists()"), injected("Invariant: inv\nExpression: \"\"\"name.exists()\"\"\"\n"))
    }

    fun testManipulatorReencodesQuotedStrings() {
        configure("Invariant: inv\nExpression: \"a\"\n")
        val literal = literals(myFixture.file).single()
        WriteCommandAction.runWriteCommandAction(project) {
            ElementManipulators.handleContentChange(literal, "name = \"x\\y\"\nb")
        }
        assertEquals("Invariant: inv\nExpression: \"name = \\\"x\\\\y\\\"\\nb\"\n", myFixture.editor.document.text)
        // The new leaf is still a host, with the same injected value
        assertEquals(listOf("name = \"x\\y\"\nb"), injected(myFixture.editor.document.text))
    }

    fun testManipulatorKeepsIndentationInTripleQuotedStrings() {
        configure("Invariant: inv\nExpression: \"\"\"\n    a\n    \"\"\"\n")
        val literal = literals(myFixture.file).single()
        val place = literal.valuePlaces().single()
        WriteCommandAction.runWriteCommandAction(project) {
            ElementManipulators.handleContentChange(literal, place.range, "a\nand \"b\"")
        }
        assertEquals("Invariant: inv\nExpression: \"\"\"\n    a\n    and \"b\"\n    \"\"\"\n", myFixture.editor.document.text)
    }

    fun testRegexInExpression() {
        // FSH source: `\\\\s+` is `\\s+` in FHIRPath, and the regex `\s+`
        val source = """Invariant: inv
Expression: "value.matches('^756[0-9]{10}$') and code.replaceMatches('\\\\s+', ' ') and code.startsWith('[x]')"
"""
        assertEquals(listOf("^756[0-9]{10}$", "\\s+"), regexes(source))
        // The FHIRPath text stays whole, and parses without error
        assertEquals(listOf("value.matches('^756[0-9]{10}$') and code.replaceMatches('\\\\s+', ' ') and code.startsWith('[x]')"), injected(source))
        val literal = literals(myFixture.file).single()
        assertNull(PsiTreeUtil.findChildOfType(injectedFile(literal, FhirPathLanguage), PsiErrorElement::class.java))

        // The regex's offsets map back through both decodings
        val regex = injectedFile(literal, RegExpLanguage.INSTANCE) { it.text.contains("s+") }
        // (the injected document holds the host's text, escapes as written; the decoded text is the unescaped text)
        assertEquals("\\\\\\\\s+", regex.text)
        assertEquals("\\s+", injectedLanguageManager.getUnescapedText(regex))
        assertEquals(source.indexOf("\\\\\\\\s+"), injectedLanguageManager.injectedToHost(regex, 0))
        assertEquals(source.indexOf("', ' ')"), injectedLanguageManager.injectedToHost(regex, regex.textLength))
    }

    fun testCaretInRegexIsInTheRegexFragment() {
        configure("Invariant: inv\nExpression: \"value.matches('^[0-9]<caret>{3}$')\"\n")
        assertEquals(RegExpLanguage.INSTANCE, myFixture.file.language)
        assertEquals("^[0-9]{3}$", myFixture.file.text)
    }

    fun testRegexInTripleQuotedString() {
        val source = "Invariant: inv\n" +
            "Expression: \"\"\"\n" +
            "    name.exists()\n" +
            "    and value.matches('^\\\\d{3}$')\n" +
            "    \"\"\"\n"
        assertEquals(listOf("^\\d{3}$"), regexes(source))
        assertEquals(listOf("name.exists()\nand value.matches('^\\\\d{3}$')"), injected(source))
    }

    fun testRegexEditIsEncodedTwice() {
        configure("Invariant: inv\nExpression: \"value.matches('x')\"\n")
        val literal = literals(myFixture.file).single()
        val regex = literal.fhirPathLayout.regexes.single()
        WriteCommandAction.runWriteCommandAction(project) {
            ElementManipulators.handleContentChange(literal, regex.hostRange, "\\d'")
        }
        // FHIRPath: `\\d\'`; FSH: each backslash doubled
        assertEquals("Invariant: inv\nExpression: \"value.matches('\\\\\\\\d\\\\'')\"\n", myFixture.editor.document.text)
        assertEquals(listOf("\\d'"), regexes(myFixture.editor.document.text))
    }

    fun testManipulatorRefusesTextATripleQuotedStringCannotHold() {
        for (text in listOf("a\"\"\"", "a\\n", "a\\u0041", "a\\")) {
            assertThrows(IncorrectOperationException::class.java) { FshStringLiteralManipulator.encodeMultiline(text, "") }
        }
        assertEquals("a\\d", FshStringLiteralManipulator.encodeMultiline("a\\d", ""))
    }
}
