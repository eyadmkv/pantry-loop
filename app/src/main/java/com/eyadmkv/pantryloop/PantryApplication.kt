package com.eyadmkv.pantryloop

import android.app.Application
import com.eyadmkv.pantryloop.data.AppDatabase
import com.eyadmkv.pantryloop.data.CrashLog
import com.eyadmkv.pantryloop.data.InventoryRepository
import com.eyadmkv.pantryloop.data.OpenFoodFactsClient
import com.eyadmkv.pantryloop.data.PreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual dependency container. Small app, no DI framework. */
class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.build(application)
    val repository: InventoryRepository = InventoryRepository(database)
    val prefs: PreferencesStore = PreferencesStore(application)
    val openFoodFacts: OpenFoodFactsClient = OpenFoodFactsClient()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch { repository.ensureSeeded() }
    }
}

class PantryApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Before the container, so a crash while the database is opening is kept too
        // (DEC-051). It only records; it does not change what happens next.
        CrashLog.install(this)
        container = AppContainer(this)
    }
}
