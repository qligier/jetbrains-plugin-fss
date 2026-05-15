/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.ui

import ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.ExtensionNode
import ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.OperationOutcomeIssue
import com.intellij.ui.ScrollPaneFactory
import com.intellij.ui.SimpleColoredComponent
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.*
import javax.swing.*

/**
 * The panel showing all the details of an issue. All texts wrap to the available width and are selectable.
 **/
internal class IssueDetailsPanel : JPanel(BorderLayout()) {
    private val content = ContentPanel()
    private val scrollPane =
        ScrollPaneFactory.createScrollPane(content, true).apply {
            horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        }
    private val emptyLabel =
        JBLabel("Select an issue to see its details", SwingConstants.CENTER).apply {
            foreground = UIUtil.getContextHelpForeground()
        }

    init {
        showIssue(null)
    }

    fun showIssue(issue: OperationOutcomeIssue?) {
        removeAll()
        if (issue == null) {
            add(emptyLabel, BorderLayout.CENTER)
        } else {
            content.build(issue)
            add(scrollPane, BorderLayout.CENTER)
            scrollPane.viewport.viewPosition = Point(0, 0)
        }
        revalidate()
        repaint()
    }

    /**
     * A vertical stack of components that follows the width of the viewport, so that texts can wrap.
     */
    private class ContentPanel :
        JPanel(GridBagLayout()),
        Scrollable {
        private var row = 0

        init {
            border = JBUI.Borders.empty(12, 16, 16, 16)
        }

        fun build(issue: OperationOutcomeIssue) {
            removeAll()
            row = 0

            addRow(createHeader(issue))
            issue.codeDefinition()?.let { definition ->
                addRow(
                    WrappingTextArea(definition).apply { foreground = UIUtil.getContextHelpForeground() },
                    topGap = 4,
                )
            }

            addSection("Message", WrappingTextArea(issue.formattedMessage))
            issue.separateDiagnostics?.let { addSection("Diagnostics", WrappingTextArea(it, monospace = true)) }

            if (issue.expressions.isNotEmpty()) {
                val title = if (issue.expressions.size > 1) "Expressions" else "Expression"
                addSection(title, *issue.expressions.map { WrappingTextArea(it, monospace = true) }.toTypedArray())
            }
            if (issue.locations.isNotEmpty()) {
                val title = if (issue.locations.size > 1) "Locations" else "Location"
                addSection(title, *issue.locations.map { WrappingTextArea(it, monospace = true) }.toTypedArray())
            }

            val properties =
                listOfNotNull(
                    issue.sourcePosition()?.let { "Source position" to it },
                    issue.messageId?.let { "Message ID" to it },
                    issue.issueSource?.let { "Issue source" to it },
                    issue.instanceId?.let { "Instance ID" to it },
                    issue.detectedIssue?.let { "Detected issue" to it },
                    issue.id?.let { "Issue ID" to it },
                )
            if (properties.isNotEmpty()) {
                val grid = KeyValueGrid()
                properties.forEach { (key, value) -> grid.addEntry(key, value) }
                addSection("Properties", grid)
            }

            if (issue.otherExtensions.isNotEmpty()) {
                val grid = KeyValueGrid()
                issue.otherExtensions.forEach { grid.addExtension(it, depth = 0) }
                addSection("Other extensions", grid)
            }

            // Pushes everything to the top
            add(
                JPanel().apply { isOpaque = false },
                GridBagConstraints().apply {
                    gridx = 0
                    gridy = row++
                    weighty = 1.0
                    fill = GridBagConstraints.BOTH
                },
            )
            revalidate()
            repaint()
        }

        private fun addSection(
            title: String,
            vararg components: JComponent,
        ) {
            addRow(
                JBLabel(title).apply {
                    font = JBFont.label().asBold()
                },
                topGap = 16,
            )
            components.forEachIndexed { index, component ->
                addRow(component, topGap = if (index == 0) 4 else 6)
            }
        }

        private fun addRow(
            component: JComponent,
            topGap: Int = 0,
        ) {
            add(
                component,
                GridBagConstraints().apply {
                    gridx = 0
                    gridy = row++
                    weightx = 1.0
                    fill = GridBagConstraints.HORIZONTAL
                    anchor = GridBagConstraints.NORTHWEST
                    insets = JBUI.insetsTop(topGap)
                },
            )
        }

        private fun createHeader(issue: OperationOutcomeIssue): JComponent =
            SimpleColoredComponent().apply {
                isOpaque = false
                ipad = JBUI.emptyInsets()
                font = JBFont.h3()
                icon = SeverityIcons[issue.severity]
                append(issue.severity.label, SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES)
                val code = issue.code?.code
                if (code != null) {
                    append("   $code", SimpleTextAttributes.REGULAR_ATTRIBUTES)
                    issue
                        .codeDisplay()
                        ?.takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) }
                        ?.let { append(" · $it", SimpleTextAttributes.GRAYED_ATTRIBUTES) }
                }
            }

        override fun getPreferredScrollableViewportSize(): Dimension = preferredSize

        override fun getScrollableUnitIncrement(
            visibleRect: Rectangle,
            orientation: Int,
            direction: Int,
        ): Int = JBUI.scale(16)

        override fun getScrollableBlockIncrement(
            visibleRect: Rectangle,
            orientation: Int,
            direction: Int,
        ): Int = if (orientation == SwingConstants.VERTICAL) visibleRect.height else visibleRect.width

        override fun getScrollableTracksViewportWidth(): Boolean = true

        override fun getScrollableTracksViewportHeight(): Boolean = false
    }

    /**
     * A two-column grid of keys and values.
     */
    private class KeyValueGrid : JPanel(GridBagLayout()) {
        private var row = 0

        init {
            isOpaque = false
        }

        fun addEntry(
            key: String,
            value: String,
            depth: Int = 0,
            tooltip: String? = null,
        ) {
            add(createKeyLabel(key, tooltip), keyConstraints(depth))
            add(
                WrappingTextArea(value),
                GridBagConstraints().apply {
                    gridx = 1
                    gridy = row
                    weightx = 1.0
                    fill = GridBagConstraints.HORIZONTAL
                    anchor = GridBagConstraints.NORTHWEST
                    insets = Insets(topGap(), 0, 0, 0)
                },
            )
            row++
        }

        fun addExtension(
            node: ExtensionNode,
            depth: Int,
        ) {
            val value = node.value
            if (value != null) {
                addEntry(node.shortName(), value, depth, tooltip = node.url)
            } else {
                // A complex extension: its URL as a header spanning both columns
                add(
                    WrappingTextArea(node.url),
                    keyConstraints(depth).apply {
                        gridwidth = 2
                        weightx = 1.0
                        fill = GridBagConstraints.HORIZONTAL
                    },
                )
                row++
            }

            // Repeated sub-extensions (e.g. a list of packages) are grouped on a single entry
            node.children
                .groupBy { it.url }
                .forEach { (_, siblings) ->
                    if (siblings.size > 1 && siblings.all { it.value != null && it.children.isEmpty() }) {
                        addEntry(
                            siblings.first().shortName(),
                            siblings.joinToString("\n") { it.value.orEmpty() },
                            depth + 1,
                            tooltip = siblings.first().url,
                        )
                    } else {
                        siblings.forEach { addExtension(it, depth + 1) }
                    }
                }
        }

        private fun createKeyLabel(
            key: String,
            tooltip: String?,
        ): JBLabel =
            JBLabel(key).apply {
                foreground = UIUtil.getContextHelpForeground()
                toolTipText = tooltip
            }

        private fun keyConstraints(depth: Int): GridBagConstraints =
            GridBagConstraints().apply {
                gridx = 0
                gridy = row
                anchor = GridBagConstraints.NORTHWEST
                insets = Insets(topGap(), JBUI.scale(16) * depth, 0, JBUI.scale(16))
            }

        private fun topGap(): Int = if (row == 0) 0 else JBUI.scale(4)
    }
}
