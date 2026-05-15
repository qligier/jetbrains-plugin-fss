/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.ui

import ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.OperationOutcomeIssue
import ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.OperationOutcomeIssueSeverity
import com.intellij.ui.SimpleColoredComponent
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.BorderLayout
import java.awt.Component
import javax.swing.BorderFactory
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.ListCellRenderer

/**
 * Renders an issue on two lines: the severity icon, the location and the code on the first line, and the beginning of
 * the message on the second line. Many validator messages start with the same text, so the location is what
 * distinguishes them best.
 **/
internal class IssueListCellRenderer : ListCellRenderer<OperationOutcomeIssue> {
    private val title = SimpleColoredComponent().apply {
        isOpaque = false
        ipad = JBUI.emptyInsets()
    }

    private val subtitle = JBLabel().apply {
        // Aligns the subtitle with the title text, after the icon (both values are already scaled)
        val indent = SeverityIcons[OperationOutcomeIssueSeverity.ERROR].iconWidth + title.iconTextGap
        border = BorderFactory.createEmptyBorder(0, indent, 0, 0)
    }

    private val panel = JPanel(BorderLayout(0, JBUI.scale(2))).apply {
        border = JBUI.Borders.empty(5, 8)
        add(title, BorderLayout.NORTH)
        add(subtitle, BorderLayout.CENTER)
    }

    override fun getListCellRendererComponent(
        list: JList<out OperationOutcomeIssue>,
        value: OperationOutcomeIssue,
        index: Int,
        isSelected: Boolean,
        cellHasFocus: Boolean,
    ): Component {
        val focused = list.hasFocus()
        val foreground = UIUtil.getListForeground(isSelected, focused)
        val secondaryForeground = if (isSelected) foreground else UIUtil.getContextHelpForeground()
        panel.background = UIUtil.getListBackground(isSelected, focused)

        title.clear()
        title.icon = SeverityIcons[value.severity]
        val location = value.shortPrimaryLocation()
        val code = value.code?.code
        title.append(
            location ?: code ?: value.severity.label,
            SimpleTextAttributes(SimpleTextAttributes.STYLE_BOLD, foreground),
        )
        if (location != null && code != null) {
            title.append("  $code", SimpleTextAttributes(SimpleTextAttributes.STYLE_PLAIN, secondaryForeground))
        }

        subtitle.text = value.summary()
        subtitle.foreground = secondaryForeground

        panel.toolTipText = value.primaryLocation()
        return panel
    }
}
