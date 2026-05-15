/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.ui

import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.colors.EditorFontType
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import java.awt.Dimension
import java.awt.Font
import javax.swing.SwingUtilities
import javax.swing.text.DefaultCaret

/**
 * A read-only, selectable text that wraps to the width given by its container, instead of asking for the width of its
 * longest line. Its height follows the wrapped text.
 **/
internal class WrappingTextArea(text: String, monospace: Boolean = false) : JBTextArea() {
    companion object {
        fun monospaceFont(): Font {
            val editorFont = EditorColorsManager.getInstance().globalScheme.getFont(EditorFontType.PLAIN)
            return editorFont.deriveFont(JBFont.label().size2D)
        }
    }

    init {
        isEditable = false
        lineWrap = true
        wrapStyleWord = true
        isOpaque = false
        border = JBUI.Borders.empty()
        font = if (monospace) monospaceFont() else JBFont.label()
        // Don't scroll to the caret when the text is set
        (caret as? DefaultCaret)?.updatePolicy = DefaultCaret.NEVER_UPDATE
        this.text = text
        caretPosition = 0
    }

    // The preferred width is left to the container; only the height matters, and it depends on the current width
    override fun getPreferredSize(): Dimension = Dimension(JBUI.scale(40), super.getPreferredSize().height)

    override fun getMinimumSize(): Dimension = preferredSize

    override fun getMaximumSize(): Dimension = Dimension(Int.MAX_VALUE, preferredSize.height)

    override fun setBounds(x: Int, y: Int, width: Int, height: Int) {
        val widthChanged = width != this.width
        super.setBounds(x, y, width, height)
        if (widthChanged && super.getPreferredSize().height != height) {
            // The wrapped height is only known once the width is; lay out again with the right height
            SwingUtilities.invokeLater { revalidate() }
        }
    }
}
