package com.lumenote.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {
    @Test
    fun acceptsHttpsUpdateUrl() {
        assertTrue(isHttpsUrl("https://updates.example.com/lumenote.apk"))
    }

    @Test
    fun rejectsInsecureOrMalformedUpdateUrl() {
        assertFalse(isHttpsUrl("http://example.com/app.apk"))
        assertFalse(isHttpsUrl("not a url"))
    }
}
