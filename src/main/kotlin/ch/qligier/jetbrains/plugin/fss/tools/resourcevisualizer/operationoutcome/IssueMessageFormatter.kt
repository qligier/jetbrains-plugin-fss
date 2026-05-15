/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome

/**
 * Re-flows the messages produced by validators (mainly the HL7 validator), which tend to concatenate many
 * sub-messages in a single line, so that they are readable.
 **/
internal object IssueMessageFormatter {
    private const val BULLET = "\n  • "
    private const val NUMBERED_INDENT = "\n    "

    /** Matches the numbered items of the validator "Slice info" messages: `Slice info: 1.) …,  2.) …`. */
    private val NUMBERED_ITEM = Regex("""(?<=[:,])\s+(?=\d+\.\)\s)""")

    /**
     * Formats the message.
     *
     * @param message The raw message.
     * @param paths The paths (expressions and locations) of the issue. The validator prefixes each sub-message with
     * the path (e.g. `…: Bundle.entry[0]: Does not match slice 'A', Bundle.entry[0]: Does not match slice 'B'`), which is
     * used to split the sub-messages in a bulleted list.
     */
    fun format(
        message: String,
        paths: List<String>,
    ): String {
        var result = message.trim()
        paths
            .filter { it.isNotBlank() }
            .distinct()
            .sortedByDescending { it.length }
            .forEach { path ->
                val subMessagePrefix = Regex("""([,:])\s+${Regex.escape(path)}:\s+""")
                result =
                    subMessagePrefix.replace(result) { match ->
                        if (match.groupValues[1] == ":") ":$BULLET" else BULLET
                    }
            }
        result = NUMBERED_ITEM.replace(result, NUMBERED_INDENT)
        return result
    }
}
