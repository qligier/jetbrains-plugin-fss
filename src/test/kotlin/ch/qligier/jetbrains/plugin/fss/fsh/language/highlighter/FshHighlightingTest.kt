/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fsh.language.highlighter

import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshTokenType
import ch.qligier.jetbrains.plugin.fss.fsh.language.psi.FshTypes
import com.intellij.codeInsight.daemon.impl.HighlightInfo
import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.markup.TextAttributes
import com.intellij.openapi.util.TextRange
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.awt.Font

class FshHighlightingTest : BasePlatformTestCase() {
    fun testEveryTokenTypeHasAColor() {
        val highlighter = FshSyntaxHighlighter()
        val tokenTypes =
            FshTypes::class.java.fields
                .mapNotNull { it.get(null) as? FshTokenType }
        assertTrue(tokenTypes.isNotEmpty())
        val missing = tokenTypes.filter { highlighter.getTokenHighlights(it).isEmpty() }
        assertEmpty("Token types without a color: $missing", missing)
    }

    fun testLexerColors() {
        val text = "Profile: P\n* code from VS (required)\n* status = #final\n"
        val highlighter = FshSyntaxHighlighter()
        val lexer = highlighter.highlightingLexer
        lexer.start(text)
        val colors = mutableMapOf<String, String>()
        while (lexer.tokenType != null) {
            val keys = highlighter.getTokenHighlights(lexer.tokenType!!)
            if (keys.isNotEmpty()) colors[lexer.tokenText] = keys.first().externalName
            lexer.advance()
        }
        assertEquals("FSH_DECLARATION_KEYWORD", colors["Profile"])
        assertEquals("FSH_RULE_MARKER", colors["*"])
        assertEquals("FSH_RULE_KEYWORD", colors["from"])
        assertEquals("FSH_BINDING_STRENGTH", colors["(required)"])
        assertEquals("FSH_CODE", colors["#final"])
        assertEquals("FSH_IDENTIFIER", colors["VS"])
    }

    fun testAnnotator() {
        val text = "Profile: MS\n* system = \"x\"\n\nValueSet: VS\n* include codes from system http://x.org\n"
        myFixture.configureByText("test.fsh", text)
        val infos = myFixture.doHighlighting()

        fun rangeOf(
            word: String,
            from: Int = 0,
        ): TextRange {
            val start = text.indexOf(word, from)
            return TextRange(start, start + word.length)
        }

        fun erased(range: TextRange) = infos.any { it.range() == range && it.forcedTextAttributes == TextAttributes.ERASE_MARKER }

        fun hasKey(
            range: TextRange,
            key: String,
        ) = infos.any { it.range() == range && it.forcedTextAttributesKey?.externalName == key }

        // A flag used as an entity name: reset, then colored as an entity name
        assertTrue(erased(rangeOf("MS")))
        assertTrue(hasKey(rangeOf("MS"), "FSH_ENTITY_NAME"))
        assertTrue(hasKey(rangeOf("VS"), "FSH_ENTITY_NAME"))
        // `system` in a path is reset, `system` as a keyword is not
        assertTrue(erased(rangeOf("system")))
        assertFalse(erased(rangeOf("system", text.indexOf("from"))))
    }

    fun testFlagsAreBoldInBundledSchemes() {
        for (name in listOf("Default", "Darcula")) {
            val scheme = EditorColorsManager.getInstance().getScheme(name)
            assertNotNull("Scheme $name", scheme)
            val attributes = scheme!!.getAttributes(FshSyntaxHighlighter.FLAG)
            assertEquals("Font type in $name", Font.BOLD, attributes.fontType)
            assertNotNull("Foreground in $name", attributes.foregroundColor)
        }
    }

    fun testRuleSetParameters() {
        val text =
            """
            RuleSet: RS(path, value)
            * {path} = "Value: {value}, { path }"
            * {path}.coding = ${'$'}sct#{value}
            * item[{value}].text = "{other}"
            * insert Other({value}, [[{path}, x]])
            * code = "{}" // {path}
            // {value}

            RuleSet: Plain
            * {path} = "{value}"
            """.trimIndent()
        val colored = parameterRanges(text)

        fun at(
            snippet: String,
            occurrence: Int,
        ): TextRange {
            var start = -1
            repeat(occurrence) { start = text.indexOf(snippet, start + 1) }
            assertTrue("Occurrence $occurrence of $snippet", start >= 0)
            return TextRange(start, start + snippet.length)
        }
        val expected =
            listOf(
                // The declaration
                at("path", 1),
                at("value", 1),
                // A whole word, in a string, with spaces
                at("{path}", 1),
                at("{value}", 1),
                at("{ path }", 1),
                // Inside a word and a code
                at("{path}", 2),
                at("{value}", 2),
                at("{value}", 3),
                // Arguments of a nested insert, plain and bracketed
                at("{value}", 4),
                at("{path}", 3),
            )
        // Not `{other}` (not a parameter), `{}`, comments, nor the RuleSet without parameters
        assertEquals(expected.sortedBy { it.startOffset }, colored)
    }

    fun testRuleSetParameterWithBrackets() {
        val text = "RuleSet: RS([[a, b]], c)\n* x = \"{[[a, b]]} {c}\"\n"
        val colored = parameterRanges(text)
        assertEquals(listOf("[[a, b]]", "c", "{[[a, b]]}", "{c}"), colored.map { it.substring(text) })
    }

    fun testRuleSetParametersAreColoredInBundledSchemes() {
        for (name in listOf("Default", "Darcula")) {
            val scheme = EditorColorsManager.getInstance().getScheme(name)
            assertNotNull("Scheme $name", scheme)
            assertNotNull("Foreground in $name", scheme!!.getAttributes(FshSyntaxHighlighter.RULESET_PARAMETER).foregroundColor)
        }
    }

    /** The ranges colored as RuleSet parameters, in order */
    private fun parameterRanges(text: String): List<TextRange> {
        myFixture.configureByText("test.fsh", text)
        return myFixture
            .doHighlighting()
            .filter { it.forcedTextAttributesKey == FshSyntaxHighlighter.RULESET_PARAMETER }
            .map { it.range() }
            .sortedBy { it.startOffset }
    }

    private fun HighlightInfo.range() = TextRange(startOffset, endOffset)
}
