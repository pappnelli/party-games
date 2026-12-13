package hu.partygames.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LanAddressTest {
    @Test
    fun wifiAndHotspotComeBeforeEverythingElse() {
        val mobile = Address("rmnet_data0", "10.20.30.40")
        val cable = Address("eth0", "192.168.1.9")
        val wifi = Address("wlan0", "10.0.0.5")
        val hotspot = Address("ap0", "192.168.43.1")
        assertEquals("192.168.43.1", pickAddress(listOf(mobile, cable, wifi, hotspot)))
        assertEquals("10.0.0.5", pickAddress(listOf(mobile, cable, wifi)))
        assertEquals("192.168.1.9", pickAddress(listOf(mobile, cable)))
        assertNull(pickAddress(listOf(mobile)))
    }
}
