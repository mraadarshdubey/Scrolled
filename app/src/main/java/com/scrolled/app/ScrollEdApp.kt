package com.scrolled.app

import android.app.Application
import com.scrolled.app.data.Prefs

class ScrollEdApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
    }
}
