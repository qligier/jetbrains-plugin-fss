/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */
package ch.qligier.jetbrains.plugin.fss.fhirpath.injection

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathStringLiteral
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.psi.impl.FhirPathStringLiteralManipulator
import com.intellij.lang.injection.InjectedLanguageManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.ElementManipulators
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import org.intellij.lang.regexp.RegExpLanguage

class FhirPathRegexInjectionTest : BasePlatformTestCase() {
    private val injectedLanguageManager get() = InjectedLanguageManager.getInstance(project)

    private fun strings(file: PsiFile): List<FhirPathStringLiteral> = PsiTreeUtil.collectElementsOfType(file, FhirPathStringLiteral::class.java).toList()

    /** The regular expressions injected in [text], as their decoded text. */
    private fun regexes(text: String): List<String> =
        strings(myFixture.configureByText("test.fhirpath", text)).flatMap { string ->
            injectedLanguageManager.getInjectedPsiFiles(string).orEmpty().map { it.first as PsiFile }.distinct().map { file ->
                assertEquals(RegExpLanguage.INSTANCE, file.language)
                injectedLanguageManager.getUnescapedText(file)
            }
        }

    fun testRegexFunctions() {
        assertEquals(listOf("^756[0-9]{10}$"), regexes("value.matches('^756[0-9]{10}$')"))
        assertEquals(listOf("[A-Z]+"), regexes("matchesFull('[A-Z]+')"))
        assertEquals(listOf("\\s+"), regexes("text.replaceMatches('\\\\s+', ' ')"))
    }

    fun testOnlyTheFirstArgumentOfTheRegexFunctions() {
        assertEquals(
            emptyList<String>(),
            regexes("a.startsWith('^x') and a.replace('[a]', '[b]') and a.replaceMatches(b, '[c]') and 'x' = 'y' and matches"),
        )
        // An expression as the first argument is not a regex: the strings inside it are not either
        assertEquals(emptyList<String>(), regexes("a.matches('^' + b)"))
    }

    fun testEscapesAreDecoded() {
        assertEquals(listOf("\\d+'\t\u0041/"), regexes("a.matches('\\\\d+\\'\\t\\u0041\\/')"))
    }

    fun testInjectedFileHasNoRegexError() {
        myFixture.configureByText("test.fhirpath", "a.matches('^[0-9]{3}<caret>-x$')")
        val injectedFile = myFixture.file
        assertEquals(RegExpLanguage.INSTANCE, injectedFile.language)
        assertNull(PsiTreeUtil.findChildOfType(injectedFile, com.intellij.psi.PsiErrorElement::class.java))
    }

    fun testManipulatorReencodes() {
        myFixture.configureByText("test.fhirpath", "a.matches('x')")
        val string = strings(myFixture.file).single()
        WriteCommandAction.runWriteCommandAction(project) {
            ElementManipulators.handleContentChange(string, "\\d+'")
        }
        assertEquals("a.matches('\\\\d+\\'')", myFixture.editor.document.text)
        assertEquals("\"it\\\"s\"", "\"" + FhirPathStringLiteralManipulator.encode("it\"s", '"') + "\"")
    }

    /** The platform does not inject into injected files: FHIRPath in an FSH string gets no regex (but still its FHIRPath). */
    fun testNoRegexInFhirPathInjectedInFsh() {
        val fsh = myFixture.configureByText("test.fsh", "Invariant: inv\nExpression: \"value.matches('^756[0-9]{10}$')\"\n")
        val host = PsiTreeUtil.collectElementsOfType(fsh, com.intellij.psi.PsiLanguageInjectionHost::class.java).single()
        val fhirPath = injectedLanguageManager.getInjectedPsiFiles(host)!!.first().first as PsiFile
        val string = strings(fhirPath).single()
        assertTrue(FhirPathRegexInjector.isRegexArgument(string))
        assertNull(injectedLanguageManager.getInjectedPsiFiles(string))
    }
}
