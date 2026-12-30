package com.example.drivenext.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    // Новые избранные сверху.
    @Query("SELECT * FROM favorites WHERE userId = :userId ORDER BY addedAt DESC")
    fun observeAll(userId: String): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE userId = :userId AND carId = :carId)")
    fun observeExists(userId: String, carId: Long): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE userId = :userId AND carId = :carId)")
    suspend fun exists(userId: String, carId: Long): Boolean

    @Query("UPDATE favorites SET coverPhotoPath = :path WHERE userId = :userId AND carId = :carId AND coverPhotoPath = ''")
    suspend fun restoreCover(userId: String, carId: Long, path: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE userId = :userId AND carId = :carId")
    suspend fun delete(userId: String, carId: Long)
}
