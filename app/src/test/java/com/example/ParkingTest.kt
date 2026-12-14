package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ParkingTest {
    @Test fun expiredOrResendingCodesCannotBeSubmitted() {
        val ready = com.example.auth.PhoneAuthUiState(otpCode = "123456", verificationId = "example")
        assertTrue(ready.canVerifyOtp)
        assertFalse(ready.copy(isSessionExpired = true).canVerifyOtp)
        assertFalse(ready.copy(isResendingOtp = true).canVerifyOtp)
    }

    private val lots = LpuCampusData.defaultLots

    @Test fun validatePoleLabels() {
        assertEquals("lot_block_34", LpuCampusData.parsePoleQr(" parkpin:b3 ", lots)?.first?.id)
        for (label in listOf("D4", "A1 B3", "https://example.com/B3", "123456", "")) {
            assertNull(LpuCampusData.parsePoleQr(label, lots))
        }
    }

    @Test fun parkingLifecycle() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ParkPinDatabase::class.java).build()
        try {
            val repo = ParkPinRepository(context, db)
            val dao = db.parkingLotDao()
            dao.insertAll(lots)
            val a = lots[1]
            val b = lots[2]
            fun spot(lot: ParkingLotEntity) = ActiveSpotEntity(
                1, lot.id, lot.shortName, lot.zonesList().first(), "", "", null,
                lot.latitude, lot.longitude, lot.mapX, lot.mapY, 123L
            )
            repo.saveSpot(spot(a))
            repo.saveSpot(spot(a))
            assertEquals(a.openBays - 1, requireNotNull(dao.findLot(a.id)).openBays)
            assertTrue(runCatching { repo.saveSpot(spot(lots.first())) }.isFailure)
            assertEquals(spot(a), db.activeSpotDao().getActiveSpotOnce())
            repo.saveSpot(spot(b))
            assertEquals(a.openBays, requireNotNull(dao.findLot(a.id)).openBays)
            assertFalse(repo.clearActiveSpot(spot(a), null))
            assertTrue(repo.clearActiveSpot(spot(b), null))
            assertFalse(repo.clearActiveSpot(spot(b), null))
            assertEquals(b.openBays, requireNotNull(dao.findLot(b.id)).openBays)
        } finally {
            db.close()
        }
    }
}
