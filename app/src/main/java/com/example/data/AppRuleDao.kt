package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppRuleDao {
    @Query("SELECT * FROM app_rules")
    fun observeAllRules(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules")
    suspend fun getAllRulesOnce(): List<AppRuleEntity>

    @Query("SELECT packageName FROM app_rules WHERE isAppBlocked = 1")
    fun observeAppBlockedPackages(): Flow<List<String>>

    @Query("SELECT packageName FROM app_rules WHERE isInternetBlocked = 1")
    fun observeInternetBlockedPackages(): Flow<List<String>>

    @Query("SELECT packageName FROM app_rules WHERE isInternetBlocked = 1")
    suspend fun getInternetBlockedPackagesOnce(): List<String>

    @Query("SELECT packageName FROM app_rules WHERE isAppBlocked = 1")
    suspend fun getAppBlockedPackagesOnce(): List<String>

    @Query("SELECT * FROM app_rules WHERE packageName = :packageName LIMIT 1")
    suspend fun getRule(packageName: String): AppRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: AppRuleEntity)

    @Query("DELETE FROM app_rules WHERE packageName = :packageName")
    suspend fun delete(packageName: String)
}
