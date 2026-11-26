package com.example.data

enum class AppTab(val label: String) {
    PARK("Park"),
    FIND("Find"),
    LOTS("Lots"),
    ACCOUNT("Account")
}

enum class AuthSessionMode {
    SIGNED_OUT,
    GUEST,
    GOOGLE,
    PHONE;

    val isCloudAuthenticated: Boolean
        get() = this == GOOGLE || this == PHONE
}

enum class DisplayMode(val label: String) {
    SUNLIGHT("Sunlight"),
    DUSK("Dusk"),
    SYSTEM("System")
}

enum class LotStatus(val label: String) {
    OPEN("OPEN"),
    FILLING("FILLING"),
    FULL("FULL")
}

enum class AlertIssueType(val label: String, val subtitle: String) {
    BOXED_IN("Boxed-in Exit", "Another bike is blocking my scooter"),
    SHIFTED("Bike Shifted", "Guard moved vehicle to overflow lane"),
    POOR_LIGHTING("Dark Row / Safety", "Request escort or row light check"),
    LOCK_ISSUE("Lock / Helmet Help", "Need assistance at the parking bay")
}

enum class AlertStage(val label: String) {
    SENT_TO_GUARD("Sent to Gate Guard"),
    GUARD_ON_WAY("Guard on the way (2 min)"),
    RESOLVED("Resolved")
}

data class GateRule(
    val title: String,
    val detail: String,
    val badge: String
)

data class GuardContact(
    val id: String,
    val postName: String,
    val lotName: String,
    val phoneNumber: String,
    val hours: String
)

object LpuCampusData {
    // Lovely Professional University (Phagwara, Punjab) center coordinates
    const val CAMPUS_CENTER_LAT = 31.2558
    const val CAMPUS_CENTER_LNG = 75.7055

    val quickLandmarkChips = listOf(
        "Near blue pillar",
        "Opposite water cooler",
        "Near gate",
        "Under shade",
        "Near CCTV pole",
        "End of row"
    )

    val defaultLots: List<ParkingLotEntity> = listOf(
        ParkingLotEntity(
            id = "lot_main_gate",
            name = "Main Gate Lot",
            shortName = "Main Gate",
            subtitle = "Near NH-44 Entrance · Covered Bays",
            latitude = 31.25545,
            longitude = 75.70240,
            mapX = 0.20f,
            mapY = 0.62f,
            totalBays = 120,
            openBays = 0,
            status = LotStatus.FULL.name,
            zonesCsv = "A1,A2,A3,A4",
            walkMinutes = 4,
            lightingNote = "Well-lit entrance · Covered interior",
            staffFriendly = false,
            updatedAtMillis = System.currentTimeMillis() - 120_000L
        ),
        ParkingLotEntity(
            id = "lot_block_34",
            name = "Block 32–34 Lot",
            shortName = "Block 34",
            subtitle = "Engineering Spine · Painted Pillars B1–B4",
            latitude = 31.25685,
            longitude = 75.70555,
            mapX = 0.56f,
            mapY = 0.34f,
            totalBays = 95,
            openBays = 18,
            status = LotStatus.FILLING.name,
            zonesCsv = "B1,B2,B3,B4",
            walkMinutes = 2,
            lightingNote = "Floodlights till 9:30 PM",
            staffFriendly = true,
            updatedAtMillis = System.currentTimeMillis() - 90_000L
        ),
        ParkingLotEntity(
            id = "lot_uni_mall",
            name = "Uni-Mall Lot",
            shortName = "Uni-Mall",
            subtitle = "Wide Approach Road · High Capacity",
            latitude = 31.25455,
            longitude = 75.70690,
            mapX = 0.72f,
            mapY = 0.68f,
            totalBays = 150,
            openBays = 42,
            status = LotStatus.OPEN.name,
            zonesCsv = "C1,C2,C3,C4",
            walkMinutes = 3,
            lightingNote = "Bright plaza lights · CCTV covered",
            staffFriendly = true,
            updatedAtMillis = System.currentTimeMillis() - 60_000L
        ),
        ParkingLotEntity(
            id = "lot_block_55",
            name = "Block 55–57 Staff & Student Lot",
            shortName = "Block 55",
            subtitle = "Uncrowded Staff-Friendly Bays · D1–D3",
            latitude = 31.25810,
            longitude = 75.70795,
            mapX = 0.80f,
            mapY = 0.24f,
            totalBays = 80,
            openBays = 24,
            status = LotStatus.OPEN.name,
            zonesCsv = "D1,D2,D3",
            walkMinutes = 5,
            lightingNote = "Dedicated staff lane · Well-lit",
            staffFriendly = true,
            updatedAtMillis = System.currentTimeMillis() - 180_000L
        ),
        ParkingLotEntity(
            id = "lot_bh1_overflow",
            name = "BH-1 Hostel Overflow Lot",
            shortName = "BH-1 Lot",
            subtitle = "South Spine · Late-Morning Overflow",
            latitude = 31.25350,
            longitude = 75.70430,
            mapX = 0.42f,
            mapY = 0.78f,
            totalBays = 65,
            openBays = 9,
            status = LotStatus.FILLING.name,
            zonesCsv = "E1,E2,E3",
            walkMinutes = 6,
            lightingNote = "Outer rows dim after 6 PM",
            staffFriendly = false,
            updatedAtMillis = System.currentTimeMillis() - 240_000L
        )
    )

