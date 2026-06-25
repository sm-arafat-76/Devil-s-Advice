package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stress_tests")
data class StressTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val idea: String,
    val category: String,
    val severity: String,
    val fatalFlaw: String,
    val hiddenRisk1: String,
    val hiddenRisk2: String,
    val hiddenRisk3: String,
    val stressTestQuestion: String,
    val userDefense: String? = null,
    val advocateVerdict: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
