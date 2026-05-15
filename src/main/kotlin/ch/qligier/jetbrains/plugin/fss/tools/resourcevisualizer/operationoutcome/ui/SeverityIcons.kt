/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.ui

import ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome.OperationOutcomeIssueSeverity
import com.intellij.openapi.util.IconLoader
import javax.swing.Icon

/**
 * The icons representing the severity of an issue.
 **/
internal object SeverityIcons {
    private val icons: Map<OperationOutcomeIssueSeverity, Icon> = mapOf(
        OperationOutcomeIssueSeverity.FATAL to load("fatal.svg"),
        OperationOutcomeIssueSeverity.ERROR to load("error.svg"),
        OperationOutcomeIssueSeverity.WARNING to load("warning.svg"),
        OperationOutcomeIssueSeverity.INFORMATION to load("info.svg"),
        OperationOutcomeIssueSeverity.UNKNOWN to load("unknown.svg"),
    )

    operator fun get(severity: OperationOutcomeIssueSeverity): Icon = icons.getValue(severity)

    private fun load(filename: String): Icon =
        IconLoader.getIcon("/icons/operationoutcome/$filename", SeverityIcons::class.java)
}
