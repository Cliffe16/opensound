package com.opensound.oraimo.protocol

enum class DeviceFormFactor {
    TWS_EARBUDS,
    OPEN_EAR,
    HEADPHONES,
    NECKBAND,
    SPEAKER
}

enum class DeviceVisualType {
    FREEPODS_3C,
    OPENSNAP_N2,
    OPENSNAP_CLIP,
    SPACEPODS,
    SPACEBUDS,
    SPACEBUDS_2,
    SPACEBUDS_NEO,
    HEADPHONES,
    NECKBAND,
    SPEAKER
}

enum class EqCurveFamily {
    DEFAULT,
    OPEN_EAR_374,
    SPACEBUDS_630,
    BOOMPOP_610
}

data class OraimoDeviceProfile(
    val modelName: String,
    val deviceType: Int,
    val modelCode: String,
    val formFactor: DeviceFormFactor,
    val visualType: DeviceVisualType,
    val nameKeywords: List<String>,
    val supportsAnc: Boolean = false,
    val supportsDualDevice: Boolean = false,
    val supportsDualDeviceList: Boolean = false,
    val supportsSpatialAudio: Boolean = false,
    val supportsAdaptiveVolume: Boolean = false,
    val supportsInEarDetection: Boolean = false,
    val supportsGameMode: Boolean = true,
    val supportsFindEarbuds: Boolean = false,
    val supportsTouchControls: Boolean = true,
    val supportsCaseControls: Boolean = false,
    val supportsLongPress: Boolean = false,
    val supportsRename: Boolean = false,
    val supportsBalanceEq: Boolean = false,
    val eqFamily: EqCurveFamily = EqCurveFamily.DEFAULT
) {
    val isSingleUnit: Boolean
        get() = formFactor == DeviceFormFactor.HEADPHONES ||
            formFactor == DeviceFormFactor.NECKBAND ||
            formFactor == DeviceFormFactor.SPEAKER

    val activeEqBandCount: Int
        get() = if (eqFamily == EqCurveFamily.SPACEBUDS_630) 10 else 7

    val eqFrequenciesHz: List<Int>
        get() = if (eqFamily == EqCurveFamily.SPACEBUDS_630) {
            listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
        } else {
            listOf(60, 150, 400, 1000, 2400, 6000, 15000)
        }
}

/**
 * Hardware-verified catalog of Oraimo audio devices that use Classic Bluetooth SPP,
 * strictly matched to each model's real hardware capabilities from CYDeviceBean & ub.j1.
 */
object OraimoDeviceCatalog {

    const val UUID_SPP = "00001101-0000-1000-8000-00805f9b34fb"
    const val UUID_JIELI_SPP = "df21fe2c-2515-4fdb-8886-f12c4d67927c"
    const val UUID_ORAIMO_SPP = "fe010000-1234-5678-abcd-00805f9b34fb"

