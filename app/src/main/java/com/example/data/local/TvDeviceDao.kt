package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TvDeviceDao {
    @Query("SELECT * FROM tv_devices ORDER BY lastConnectedAt DESC")
    fun observeAllDevices(): Flow<List<TvDeviceEntity>>

    @Query("SELECT * FROM tv_devices WHERE id = :id LIMIT 1")
    suspend fun getDeviceById(id: Long): TvDeviceEntity?

    @Query("SELECT * FROM tv_devices WHERE ipAddress = :ip AND brandName = :brandName LIMIT 1")
    suspend fun findByIpAndBrand(ip: String, brandName: String): TvDeviceEntity?

    @Query("SELECT * FROM tv_devices WHERE bluetoothAddress = :btAddress AND brandName = :brandName LIMIT 1")
    suspend fun findByBluetoothAddress(btAddress: String, brandName: String): TvDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: TvDeviceEntity): Long

    @Update
    suspend fun updateDevice(device: TvDeviceEntity)

    @Query("UPDATE tv_devices SET pairingToken = :token WHERE id = :id")
    suspend fun updatePairingToken(id: Long, token: String)

    @Query("UPDATE tv_devices SET lastConnectedAt = :timestamp WHERE id = :id")
    suspend fun touchLastConnected(id: Long, timestamp: Long)

    @Query("DELETE FROM tv_devices WHERE id = :id")
    suspend fun deleteDeviceById(id: Long)

    @Query("SELECT * FROM favorite_channels ORDER BY createdAt DESC")
    fun observeFavoriteChannels(): Flow<List<FavoriteChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteChannel(channel: FavoriteChannelEntity): Long

    @Query("DELETE FROM favorite_channels WHERE id = :id")
    suspend fun deleteFavoriteChannel(id: Long)
}
