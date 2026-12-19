package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppRuleRepository
import com.example.data.WardDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BlockStatePersistenceTest {

    private lateinit var context: Context
    private lateinit var database: WardDatabase
    private lateinit var repository: AppRuleRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, WardDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AppRuleRepository(context, database.appRuleDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `independent app block and internet block flags persist cleanly`() = runTest {
        val pkgA = "com.example.distraction.a"
        val pkgB = "com.example.distraction.b"

        repository.setAppBlocked(pkgA, true)
        repository.setInternetBlocked(pkgB, true)

        assertEquals(setOf(pkgA), repository.getAppBlockedPackagesOnce())
        assertEquals(setOf(pkgB), repository.getInternetBlockedPackagesOnce())

        // Enabling internet block on pkgA keeps app block intact
        repository.setInternetBlocked(pkgA, true)
        assertEquals(setOf(pkgA), repository.appBlockedPackages.first())
        assertEquals(setOf(pkgA, pkgB), repository.internetBlockedPackages.first())

        // Clearing both removes row completely from database
        repository.setAppBlocked(pkgA, false)
        repository.setInternetBlocked(pkgA, false)
        val remaining = database.appRuleDao().getAllRulesOnce()
        assertEquals(1, remaining.size)
        assertEquals(pkgB, remaining.first().packageName)
        assertFalse(remaining.first().isAppBlocked)
        assertTrue(remaining.first().isInternetBlocked)
    }

    @Test
    fun `ward cannot block its own package`() = runTest {
        repository.setAppBlocked(context.packageName, true)
        repository.setInternetBlocked(context.packageName, true)

        assertTrue(repository.getAppBlockedPackagesOnce().isEmpty())
        assertTrue(repository.getInternetBlockedPackagesOnce().isEmpty())
    }
}
