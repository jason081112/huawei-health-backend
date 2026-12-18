package io.github.jason081112.wristdecode.ingest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneTimeTest {

    @Test
    fun `huawei tz +0800 parses to +08_00`() {
        val z = ZoneTime.parseZone("+0800")
        assertEquals("+08:00", z.id)
    }

    @Test
    fun `GMT+08_00 and +08_00 accepted`() {
        assertEquals("+08:00", ZoneTime.parseZone("GMT+08:00").id)
        assertEquals("+08:00", ZoneTime.parseZone("+08:00").id)
    }

    @Test
    fun `invalid tz falls back to UTC`() {
        assertTrue(ZoneTime.parseZone("not-a-zone").id == "UTC" || ZoneTime.parseZone("not-a-zone").id == "Z")
        assertTrue(ZoneTime.parseZone(null).id == "UTC" || ZoneTime.parseZone(null).id == "Z")
    }

    @Test
    fun `split produces date hour month in zone`() {
        // 2026-01-01T08:30:00+08:00 = 2026-01-01T00:30:00Z
        // 2026-01-01T08:30:00+08:00 = 2026-01-01T00:30:00Z
        val ms = 1767227400000L
        val parts = ZoneTime.split(ms, "+0800")
        assertEquals("2026-01-01", parts.localDate)
        assertEquals(8, parts.localHour)
        assertEquals("2026-01", parts.localMonth)
        val utc = ZoneTime.split(ms, null)
        assertEquals(0, utc.localHour)
    }

    @Test
    fun `parseEpochMillis accepts epoch text and ISO`() {
        assertEquals(1767227400000L, ZoneTime.parseEpochMillis("1767227400000"))
        assertEquals(1767227400000L, ZoneTime.parseEpochMillis("2026-01-01T00:30:00Z"))
        assertEquals(null, ZoneTime.parseEpochMillis("garbage"))
        assertEquals(null, ZoneTime.parseEpochMillis(null))
    }
}
