package io.github.jason081112.wristdecode.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanonicalJsonTest {

    @Test
    fun `object keys sorted by unicode order no whitespace`() {
        val c = CanonicalJson.canonicalize("""{"b":1,"a":2,"中":3,"A":4}""")
        assertEquals("""{"A":4,"a":2,"b":1,"中":3}""", c)
    }

    @Test
    fun `arrays keep order`() {
        val c = CanonicalJson.canonicalize("""{"list":[3,1,2]}""")
        assertEquals("""{"list":[3,1,2]}""", c)
    }

    @Test
    fun `numbers use BigDecimal plain text`() {
        assertEquals("""{"a":1.5}""", CanonicalJson.canonicalize("""{"a":1.50}"""))
        assertEquals("""{"a":1000}""", CanonicalJson.canonicalize("""{"a":1E3}"""))
        assertEquals("""{"a":1}""", CanonicalJson.canonicalize("""{"a":1.0}"""))
    }

    @Test
    fun `nested and whitespace removed`() {
        val c = CanonicalJson.canonicalize("""{ "x" : { "b" : 1 , "a" : [1, 2] } }""")
        assertEquals("""{"x":{"a":[1,2],"b":1}}""", c)
    }

    @Test
    fun `payload hash is lowercase sha256 hex`() {
        val h = CanonicalJson.payloadHash("""{"a":1}""")
        assertEquals(64, h.length)
        assertTrue(h == h.lowercase())
        // 稳定性：不同写法同一语义 → 同 hash
        assertEquals(h, CanonicalJson.payloadHash("""{ "a" : 1 }"""))
    }

    @Test
    fun `duplicate keys last value wins`() {
        val c = CanonicalJson.canonicalize("""{"a":1,"a":2}""")
        assertEquals("""{"a":2}""", c)
    }
}

class IdentityTest {

    @Test
    fun `source observation id is deterministic sha256 of triple pipe join`() {
        val id1 = Identity.sourceObservationId("abc", "path.json", 0)
        val id2 = Identity.sourceObservationId("abc", "path.json", 0)
        val id3 = Identity.sourceObservationId("abc", "path.json", 1)
        assertEquals(id1, id2)
        assertTrue(id1 != id3)
        assertEquals(64, id1.length)
    }

    @Test
    fun `event uuid is stable for same locator and differs for others`() {
        val u1 = Identity.eventUuid("500007", "r1", "2026-01-01T00:00:00", "RECORD")
        val u2 = Identity.eventUuid("500007", "r1", "2026-01-01T00:00:00", "RECORD")
        val u3 = Identity.eventUuid("500007", "r1", "2026-01-02T00:00:00", "RECORD")
        assertEquals(u1, u2)
        assertTrue(u1 != u3)
        // UUIDv5 风格：版本位 5、RFC4122 variant
        assertTrue(u1.contains("-5"))
    }
}
