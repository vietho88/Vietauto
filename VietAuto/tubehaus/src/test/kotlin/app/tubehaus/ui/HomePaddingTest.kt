package app.tubehaus.ui

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class HomePaddingTest {
    @Test fun wideTouchGridAndSmallInsetsNeverGiveNegativePadding() {
        for (edge in 0..8) assertEquals(0.dp, headingEndPadding(edge.dp))
    }

    @Test fun compactAndStandaloneShelvesKeepTheirExistingSpacing() {
        assertEquals(4.dp, headingEndPadding(12.dp))
        assertEquals(8.dp, headingEndPadding(16.dp))
        assertEquals(20.dp, headingEndPadding(28.dp))
    }
}
