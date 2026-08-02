package com.lumenote.app.reminder

import org.junit.Assert.assertEquals
import org.junit.Test

class OemStartupManagerTest {
    @Test
    fun detectsHuaweiAndHonorSeparately() {
        assertEquals(OemFamily.HUAWEI, OemFamily.detect("HUAWEI", "HUAWEI"))
        assertEquals(OemFamily.HONOR, OemFamily.detect("HONOR", "HONOR"))
    }

    @Test
    fun detectsXiaomiSubBrands() {
        assertEquals(OemFamily.XIAOMI, OemFamily.detect("Xiaomi", "Redmi"))
        assertEquals(OemFamily.XIAOMI, OemFamily.detect("unknown", "POCO"))
        assertEquals(OemFamily.XIAOMI, OemFamily.detect("Blackshark", "unknown"))
    }

    @Test
    fun detectsVivoAndOplusFamilies() {
        assertEquals(OemFamily.VIVO, OemFamily.detect("vivo", "iQOO"))
        assertEquals(OemFamily.OPLUS, OemFamily.detect("OPPO", "OPPO"))
        assertEquals(OemFamily.OPLUS, OemFamily.detect("unknown", "realme"))
        assertEquals(OemFamily.OPLUS, OemFamily.detect("OnePlus", "OnePlus"))
    }

    @Test
    fun leavesStandardAndroidWithoutExtraSetup() {
        assertEquals(OemFamily.OTHER, OemFamily.detect("Google", "google"))
    }

    @Test
    fun detectsSamsungWithoutAddingAnUnnecessaryManualStep() {
        assertEquals(OemFamily.SAMSUNG, OemFamily.detect("samsung", "samsung"))
    }
}
