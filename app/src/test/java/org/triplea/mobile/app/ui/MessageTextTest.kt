package org.triplea.mobile.app.ui

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MessageTextTest {
    @Test
    fun aLineBrokenInASentenceIsJoined() {
        val lines = listOf("You signed a  Non Agression Pact:", "The Russians aren't moving their troops this", "turn. You cannot invade!")
        assertEquals(
            listOf("You signed a Non Agression Pact:", "The Russians aren't moving their troops this turn. You cannot invade!"),
            messageLines(lines),
        )
    }

    @Test
    fun aReportLineIsSplitIntoNameEventAndResult() {
        assertEquals(
            "Germans 1 Swedish Iron Ore\nGermans met a national objective for an additional 3 PUs\nend with 41 PUs",
            reportLine("Objective Germans 1 Swedish Iron Ore: Germans met a national objective for an additional 3 PUs; end with 41 PUs", Color.Gray).text,
        )
        assertEquals("Germans collect 36 PUs\nend with 38 PUs", reportLine("Germans collect 36 PUs; end with 38 PUs", Color.Gray).text)
        assertEquals("Nothing to report", reportLine("Nothing to report", Color.Gray).text)
    }
}
