package com.opensound.oraimo.protocol

import org.junit.Assert.*
import org.junit.Test

class RcspProtocolTest {

    @Test
    fun authCipherProducesDeterministic17ByteOutput() {
        val challenge = ByteArray(17) { i -> if (i == 0) 0 else i.toByte() }
        val out1 = JlAuthCipher.getEncryptedAuthData(challenge)
        val out2 = JlAuthCipher.getEncryptedAuthData(challenge)
        assertEquals(17, out1.size)
        assertEquals(0x01.toByte(), out1[0])
        assertArrayEquals(out1, out2)
        assertFalse(out1.copyOfRange(1, 17).contentEquals(challenge.copyOfRange(1, 17)))
    }

    @Test
    fun rcspFrameRoundTripAndChunkedReassembly() {
        val cmd1 = RcspCodec.buildGetAdvInfo(sn = 7)
        val cmd2 = RcspCodec.buildCustomToggle(sn = 8, cmdId = OraimoCustomCmd.DUAL_DEVICE_SWITCH, enabled = true)
        val combined = byteArrayOf(0x00, 0xFF.toByte()) + cmd1.encode() + cmd2.encode()

        val parser = RcspStreamParser()
        val parsed = mutableListOf<RcspFrame>()
        var i = 0
        while (i < combined.size) {
            val end = (i + 3).coerceAtMost(combined.size)
            parsed.addAll(parser.feed(combined.copyOfRange(i, end)))
            i = end
        }

        assertEquals(2, parsed.size)
        assertEquals(RcspOpcodes.GET_ADV_INFO, parsed[0].opCode)
        assertEquals(7, parsed[0].sn)
        assertTrue(parsed[0].isCommand)
        assertTrue(parsed[0].needsResponse)

        assertEquals(RcspOpcodes.EXTRA_CUSTOM, parsed[1].opCode)
        assertEquals(8, parsed[1].sn)
        assertArrayEquals(byteArrayOf(0x0A, 0x02), parsed[1].payload)
    }

    @Test
    fun eqCommandAlwaysUsesNonDynamic11ByteFormatAndClampsTo10Db() {
        val frame = RcspCodec.buildSetEq(
            sn = 3,
            mode = 6,
            gains = listOf(12, -12, 5, 0, -3, 4, 8, 0, 0, 0)
        )
        assertEquals(RcspOpcodes.SET_SYS_INFO, frame.opCode)
        // Payload: [func=0xFF, ltvLen=12, attrType=4, mode=6 (no 0x80 bit), 10 signed band bytes]
        assertEquals(14, frame.payload.size)
        assertEquals(0xFF.toByte(), frame.payload[0])
        assertEquals(12.toByte(), frame.payload[1])
        assertEquals(4.toByte(), frame.payload[2])
        assertEquals(6.toByte(), frame.payload[3]) // dynamic bit 0x80 MUST be 0!
        assertEquals(10.toByte(), frame.payload[4]) // +12 clamped to +10
        assertEquals((-10).toByte(), frame.payload[5]) // -12 clamped to -10
        assertEquals(5.toByte(), frame.payload[6])
    }

    @Test
    fun freePods3CHardwareCapabilitiesStrictlyMatchDevice() {
        val profile = OraimoDeviceCatalog.matchByName("oraimo FreePods 3C")!!
        assertEquals(104, profile.deviceType)
        assertEquals(7, profile.activeEqBandCount)

        val state = DeviceState(profile = profile)
        val f = state.features
        assertFalse("FreePods 3C has no ANC", f.anc)
        assertFalse("FreePods 3C has no Dual-Device", f.dualDevice)
        assertFalse("FreePods 3C has no Dual-Device list", f.dualDeviceList)
        assertFalse("FreePods 3C has no Spatial Audio", f.spatialAudio)
        assertFalse("FreePods 3C has no Adaptive Volume", f.adaptiveVolume)
        assertFalse("FreePods 3C has no Find Earbuds", f.findEarbuds)
        assertFalse("FreePods 3C has no Rename", f.renameDevice)
        assertTrue("FreePods 3C supports Game Mode", f.gameMode)
        assertTrue("FreePods 3C supports Touch Controls", f.touchControls)
    }

