package df.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextParseTest {

    @Test
    fun taStateParsesSecondParcelWord() {
        val parcel = "Result: Parcel(\n  00000000 00000002 '........'"
        assertEquals(2, TextParse.taState(parcel))
    }

    @Test
    fun taStateRejectsMissingInput() {
        assertEquals(-1, TextParse.taState(null))
        assertEquals(-1, TextParse.taState(""))
        assertEquals(-1, TextParse.taState("no parcel here"))
    }

    @Test
    fun kgStateAcceptsNamesAndNumbers() {
        assertEquals(2, TextParse.kgState("Active"))
        assertEquals(3, TextParse.kgState("locked"))
        assertEquals(4, TextParse.kgState("Completed"))
        assertEquals(0, TextParse.kgState("Prenormal"))
        assertEquals(5, TextParse.kgState("Error"))
        assertEquals(2, TextParse.kgState("2"))
        assertEquals(-1, TextParse.kgState("nonsense"))
        assertEquals(-1, TextParse.kgState(null))
        assertEquals("Locked", TextParse.kgStateName(3))
    }

    @Test
    fun simAbsentTracksLoadedSlots() {
        assertTrue(TextParse.simAbsent("ABSENT"))
        assertTrue(TextParse.simAbsent(" absent "))
        assertTrue(TextParse.simAbsent("ABSENT,ABSENT"))
        assertTrue(TextParse.simAbsent("NOT_READY,ABSENT"))
        assertTrue(TextParse.simAbsent("CARD_IO_ERROR"))
        assertFalse(TextParse.simAbsent("LOADED"))
        assertFalse(TextParse.simAbsent("LOADED,ABSENT"))
        assertFalse(TextParse.simAbsent("READY,ABSENT"))
        assertFalse(TextParse.simAbsent("PRESENT"))
        assertFalse(TextParse.simAbsent(""))
        assertFalse(TextParse.simAbsent(null))
    }

    @Test
    fun enrolledCoversActiveLockedCompleted() {
        assertTrue(TextParse.enrolled(2))
        assertTrue(TextParse.enrolled(3))
        assertTrue(TextParse.enrolled(4))
        assertFalse(TextParse.enrolled(0))
        assertFalse(TextParse.enrolled(1))
        assertFalse(TextParse.enrolled(5))
        assertFalse(TextParse.enrolled(-1))
    }
}
