package com.firatnexus.vitrin.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionsTest {
    @Test fun ordering() {
        assertTrue(Versions.compare("v2.0.1", "2.0.0")!! > 0)
        assertTrue(Versions.compare("2.0.0", "v2.0.1")!! < 0)
        assertEquals(0, Versions.compare("v1.4", "1.4.0"))
        assertTrue(Versions.compare("1.0.0", "1.0.0-rc.1")!! > 0)
        assertTrue(Versions.compare("1.0.0-rc.10", "1.0.0-rc.2")!! > 0)
        assertTrue(Versions.compare("1.1.1-beta.6", "1.1.1-beta.5")!! > 0)
        assertTrue(Versions.compare("Mira-0.5", "0.4.9")!! > 0)
        assertEquals(null, Versions.compare("latest", "1.0"))
    }

    @Test fun preTags() {
        assertTrue(Versions.isPreTag("v2.0.0-rc.1"))
        assertTrue(Versions.isPreTag("v1.1.1-beta.6"))
        assertTrue(Versions.isPreTag("v0.1.0-alpha"))
        assertTrue(Versions.isPreTag("1.0.0.dev1"))
        assertFalse(Versions.isPreTag("v0.5.0-redesign"))
        assertFalse(Versions.isPreTag("v2.0.1"))
        assertFalse(Versions.isPreTag("v1.0.0-debug"))
    }

    @Test fun tagVsAppVersion() {
        assertTrue(Versions.differs("v2.0.1", "2.0.0"))
        assertFalse(Versions.differs("v2.0.1", "2.0.1"))
        assertFalse(Versions.differs("v0.5", "0.5.0"))
    }
}
