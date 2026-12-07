/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.fhirpath.language

import ch.qligier.jetbrains.plugin.fss.fhirpath.language.lexer.FhirPathLexerAdapter
import ch.qligier.jetbrains.plugin.fss.fhirpath.language.parser.FhirPathParserDefinition
import com.intellij.openapi.editor.colors.EditorColorsScheme
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.editor.ex.util.LexerEditorHighlighter
import com.intellij.openapi.editor.highlighter.HighlighterClient
import com.intellij.openapi.editor.impl.DocumentImpl
import com.intellij.openapi.editor.impl.DocumentWriteAccessGuard
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.openapi.project.Project
import com.intellij.psi.tree.IElementType
import com.intellij.testFramework.ParsingTestCase
import java.lang.reflect.Proxy

/**
 * The editor re-lexes incrementally (`LexerEditorHighlighter`), from a state-0 token before a change up to the first later token
 * whose start, type and state match the old ones. The two context-dependent decisions of the FHIRPath lexer must survive it: words
 * after `.` (F4, docs/fhirpath-language.md spike 9) and unterminated tokens (F7). The bench adds random edits on the corpus.
 */
class FhirPathEditorRelexTest : ParsingTestCase("", "fhirpath", FhirPathParserDefinition()) {
    override fun getTestDataPath(): String = "src/test/testData/fhirpath"

    override fun setUp() {
        super.setUp()
        registerExtensionPoint(DocumentWriteAccessGuard.EP_NAME, DocumentWriteAccessGuard::class.java)
    }

    /** Adding or deleting a `.` turns the next word into a name or back into a keyword, across whitespace and comments. */
    fun testDotBeforeKeyword() {
        val text = "a /* c */ and b or c"
        check(text, text.indexOf(" /*"), 0, ".")
        check("a. /* c */ and b or c", 1, 1, "")
        check("a.\n  div x", 1, 1, "")
        check("a \n  div x", 1, 0, ".")
    }

    /** Editing between the `.` and the word, or the word itself. */
    fun testEditsAfterDot() {
        check("a. true or b", 2, 1, "")
        check("a.true or b", 2, 0, "/* c */ ")
        check("a.tru or b", 5, 0, "e")
        check("a.x.and", 4, 3, "or")
    }

    /** A closer typed after an unterminated token extends it; deleting the closer cuts it again. */
    fun testCloserTypedAfterUnterminatedToken() {
        val string = "name = 'abc\n  and b\n  or c"
        check(string, string.indexOf("or c"), 0, "'")
        val comment = "a /* c\nb and c\nor d"
        check(comment, comment.indexOf("or d"), 0, "*/ ")
        val identifier = "a.`div\n.b and c\nor d"
        check(identifier, identifier.indexOf("or d"), 0, "`")
        val closed = "name = 'abc\n  and b' or c"
        check(closed, closed.indexOf("' or"), 1, "")
        val closedComment = "a /* c\nb and c */ or d"
        check(closedComment, closedComment.indexOf("*/"), 2, "")
    }

    /**
     * Completing a broken date or time changes a token that ended several tokens before the edit: JFlex had read the broken part and
     * backed up. The same holds for `%` before an unterminated string, which read to the end of the input.
     */
    fun testEditsInsideLookAhead() {
        check("@2018-03-01T10:30:0 >= x", 19, 0, "0")
        check("@2016-02-2x9 + y", 10, 1, "")
        check("@2015-02-04T14:34-01:0 = x", 22, 0, "0")
        check("@T14:34:2.5 + x", 9, 0, "8")
        check("@20x + y", 3, 1, "15")
        val string = "%'vs\n and b\n or c"
        check(string, string.indexOf("or c"), 0, "'")
        val identifier = "%`vs\n and b\n or c"
        check(identifier, identifier.indexOf("or c"), 0, "`")
    }

    /** `%` and `$` tokens grow and shrink with the name typed after them. */
    fun testVariables() {
        check("% and x", 1, 1, "")
        check("%res and x", 4, 0, "ource")
        check("\$ and x", 1, 0, "this")
    }

    private fun check(
        text: String,
        offset: Int,
        length: Int,
        replacement: String,
    ) {
        val document = DocumentImpl(text, true, true)
        val highlighter = LexerEditorHighlighter(SYNTAX_HIGHLIGHTER, SCHEME)
        highlighter.setEditor(
            object : HighlighterClient {
                override fun getProject(): Project? = null

                override fun repaint(
                    start: Int,
                    end: Int,
                ) = Unit

                override fun getDocument() = document
            },
        )
        highlighter.setText(document.immutableCharSequence)
        document.addDocumentListener(highlighter)
        document.replaceString(offset, offset + length, replacement)

        val newText = document.immutableCharSequence
        val lexer = FhirPathLexerAdapter()
        lexer.start(newText)
        val expected = ArrayList<String>()
        while (lexer.tokenType != null) {
            expected += "${lexer.tokenType}@${lexer.tokenStart}"
            lexer.advance()
        }
        val actual = ArrayList<String>()
        val iterator = highlighter.createIterator(0)
        while (!iterator.atEnd()) {
            actual += "${iterator.tokenType}@${iterator.start}"
            iterator.advance()
        }
        assertEquals(
            "highlighter after replacing [$offset, ${offset + length}) by '$replacement' in:\n$text",
            expected.joinToString("\n"),
            actual.joinToString("\n"),
        )
    }

    private companion object {
        val SYNTAX_HIGHLIGHTER =
            object : SyntaxHighlighterBase() {
                override fun getHighlightingLexer() = FhirPathLexerAdapter()

                override fun getTokenHighlights(tokenType: IElementType?): Array<TextAttributesKey> = emptyArray()
            }

        val SCHEME =
            Proxy.newProxyInstance(
                FhirPathEditorRelexTest::class.java.classLoader,
                arrayOf(EditorColorsScheme::class.java),
            ) { _, _, _ -> null } as EditorColorsScheme
    }
}