    val profiles: List<OraimoDeviceProfile> = listOf(
        // ── TWS Earbuds ──────────────────────────────────────────
        OraimoDeviceProfile(
            modelName = "oraimo FreePods 3C",
            deviceType = 104,
            modelCode = "104DC",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.FREEPODS_3C,
            nameKeywords = listOf("freepods 3c", "freepods 3", "otw-330", "104dc"),
            supportsAnc = false,
            supportsDualDevice = false,
            supportsDualDeviceList = false,
            supportsSpatialAudio = false,
            supportsAdaptiveVolume = false,
            supportsFindEarbuds = false,
            supportsGameMode = true,
            supportsTouchControls = true,
            supportsRename = false
        ),
        OraimoDeviceProfile(
            modelName = "oraimo FreePods Pro+",
            deviceType = 108,
            modelCode = "108D",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.FREEPODS_3C,
            nameKeywords = listOf("freepods pro+", "freepods pro plus", "108d"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsDualDeviceList = false,
            supportsFindEarbuds = false,
            supportsGameMode = true,
            supportsTouchControls = true
        ),
        OraimoDeviceProfile(
            modelName = "oraimo AirBuds 4",
            deviceType = 340,
            modelCode = "340",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.FREEPODS_3C,
            nameKeywords = listOf("airbuds 4"),
            supportsAnc = false,
            supportsDualDevice = false,
            supportsFindEarbuds = false,
            supportsGameMode = true,
            supportsTouchControls = true
        ),
        OraimoDeviceProfile(
            modelName = "oraimo SpaceBuds Neo+",
            deviceType = 3231,
            modelCode = "3231",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.SPACEBUDS_NEO,
            nameKeywords = listOf("spacebuds neo+"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsFindEarbuds = false,
            supportsGameMode = true,
            supportsTouchControls = true
        ),
        OraimoDeviceProfile(
            modelName = "oraimo SpaceBuds Neo",
            deviceType = 323,
            modelCode = "323",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.SPACEBUDS_NEO,
            nameKeywords = listOf("spacebuds neo"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsFindEarbuds = false,
            supportsGameMode = true,
            supportsTouchControls = true
        ),
        OraimoDeviceProfile(
            modelName = "oraimo SpaceBuds Air+",
            deviceType = 3233,
            modelCode = "323_SP",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.SPACEBUDS_NEO,
            nameKeywords = listOf("spacebuds air+"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsFindEarbuds = false,
            supportsGameMode = true,
            supportsRename = true,
            supportsTouchControls = true
        ),
        OraimoDeviceProfile(
            modelName = "oraimo SpaceBuds Fit",
            deviceType = 6311,
            modelCode = "627S",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.SPACEBUDS_2,
            nameKeywords = listOf("spacebuds fit", "627s"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsDualDeviceList = true,
            supportsSpatialAudio = true,
            supportsInEarDetection = true,
            supportsFindEarbuds = true,
            supportsGameMode = true,
            supportsRename = true,
            supportsTouchControls = true
        ),
        OraimoDeviceProfile(
            modelName = "oraimo SpaceBuds 2i",
            deviceType = 620,
            modelCode = "OTW620",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.SPACEBUDS_2,
            nameKeywords = listOf("spacebuds 2i", "otw620"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsDualDeviceList = true,
            supportsSpatialAudio = true,
            supportsInEarDetection = true,
            supportsFindEarbuds = true,
            supportsGameMode = true,
            supportsRename = true,
            supportsBalanceEq = true,
            supportsTouchControls = true
        ),
        OraimoDeviceProfile(
            modelName = "oraimo SpaceBuds 2",
            deviceType = 631,
            modelCode = "631",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.SPACEBUDS_2,
            nameKeywords = listOf("spacebuds 2"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsDualDeviceList = false,
            supportsSpatialAudio = false,
            supportsFindEarbuds = true,
            supportsGameMode = true,
            supportsCaseControls = true,
            supportsRename = true,
            supportsBalanceEq = true,
            supportsTouchControls = true
        ),
        OraimoDeviceProfile(
            modelName = "oraimo SpacePods",
            deviceType = 1059,
            modelCode = "105D",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.SPACEPODS,
            nameKeywords = listOf("spacepods", "105d"),
            supportsAnc = true,
            supportsDualDevice = false,
            supportsDualDeviceList = false,
            supportsFindEarbuds = false,
            supportsGameMode = true,
            supportsTouchControls = true
        ),
        OraimoDeviceProfile(
            modelName = "oraimo SpaceBuds",
            deviceType = 630,
            modelCode = "630",
            formFactor = DeviceFormFactor.TWS_EARBUDS,
            visualType = DeviceVisualType.SPACEBUDS,
            nameKeywords = listOf("spacebuds"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsFindEarbuds = false,
            supportsGameMode = true,
            supportsTouchControls = true,
            eqFamily = EqCurveFamily.SPACEBUDS_630
        ),

        // ── Open-Ear / Clip-On ───────────────────────────────────
        OraimoDeviceProfile(
            modelName = "oraimo OpenSnap N2",
            deviceType = 374,
            modelCode = "OPN374",
            formFactor = DeviceFormFactor.OPEN_EAR,
            visualType = DeviceVisualType.OPENSNAP_N2,
            nameKeywords = listOf("opensnap n2", "opn374", "opn-374"),
            supportsAnc = false,
            supportsDualDevice = true,
            supportsDualDeviceList = false,
            supportsSpatialAudio = true,
            supportsAdaptiveVolume = true,
            supportsFindEarbuds = true,
            supportsGameMode = true,
            supportsTouchControls = true,
            supportsRename = false,
            eqFamily = EqCurveFamily.OPEN_EAR_374
        ),
        OraimoDeviceProfile(
            modelName = "oraimo OpenSnap N3",
            deviceType = 377,
            modelCode = "OPN377N",
            formFactor = DeviceFormFactor.OPEN_EAR,
            visualType = DeviceVisualType.OPENSNAP_CLIP,
            nameKeywords = listOf("opensnap n3", "opn377"),
            supportsAnc = false,
            supportsDualDevice = true,
            supportsDualDeviceList = true,
            supportsSpatialAudio = true,
            supportsAdaptiveVolume = true,
            supportsFindEarbuds = true,
            supportsGameMode = true,
            supportsRename = true,
            supportsLongPress = true,
            supportsTouchControls = true,
            eqFamily = EqCurveFamily.OPEN_EAR_374
        ),
        OraimoDeviceProfile(
            modelName = "oraimo OpenSnap Air",
            deviceType = 371,
            modelCode = "OPN371",
            formFactor = DeviceFormFactor.OPEN_EAR,
            visualType = DeviceVisualType.OPENSNAP_CLIP,
            nameKeywords = listOf("opensnap air", "opensnap hayato", "opn371"),
            supportsAnc = false,
            supportsDualDevice = true,
            supportsDualDeviceList = true,
            supportsSpatialAudio = true,
            supportsAdaptiveVolume = true,
            supportsFindEarbuds = true,
            supportsGameMode = true,
            supportsRename = true,
            supportsTouchControls = true,
            eqFamily = EqCurveFamily.OPEN_EAR_374
        ),
        OraimoDeviceProfile(
            modelName = "oraimo OpenSnap 2",
            deviceType = 671,
            modelCode = "OPN671",
            formFactor = DeviceFormFactor.OPEN_EAR,
            visualType = DeviceVisualType.OPENSNAP_CLIP,
            nameKeywords = listOf("opensnap 2", "opn671"),
            supportsAnc = false,
            supportsDualDevice = true,
            supportsDualDeviceList = true,
            supportsSpatialAudio = true,
            supportsAdaptiveVolume = true,
            supportsFindEarbuds = true,
            supportsGameMode = true,
            supportsRename = true,
            supportsLongPress = true,
            supportsBalanceEq = true,
            supportsTouchControls = true,
            eqFamily = EqCurveFamily.OPEN_EAR_374
        ),

        // ── Over-Ear Headphones & Neckbands ──────────────────────
        OraimoDeviceProfile(
            modelName = "oraimo BoomPop2S",
            deviceType = 6100,
            modelCode = "610S",
            formFactor = DeviceFormFactor.HEADPHONES,
            visualType = DeviceVisualType.HEADPHONES,
            nameKeywords = listOf("boompop2s", "boompop 2s"),
            supportsAnc = false,
            supportsDualDevice = false,
            supportsGameMode = true,
            supportsTouchControls = false,
            supportsFindEarbuds = false,
            eqFamily = EqCurveFamily.BOOMPOP_610
        ),
        OraimoDeviceProfile(
            modelName = "oraimo BoomPop2",
            deviceType = 610,
            modelCode = "610",
            formFactor = DeviceFormFactor.HEADPHONES,
            visualType = DeviceVisualType.HEADPHONES,
            nameKeywords = listOf("boompop2", "boompop 2"),
            supportsAnc = false,
            supportsDualDevice = false,
            supportsGameMode = true,
            supportsTouchControls = false,
            supportsFindEarbuds = false,
            eqFamily = EqCurveFamily.BOOMPOP_610
        ),
        OraimoDeviceProfile(
            modelName = "oraimo BoomPop Air+",
            deviceType = 316,
            modelCode = "316",
            formFactor = DeviceFormFactor.HEADPHONES,
            visualType = DeviceVisualType.HEADPHONES,
            nameKeywords = listOf("boompop air+"),
            supportsAnc = false,
            supportsDualDevice = true,
            supportsDualDeviceList = true,
            supportsGameMode = true,
            supportsRename = true,
            supportsTouchControls = false,
            supportsFindEarbuds = false
        ),
        OraimoDeviceProfile(
            modelName = "oraimo BoomPop Lite",
            deviceType = 317,
            modelCode = "317",
            formFactor = DeviceFormFactor.HEADPHONES,
            visualType = DeviceVisualType.HEADPHONES,
            nameKeywords = listOf("boompop lite"),
            supportsAnc = false,
            supportsDualDevice = true,
            supportsGameMode = true,
            supportsTouchControls = false,
            supportsFindEarbuds = false
        ),
        OraimoDeviceProfile(
            modelName = "oraimo BoomPop Pro",
            deviceType = 917,
            modelCode = "917",
            formFactor = DeviceFormFactor.HEADPHONES,
            visualType = DeviceVisualType.HEADPHONES,
            nameKeywords = listOf("boompop pro"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsGameMode = true,
            supportsTouchControls = false,
            supportsFindEarbuds = false
        ),
        OraimoDeviceProfile(
            modelName = "oraimo Necklace Lite",
            deviceType = 311,
            modelCode = "311",
            formFactor = DeviceFormFactor.NECKBAND,
            visualType = DeviceVisualType.NECKBAND,
            nameKeywords = listOf("necklace lite"),
            supportsAnc = false,
            supportsDualDevice = true,
            supportsGameMode = true,
            supportsTouchControls = false,
            supportsFindEarbuds = false
        ),
        OraimoDeviceProfile(
            modelName = "oraimo Necklace 5",
            deviceType = 611,
            modelCode = "611",
            formFactor = DeviceFormFactor.NECKBAND,
            visualType = DeviceVisualType.NECKBAND,
            nameKeywords = listOf("necklace 5"),
            supportsAnc = true,
            supportsDualDevice = true,
            supportsGameMode = true,
            supportsTouchControls = false,
            supportsFindEarbuds = false,
            eqFamily = EqCurveFamily.SPACEBUDS_630
        ),

        // ── Speakers ─────────────────────────────────────────────
        OraimoDeviceProfile(
            modelName = "oraimo SpaceBox Active",
            deviceType = 680,
            modelCode = "680",
            formFactor = DeviceFormFactor.SPEAKER,
            visualType = DeviceVisualType.SPEAKER,
            nameKeywords = listOf("spacebox active"),
            supportsAnc = false,
            supportsDualDevice = false,
            supportsGameMode = false,
            supportsTouchControls = false,
            supportsFindEarbuds = false
        ),
        OraimoDeviceProfile(
            modelName = "oraimo SpaceBox",
            deviceType = 300,
            modelCode = "300",
            formFactor = DeviceFormFactor.SPEAKER,
            visualType = DeviceVisualType.SPEAKER,
            nameKeywords = listOf("spacebox"),
            supportsAnc = false,
            supportsDualDevice = false,
            supportsGameMode = false,
            supportsTouchControls = false,
            supportsFindEarbuds = false
        )
    )

    /**
     * Conservative fallback for uncataloged compatible audio devices.
     * Extra toggles unlock automatically only when the device reports them.
     */
    val genericJieliProfile = OraimoDeviceProfile(
        modelName = "Wireless Audio",
        deviceType = 0,
        modelCode = "GENERIC",
        formFactor = DeviceFormFactor.TWS_EARBUDS,
        visualType = DeviceVisualType.SPACEBUDS,
        nameKeywords = emptyList(),
        supportsAnc = false,
        supportsDualDevice = false,
        supportsDualDeviceList = false,
        supportsSpatialAudio = false,
        supportsAdaptiveVolume = false,
        supportsGameMode = true,
        supportsTouchControls = true,
        supportsFindEarbuds = false
    )

    fun matchByName(deviceName: String?): OraimoDeviceProfile? {
        if (deviceName.isNullOrBlank()) return null
        val lower = deviceName.lowercase()
        return profiles.firstOrNull { p -> p.nameKeywords.any { kw -> lower.contains(kw) } }
    }

    fun isLikelyJieliSpp(deviceName: String?, uuids: List<String>): Boolean {
        if (matchByName(deviceName) != null) return true
        val lowerUuids = uuids.map { it.lowercase() }
        if (lowerUuids.contains(UUID_JIELI_SPP) || lowerUuids.contains(UUID_ORAIMO_SPP)) return true
        return false
    }

    fun builtInEqPresets(profile: OraimoDeviceProfile): List<EqPreset> {
        val standard: List<Int>
        val bass: List<Int>
        val rock: List<Int>
        val jazz: List<Int>
        val vocal: List<Int>

        when (profile.eqFamily) {
            EqCurveFamily.SPACEBUDS_630 -> {
                standard = listOf(-2, 0, 2, 3, -2, -2, 0, 0, 3, 3)
                bass = listOf(3, 1, 0, -2, -4, -4, -2, 0, 1, 2)
                rock = listOf(0, 8, 8, 3, 0, 0, 0, 0, 2, 2)
                jazz = listOf(0, 0, 0, 3, 3, 3, 0, 2, 3, 3)
                vocal = listOf(-2, 0, 0, 2, 2, 0, 0, 0, 3, 3)
            }
            EqCurveFamily.BOOMPOP_610 -> {
                standard = listOf(-5, -4, 1, 1, 1, 2, 6, 0, 0, 0)
                bass = listOf(2, 3, -1, -3, -3, -4, 6, 0, 0, 0)
                rock = listOf(3, -3, -3, 3, 2, 2, 6, 0, 0, 0)
                jazz = listOf(-8, -2, 1, 1, 3, 2, 6, 0, 0, 0)
                vocal = listOf(-8, 5, 3, 3, -4, -8, 6, 0, 0, 0)
            }
            EqCurveFamily.OPEN_EAR_374 -> {
                standard = listOf(-3, -2, 3, 1, 2, 1, 3, 0, 0, 0)
                bass = listOf(10, 6, 3, -1, -2, -3, 1, 0, 0, 0)
                rock = listOf(3, 2, -3, 3, -1, 3, 2, 0, 0, 0)
                jazz = listOf(-6, -3, -1, 1, 1, 3, 6, 0, 0, 0)
                vocal = listOf(-6, -3, 6, 3, 3, -5, -6, 0, 0, 0)
            }
            EqCurveFamily.DEFAULT -> {
                standard = listOf(-3, -2, 3, 1, 2, 1, 3, 0, 0, 0)
                bass = listOf(3, 3, 3, -2, -3, -4, -4, 0, 0, 0)
                rock = listOf(3, 2, -3, -2, 3, 2, 5, 0, 0, 0)
                jazz = listOf(-6, -3, -2, 1, 1, 3, 6, 0, 0, 0)
                vocal = listOf(-6, -3, 6, 3, 3, -4, -6, 0, 0, 0)
            }
        }

        val list = mutableListOf(
            EqPreset(id = "standard", name = "Standard", modeIndex = 1, bands = standard),
            EqPreset(id = "bass", name = "HavyBass", modeIndex = 2, bands = bass),
            EqPreset(id = "rock", name = "Rock", modeIndex = 3, bands = rock),
            EqPreset(id = "jazz", name = "Jazz", modeIndex = 4, bands = jazz),
            EqPreset(id = "vocal", name = "Vocal", modeIndex = 5, bands = vocal),
            EqPreset(id = "flat", name = "Flat", modeIndex = 0, bands = List(10) { 0 })
        )
        if (profile.supportsBalanceEq) {
            list.add(
                EqPreset(
                    id = "balance",
                    name = "Balance",
                    modeIndex = 8,
                    bands = listOf(-2, 0, -1, 0, 1, 1, 3, 0, 0, 0)
                )
            )
        }
        return list
    }
}
