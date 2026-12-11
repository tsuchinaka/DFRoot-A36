package df.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogParserTest {

    @Test
    fun kgLineBecomesFriendly() {
        val line = "[kg] pre=Active unlock=0 err=ok post=Active prop=Active service=ok flag=true client=locked"
        val entry = LogParser().parse(line, 0L)
        assertNotNull(entry)
        entry!!
        assertEquals("Knox Guard", entry.stage)
        assertEquals(LogKind.OK, entry.kind)
        assertTrue(entry.title.contains("neutralizado"))
        assertTrue(entry.detail.contains("Active"))
        assertEquals(line, entry.raw)
    }

    @Test
    fun unreadablePrefsIsWarn() {
        val entry = LogParser().parse("[kg] client prefs unreadable via su", 0L)!!
        assertEquals(LogKind.WARN, entry.kind)
        assertEquals("Knox Guard", entry.stage)
        assertTrue(entry.title.contains("ilegible"))
    }

    @Test
    fun stageHeaderChangesStage() {
        val parser = LogParser()
        val header = parser.parse("=== setup ===", 0L)!!
        assertEquals("Preparación", header.stage)
        val port = parser.parse("encap port: 1234", 1L)!!
        assertEquals("Preparación", port.stage)
        assertEquals("Puerto IPsec listo", port.title)
        assertEquals("1234", port.detail)
    }

    @Test
    fun failedLineIsError() {
        val entry = LogParser().parse("***FAILED***: check logs", 0L)!!
        assertEquals(LogKind.ERROR, entry.kind)
        assertEquals("Resultado", entry.stage)
        assertTrue(entry.title.contains("falló"))
        assertEquals("check logs", entry.detail)
    }

    @Test
    fun unknownLineFallsBack() {
        val entry = LogParser().parse("weird line", 0L)!!
        assertEquals("General", entry.stage)
        assertEquals("weird line", entry.title)
        assertEquals(LogKind.INFO, entry.kind)
    }

    @Test
    fun parseChunkKeepsOrderAndTimes() {
        val entries = LogParser().parseChunk("=== exploit ===\n* triggering...\n", 100L)
        assertEquals(2, entries.size)
        assertEquals(100L, entries[0].atMs)
        assertEquals(101L, entries[1].atMs)
        assertEquals("Disparando el exploit", entries[1].title)
    }
}
