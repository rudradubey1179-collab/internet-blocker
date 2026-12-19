package com.example

import android.app.Application
import com.example.data.AppRuleRepository
import com.example.data.WardDatabase
import com.example.protection.ProtectionManager
import com.example.security.EncryptedPinStore
import com.example.security.PinManager
import com.example.security.UnlockSessionManager

class WardApplication : Application() {

    lateinit var database: WardDatabase
        private set

    lateinit var repository: AppRuleRepository
        private set

    lateinit var pinManager: PinManager
        private set

    lateinit var unlockSessionManager: UnlockSessionManager
        private set

    lateinit var protectionManager: ProtectionManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = WardDatabase.getInstance(this)
        repository = AppRuleRepository(this, database.appRuleDao())
        pinManager = PinManager(EncryptedPinStore(this))
        unlockSessionManager = UnlockSessionManager()
        protectionManager = ProtectionManager(this)
    }
}
