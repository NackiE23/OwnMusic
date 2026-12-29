package com.nackie.ownmusic

import android.app.Application
import com.nackie.ownmusic.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class OwnMusicApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@OwnMusicApplication)
            modules(appModule)
        }
    }
}
