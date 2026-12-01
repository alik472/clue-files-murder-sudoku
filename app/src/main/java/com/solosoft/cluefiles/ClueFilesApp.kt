package com.solosoft.cluefiles

import android.app.Application
import com.solosoft.cluefiles.core.billing.BillingManager
import com.solosoft.cluefiles.core.storage.ProgressStore

class ClueFilesApp : Application() {
    lateinit var store: ProgressStore
        private set
    lateinit var billing: BillingManager
        private set

    override fun onCreate() {
        super.onCreate()
        store = ProgressStore(this)
        billing = BillingManager(
            context = this,
            apiKey = BuildConfig.REVENUECAT_GOOGLE_API_KEY,
            debug = BuildConfig.DEBUG,
            cachedEntitlements = store.cachedEntitlements(),
            onEntitlementsChanged = { store.cacheEntitlements(it) },
        )
        billing.start()
    }

    companion object {
        const val PRIVACY_URL = "https://alik472.github.io/clue-files-murder-sudoku/privacy.html"
    }
}