    @Test
    fun openSnapN2HardwareCapabilitiesStrictlyMatchDevice() {
        val profile = OraimoDeviceCatalog.matchByName("Cliffe's oraimo OpenSnap N2")!!
        assertEquals(374, profile.deviceType)
        assertEquals(7, profile.activeEqBandCount)

        val state = DeviceState(profile = profile)
        val f = state.features
        assertFalse("OpenSnap N2 has no ANC", f.anc)
        assertTrue("OpenSnap N2 supports Dual-Device switch", f.dualDevice)
        assertFalse("OpenSnap N2 does not support 0x19 host list", f.dualDeviceList)
        assertTrue("OpenSnap N2 supports Spatial Audio", f.spatialAudio)
        assertTrue("OpenSnap N2 supports Adaptive Volume", f.adaptiveVolume)
        assertTrue("OpenSnap N2 supports Find Earbuds", f.findEarbuds)
        assertTrue("OpenSnap N2 supports Touch Controls", f.touchControls)
        assertTrue("OpenSnap N2 supports Game Mode", f.gameMode)
        assertFalse("OpenSnap N2 does not support Rename", f.renameDevice)
    }

    @Test
    fun batteryStateHidesCaseWhenZeroOrUnreported() {
        val noCase = BatteryState(leftPercent = 80, rightPercent = 75, casePercent = 0)
        assertTrue(noCase.hasLeft)
        assertTrue(noCase.hasRight)
        assertFalse(noCase.hasCase)

        val withCase = BatteryState(leftPercent = 80, rightPercent = 75, casePercent = 64)
        assertTrue(withCase.hasCase)
    }

    @Test
    fun catalogMatchesAllExpectedJieliModels() {
        val fp3c = OraimoDeviceCatalog.matchByName("oraimo FreePods 3C")!!
        assertEquals(104, fp3c.deviceType)
        assertEquals(DeviceVisualType.FREEPODS_3C, fp3c.visualType)

        val n2 = OraimoDeviceCatalog.matchByName("Cliffe's oraimo OpenSnap N2")!!
        assertEquals(374, n2.deviceType)
        assertEquals(DeviceVisualType.OPENSNAP_N2, n2.visualType)

        val sp = OraimoDeviceCatalog.matchByName("oraimo SpacePods")!!
        assertEquals(1059, sp.deviceType)
        assertEquals(DeviceVisualType.SPACEPODS, sp.visualType)
        assertTrue(sp.supportsAnc)
        assertFalse(sp.supportsDualDevice)

        val sb = OraimoDeviceCatalog.matchByName("oraimo SpaceBuds")!!
        assertEquals(630, sb.deviceType)
        assertEquals(DeviceVisualType.SPACEBUDS, sb.visualType)

        val sb2 = OraimoDeviceCatalog.matchByName("oraimo SpaceBuds 2")!!
        assertEquals(631, sb2.deviceType)
        assertEquals(DeviceVisualType.SPACEBUDS_2, sb2.visualType)

        val sbNeo = OraimoDeviceCatalog.matchByName("oraimo SpaceBuds Neo")!!
        assertEquals(323, sbNeo.deviceType)
        assertEquals(DeviceVisualType.SPACEBUDS_NEO, sbNeo.visualType)

        assertEquals(610, OraimoDeviceCatalog.matchByName("oraimo BoomPop2")?.deviceType)
        assertEquals(300, OraimoDeviceCatalog.matchByName("oraimo SpaceBox")?.deviceType)
        assertEquals(917, OraimoDeviceCatalog.matchByName("oraimo BoomPop Pro")?.deviceType)
        assertTrue(
            OraimoDeviceCatalog.isLikelyJieliSpp(
                "oraimo SpacePods",
                listOf(OraimoDeviceCatalog.UUID_JIELI_SPP)
            )
        )
    }
}
