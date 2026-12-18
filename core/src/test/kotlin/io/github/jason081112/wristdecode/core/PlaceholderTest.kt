package io.github.jason081112.wristdecode.core

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceholderTest {
    @Test
    fun versionIsPinned() {
        assertEquals("0.1.0", Core.VERSION)
    }
}
