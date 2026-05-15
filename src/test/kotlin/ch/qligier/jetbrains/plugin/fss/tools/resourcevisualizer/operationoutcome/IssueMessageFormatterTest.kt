/*
 * Copyright 2026 Quentin Ligier. Use of this source code is governed by the MIT license.
 */

package ch.qligier.jetbrains.plugin.fss.tools.resourcevisualizer.operationoutcome

import org.junit.Assert.assertEquals
import org.junit.Test

class IssueMessageFormatterTest {
    @Test
    fun splitsValidatorSubMessagesOnThePath() {
        val message = "This element does not match any known slice and slicing is CLOSED: " +
            "Bundle.entry[0]: Does not match slice 'A' (discriminator: x), " +
            "Bundle.entry[0]: Details for Bundle matching against profile http://a|1.0, " +
            "Bundle.entry[0]: Does not match slice 'B'"
        val expected = "This element does not match any known slice and slicing is CLOSED:\n" +
            "  • Does not match slice 'A' (discriminator: x)\n" +
            "  • Details for Bundle matching against profile http://a|1.0\n" +
            "  • Does not match slice 'B'"
        assertEquals(expected, IssueMessageFormatter.format(message, listOf("Bundle.entry[0]")))
    }

    @Test
    fun splitsNumberedSliceInfo() {
        val message = "Does not match (check it) Slice info: 1.) a = true,  2.) b = false"
        val expected = "Does not match (check it) Slice info:\n    1.) a = true,\n    2.) b = false"
        assertEquals(expected, IssueMessageFormatter.format(message, listOf("Bundle.entry[0]")))
    }

    @Test
    fun leavesOtherMessagesUntouched() {
        val message = "The concept '264358009' has a status of inactive, and its use should be reviewed"
        assertEquals(message, IssueMessageFormatter.format(message, listOf("Bundle.entry[1].code")))
    }
}
