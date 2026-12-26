package com.afaneca.myfin.data.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiVersionTest {
    @Test fun comparesEachPartAsANumber() {
        assertTrue(isApiVersionAtLeast("5.10.0", "5.9.0"))
        assertTrue(isApiVersionAtLeast("5.9.0", "5.9.0"))
        assertTrue(isApiVersionAtLeast("6.0", "5.9.0"))
        assertFalse(isApiVersionAtLeast("5.8.2", "5.9.0"))
    }

    @Test fun ignoresBuildMetadataAndPreReleaseTags() {
        assertTrue(isApiVersionAtLeast("5.9.0+abc1234", "5.9.0"))
        assertTrue(isApiVersionAtLeast("v5.9.1-beta", "5.9.0"))
    }

    @Test fun missingOrUnreadableVersionCountsAsOlder() {
        assertFalse(isApiVersionAtLeast(null, "5.9.0"))
        assertFalse(isApiVersionAtLeast("", "5.9.0"))
        assertFalse(isApiVersionAtLeast("dev", "5.9.0"))
    }
}
