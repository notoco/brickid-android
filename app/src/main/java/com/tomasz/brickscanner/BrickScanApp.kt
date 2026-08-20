package com.tomasz.brickscanner

import android.app.Application
import com.tomasz.brickscanner.data.AppDatabase
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.network.NetworkModule

class BrickScanApp : Application() {
    lateinit var repository: ScanRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        repository = ScanRepository(db.scanDao(), db.favoriteDao(), NetworkModule.api)
    }
}