    val gateRules: List<GateRule> = listOf(
        GateRule(
            title = "Campus Gate Timings",
            detail = "Two-wheeler entry open 6:00 AM – 10:00 PM. Main Gate fills fast between 8:40 AM and 9:15 AM — check Block 34 or Uni-Mall first.",
            badge = "6 AM – 10 PM"
        ),
        GateRule(
            title = "Painted Pillar Zones & Pole QR",
            detail = "Every bay lane is marked with high-contrast zone codes (A1–E3). Scan the pole QR sticker or tap your zone before walking to class.",
            badge = "Zones A1–E3"
        ),
        GateRule(
            title = "No Double-Parking / Overflow Shifting",
            detail = "Vehicles blocking exit lanes may be shifted by patrol guards to the nearest overflow lane. Use Boxed-in Alert for 2-min guard help.",
            badge = "Guard Patrol"
        ),
        GateRule(
            title = "Helmet & Auto-Expiry Privacy",
            detail = "Carry your LPU ID & helmet lock. ParkPin stores landmark photos offline only and deletes them automatically when you tap Found My Bike.",
            badge = "Offline Safe"
        )
    )

    val guardContacts: List<GuardContact> = listOf(
        GuardContact(
            id = "guard_block34",
            postName = "Block 32–34 Parking Guard Desk",
            lotName = "Block 32–34 Lot",
            phoneNumber = "+911824404404",
            hours = "7:00 AM – 9:30 PM"
        ),
        GuardContact(
            id = "guard_main_gate",
            postName = "Main Gate Security Post",
            lotName = "Main Gate Lot",
            phoneNumber = "+911824517000",
            hours = "24 × 7 Control"
        ),
        GuardContact(
            id = "guard_unimall",
            postName = "Uni-Mall Parking Patrol",
            lotName = "Uni-Mall Lot",
            phoneNumber = "+911824404411",
            hours = "7:30 AM – 9:00 PM"
        )
    )

    fun parsePoleQr(rawValue: String, lots: List<ParkingLotEntity>): Pair<ParkingLotEntity, String>? {
        val cleaned = rawValue.trim().uppercase()
        if (cleaned.isEmpty()) return null

        // Look for explicit zone codes like A1..E4 anywhere in QR text
        val zoneRegex = Regex("""\b([A-E][1-4])\b""")
        val matchedZone = zoneRegex.find(cleaned)?.groupValues?.get(1)
        if (matchedZone != null) {
            val matchedLot = lots.firstOrNull { lot ->
                lot.zonesList().any { it.equals(matchedZone, ignoreCase = true) }
            }
            if (matchedLot != null) return matchedLot to matchedZone
        }

        // Otherwise match by lot name keywords
        val lotByName = when {
            cleaned.contains("MAIN") -> lots.firstOrNull { it.id == "lot_main_gate" }
            cleaned.contains("34") || cleaned.contains("32") -> lots.firstOrNull { it.id == "lot_block_34" }
            cleaned.contains("UNI") || cleaned.contains("MALL") -> lots.firstOrNull { it.id == "lot_uni_mall" }
            cleaned.contains("55") || cleaned.contains("57") -> lots.firstOrNull { it.id == "lot_block_55" }
            cleaned.contains("BH") || cleaned.contains("HOSTEL") -> lots.firstOrNull { it.id == "lot_bh1_overflow" }
            else -> null
        }
        if (lotByName != null) {
            return lotByName to (matchedZone ?: lotByName.zonesList().firstOrNull() ?: "B1")
        }
        return null
    }
}
