package com.artem.wikiapp

import android.app.Application
import com.artem.wikiapp.platform.AndroidStoreContext

class WikiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidStoreContext.install(this)
    }
}
