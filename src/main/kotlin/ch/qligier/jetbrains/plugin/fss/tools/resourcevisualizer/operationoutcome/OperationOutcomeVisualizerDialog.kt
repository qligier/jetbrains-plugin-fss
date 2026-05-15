/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome

import ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.ui.IssueDetailsPanel
import ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.ui.IssueListCellRenderer
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.*
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBList
import com.intellij.util.ui.JBUI
import dev.ohs.fhir.model.r4.OperationOutcome
import java.awt.BorderLayout
import java.awt.FlowLayout
import javax.swing.Action
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.ListSelectionModel
import javax.swing.event.DocumentEvent

/**
 * A dialog window that visualizes the content of an OperationOutcome resource in a user-friendly way.
 *
 * The issues are listed on the left, with a search field and severity filters on top, and the details of the selected
 * issue are shown on the right.
 **/
class OperationOutcomeVisualizerDialog(
    project: Project?,
    operationOutcome: OperationOutcome,
) : DialogWrapper(project, true) {
    private val issues: List<OperationOutcomeIssue> =
        operationOutcome.issue.map { OperationOutcomeIssue.from(it) }.sort()

    private val listModel = CollectionListModel<OperationOutcomeIssue>()
    private val detailsPanel = IssueDetailsPanel()
    private val issueList =
        object : JBList<OperationOutcomeIssue>(listModel) {
            // The cells take the width of the list, so that long messages are truncated instead of scrolled
            override fun getScrollableTracksViewportWidth(): Boolean = true
        }.apply {
            cellRenderer = IssueListCellRenderer()
            selectionMode = ListSelectionModel.SINGLE_SELECTION
            emptyText.text =
                if (issues.isEmpty()) "The OperationOutcome contains no issues" else "No issues match the filters"
            addListSelectionListener { event ->
                if (!event.valueIsAdjusting) {
                    detailsPanel.showIssue(selectedValue)
                }
            }
        }

    private val searchField =
        SearchTextField(false).apply {
            textEditor.emptyText.text = "Search in messages, expressions, codes…"
            addDocumentListener(
                object : DocumentAdapter() {
                    override fun textChanged(e: DocumentEvent) = applyFilters()
                },
            )
        }

    private val severityFilters: Map<OperationOutcomeIssueSeverity, JBCheckBox> =
        issues
            .groupingBy { it.severity }
            .eachCount()
            .toSortedMap()
            .mapValues { (severity, count) ->
                JBCheckBox("${severity.pluralLabel} ($count)", true).apply {
                    addActionListener { applyFilters() }
                }
            }

    init {
        title = "OperationOutcome Visualizer"
        setOKButtonText("Close")
        init()
        applyFilters()
    }

    override fun createNorthPanel(): JComponent =
        JPanel(BorderLayout(JBUI.scale(12), 0)).apply {
            border = JBUI.Borders.emptyBottom(8)
            add(searchField, BorderLayout.CENTER)
            add(
                JPanel(FlowLayout(FlowLayout.RIGHT, JBUI.scale(8), 0)).apply {
                    severityFilters.values.forEach { add(it) }
                },
                BorderLayout.EAST,
            )
        }

    override fun createCenterPanel(): JComponent =
        OnePixelSplitter(false, "fss.operation-outcome-visualizer.splitter", 0.4f).apply {
            firstComponent = ScrollPaneFactory.createScrollPane(issueList, true)
            secondComponent = detailsPanel
            border = JBUI.Borders.customLine(JBUI.CurrentTheme.CustomFrameDecorations.separatorForeground())
            preferredSize = JBUI.size(1100, 650)
        }

    override fun getPreferredFocusedComponent(): JComponent = issueList

    override fun getDimensionServiceKey(): String = "fss-operation-outcome-visualizer-dialog"

    override fun createActions(): Array<out Action> = arrayOf(okAction)

    private fun applyFilters() {
        val query = searchField.text.trim().lowercase()
        val previousSelection = issueList.selectedValue
        val visibleIssues =
            issues.filter { issue ->
                severityFilters[issue.severity]?.isSelected != false && (query.isEmpty() || issue.matches(query))
            }
        listModel.replaceAll(visibleIssues)

        val indexToSelect = visibleIssues.indexOfFirst { it === previousSelection }.takeIf { it >= 0 } ?: 0
        if (visibleIssues.isEmpty()) {
            detailsPanel.showIssue(null)
        } else {
            issueList.selectedIndex = indexToSelect
            issueList.ensureIndexIsVisible(indexToSelect)
            // The selection listener isn't called if the selected index didn't change, but the item may have
            detailsPanel.showIssue(issueList.selectedValue)
        }
    }
}
