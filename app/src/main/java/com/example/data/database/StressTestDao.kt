package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StressTestDao {
    @Query("SELECT * FROM stress_tests ORDER BY timestamp DESC")
    fun getAllStressTests(): Flow<List<StressTestEntity>>

    @Query("SELECT * FROM stress_tests WHERE id = :id LIMIT 1")
    fun getStressTestById(id: Int): Flow<StressTestEntity?>

    @Query("SELECT * FROM stress_tests WHERE id = :id LIMIT 1")
    suspend fun getStressTestByIdSuspend(id: Int): StressTestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStressTest(test: StressTestEntity): Long

    @Update
    suspend fun updateStressTest(test: StressTestEntity)

    @Query("DELETE FROM stress_tests WHERE id = :id")
    suspend fun deleteStressTestById(id: Int)
}
