package com.example.data

import androidx.room.withTransaction
import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.parkPinPrefs: DataStore<Preferences> by preferencesDataStore(name = "parkpin_prefs")

data class UserSettings(
    val displayMode: DisplayMode = DisplayMode.SUNLIGHT,
    val forceOfflineMap: Boolean = false,
    val glovedHandMode: Boolean = false,
    val guardPatrolMode: Boolean = false,
    val lastRetrievalSeconds: Int? = null,
    val guestLoggedIn: Boolean = false,
    val guestDisplayName: String = "Guest Rider",
    val guestVehicleName: String = "Honda Activa 6G",
    val guestCampusRole: String = "STUDENT",
    val activeCloudSpotId: String? = null
)

class ParkPinRepository(
    private val context: Context,
    private val database: ParkPinDatabase
) {
    private object PrefKeys {
        val DISPLAY_MODE = stringPreferencesKey("display_mode")
        val FORCE_OFFLINE_MAP = booleanPreferencesKey("force_offline_map")
        val GLOVED_HAND_MODE = booleanPreferencesKey("gloved_hand_mode")
        val GUARD_PATROL_MODE = booleanPreferencesKey("guard_patrol_mode")
        val LAST_RETRIEVAL_SECONDS = intPreferencesKey("last_retrieval_seconds")
        val GUEST_LOGGED_IN = booleanPreferencesKey("guest_logged_in")
        val GUEST_DISPLAY_NAME = stringPreferencesKey("guest_display_name")
        val GUEST_VEHICLE_NAME = stringPreferencesKey("guest_vehicle_name")
        val GUEST_CAMPUS_ROLE = stringPreferencesKey("guest_campus_role")
        val ACTIVE_CLOUD_SPOT_ID = stringPreferencesKey("active_cloud_spot_id")
    }

    val lotsFlow: Flow<List<ParkingLotEntity>> = database.parkingLotDao().observeLots()
    val activeSpotFlow: Flow<ActiveSpotEntity?> = database.activeSpotDao().observeActiveSpot()
    val alertsFlow: Flow<List<GuardAlertEntity>> = database.guardAlertDao().observeAlerts()

    val settingsFlow: Flow<UserSettings> = context.parkPinPrefs.data.map { prefs ->
        val modeName = prefs[PrefKeys.DISPLAY_MODE] ?: DisplayMode.SUNLIGHT.name
        UserSettings(
            displayMode = runCatching { DisplayMode.valueOf(modeName) }.getOrDefault(DisplayMode.SUNLIGHT),
            forceOfflineMap = prefs[PrefKeys.FORCE_OFFLINE_MAP] ?: false,
            glovedHandMode = prefs[PrefKeys.GLOVED_HAND_MODE] ?: false,
            guardPatrolMode = prefs[PrefKeys.GUARD_PATROL_MODE] ?: false,
            lastRetrievalSeconds = prefs[PrefKeys.LAST_RETRIEVAL_SECONDS],
            guestLoggedIn = prefs[PrefKeys.GUEST_LOGGED_IN] ?: false,
            guestDisplayName = prefs[PrefKeys.GUEST_DISPLAY_NAME] ?: "Guest Rider",
            guestVehicleName = prefs[PrefKeys.GUEST_VEHICLE_NAME] ?: "Honda Activa 6G",
            guestCampusRole = prefs[PrefKeys.GUEST_CAMPUS_ROLE] ?: "STUDENT",
            activeCloudSpotId = prefs[PrefKeys.ACTIVE_CLOUD_SPOT_ID]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun ensureLotsSeeded() {
        if (database.parkingLotDao().getLotCount() == 0) {
            database.parkingLotDao().insertAll(LpuCampusData.defaultLots)
        }
    }

    private suspend fun adjustBays(id: String, delta: Int) {
        val dao = database.parkingLotDao()
        val lot = dao.findLot(id) ?: return
        val count = (lot.openBays + delta).coerceIn(0, lot.totalBays)
        val status = when {
            count == 0 -> LotStatus.FULL
            count * 4 < lot.totalBays -> LotStatus.FILLING
            else -> LotStatus.OPEN
        }
        dao.updateLotFullness(id, count, status.name, System.currentTimeMillis())
    }

    suspend fun saveSpot(spot: ActiveSpotEntity) {
        val previous = database.withTransaction {
            val dao = database.activeSpotDao()
            val old = dao.getActiveSpotOnce()
            if (old?.lotId != spot.lotId) {
                val destination = requireNotNull(database.parkingLotDao().findLot(spot.lotId))
                require(destination.openBays > 0)
                old?.let { adjustBays(it.lotId, 1) }
                adjustBays(spot.lotId, -1)
            }
            dao.saveSpot(spot)
            old
        }
        previous?.photoUri?.takeIf { it != spot.photoUri }?.let { deletePrivatePhotoIfOwned(it) }
        setActiveCloudSpotId(null)
    }

    suspend fun clearActiveSpot(expected: ActiveSpotEntity, retrievalSeconds: Int?): Boolean {
        val cleared = database.withTransaction {
            val dao = database.activeSpotDao()
            if (dao.getActiveSpotOnce() != expected) return@withTransaction false
            dao.clearSpot()
            adjustBays(expected.lotId, 1)
            true
        }
        if (!cleared) return false
        expected.photoUri?.let { deletePrivatePhotoIfOwned(it) }
        context.parkPinPrefs.edit {
            if (retrievalSeconds != null) {
                it[PrefKeys.LAST_RETRIEVAL_SECONDS] = retrievalSeconds
            }
            it.remove(PrefKeys.ACTIVE_CLOUD_SPOT_ID)
        }
        return true
    }

    suspend fun setActiveCloudSpotId(spotId: String?) {
        context.parkPinPrefs.edit {
            if (spotId.isNullOrBlank()) {
                it.remove(PrefKeys.ACTIVE_CLOUD_SPOT_ID)
            } else {
                it[PrefKeys.ACTIVE_CLOUD_SPOT_ID] = spotId
            }
        }
    }

    suspend fun setGuestSession(loggedIn: Boolean, displayName: String? = null, vehicleName: String? = null) {
        context.parkPinPrefs.edit {
            it[PrefKeys.GUEST_LOGGED_IN] = loggedIn
            if (!displayName.isNullOrBlank()) {
                it[PrefKeys.GUEST_DISPLAY_NAME] = displayName.trim().take(60)
            }
            if (!vehicleName.isNullOrBlank()) {
                it[PrefKeys.GUEST_VEHICLE_NAME] = vehicleName.trim().take(60)
            }
        }
    }

    suspend fun updateGuestVehicleAndRole(vehicleName: String, campusRole: String) {
        context.parkPinPrefs.edit {
            it[PrefKeys.GUEST_VEHICLE_NAME] = vehicleName.trim().take(60)
            it[PrefKeys.GUEST_CAMPUS_ROLE] = if (campusRole == "STAFF") "STAFF" else "STUDENT"
        }
    }

    suspend fun updateLotFullness(lotId: String, openBays: Int, status: LotStatus) {
        database.parkingLotDao().updateLotFullness(
            lotId = lotId,
            openBays = openBays.coerceAtLeast(0),
            status = status.name,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun createGuardAlert(alert: GuardAlertEntity): Long {
        return database.guardAlertDao().insertAlert(alert)
    }

    suspend fun updateGuardAlertStage(alertId: Int, stage: AlertStage, etaMinutes: Int) {
        database.guardAlertDao().updateAlertStage(alertId, stage.name, etaMinutes)
    }

    suspend fun dismissGuardAlert(alert: GuardAlertEntity) {
        database.guardAlertDao().deleteAlert(alert.id)
        alert.photoUri?.let { deletePrivatePhotoIfOwned(it) }
    }

    suspend fun setDisplayMode(mode: DisplayMode) {
        context.parkPinPrefs.edit { it[PrefKeys.DISPLAY_MODE] = mode.name }
    }

    suspend fun setForceOfflineMap(enabled: Boolean) {
        context.parkPinPrefs.edit { it[PrefKeys.FORCE_OFFLINE_MAP] = enabled }
    }

    suspend fun setGlovedHandMode(enabled: Boolean) {
        context.parkPinPrefs.edit { it[PrefKeys.GLOVED_HAND_MODE] = enabled }
    }

    suspend fun setGuardPatrolMode(enabled: Boolean) {
        context.parkPinPrefs.edit { it[PrefKeys.GUARD_PATROL_MODE] = enabled }
    }

    private suspend fun deletePrivatePhotoIfOwned(uriString: String) = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            val root = File(context.filesDir, "parking_photos").canonicalFile
            val name = uri.lastPathSegment ?: return@runCatching
            val file = File(root, name).canonicalFile
            if (file.parentFile != root || !file.isFile) return@runCatching
            val owned = when (uri.scheme) {
                "file" -> uri.path == file.path
                "content" -> uri.authority == "${context.packageName}.fileprovider"
                else -> false
            }
            if (owned) file.delete()
        }
    }
}
