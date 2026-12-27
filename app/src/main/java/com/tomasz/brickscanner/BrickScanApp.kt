package com.tomasz.brickscanner

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.tomasz.brickscanner.data.AppDatabase
import com.tomasz.brickscanner.data.BackupManager
import com.tomasz.brickscanner.data.CollectionRepository
import com.tomasz.brickscanner.data.MinifigCatalogRepository
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.data.SettingsRepository
import com.tomasz.brickscanner.data.UpdatesRepository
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
    lateinit var collectionRepository: CollectionRepository
        private set
    lateinit var updatesRepository: UpdatesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        repository = ScanRepository(db.scanDao(), db.favoriteDao(), db.instructionLinkDao(), NetworkModule.api)
        settingsRepository = SettingsRepository(this)
        collectionRepository = CollectionRepository(this)
        backupManager = BackupManager(
            this,
            db.scanDao(),
            db.favoriteDao(),
            db.instructionLinkDao(),
            db,
            collectionRepository,
            settingsRepository
        )
        minifigCatalogRepository = MinifigCatalogRepository(this)
        updatesRepository = UpdatesRepository(this)

        // Applied here (process start, before any Activity/Compose content is
        // built) rather than in MainActivity so the very first frame is
        // already in the right language instead of flashing the system
        // default and then recreating. A one-time blocking DataStore read
        // is an acceptable cost at cold start; runtime changes from Settings
        // go through AppCompatDelegate directly + an Activity recreate.
        applyLanguagePreference(settingsRepository.readLanguageBlocking())
    }

    private fun applyLanguagePreference(languageTag: String) {
        val locales = if (languageTag == "system") {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(languageTag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
