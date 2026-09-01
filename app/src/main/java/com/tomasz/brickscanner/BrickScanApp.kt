package com.tomasz.brickscanner

import android.app.Application
import com.tomasz.brickscanner.data.AppDatabase
import com.tomasz.brickscanner.data.BackupManager
import com.tomasz.brickscanner.data.MinifigCatalogRepository
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.data.SettingsRepository
import com.tomasz.brickscanner.network.NetworkModule

class BrickScanApp : Application() {
    lateinit var repository: ScanRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var backupManager: BackupManager
        private set
    lateinit var minifigCatalogRepository: MinifigCatalogRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        repository = ScanRepository(db.scanDao(), db.favoriteDao(), db.instructionLinkDao(), NetworkModule.api)
        settingsRepository = SettingsRepository(this)
        backupManager = BackupManager(this, db.scanDao(), db.favoriteDao(), db.instructionLinkDao())
        minifigCatalogRepository = MinifigCatalogRepository(this)
    }
}
