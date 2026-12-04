package com.aracmuzik

import android.app.Application
import com.opentune.data.Core
import com.opentune.data.MusicRepository

class AracApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.opentune.data.CrashLog.install(this)
        Core.init(this, phone = false)
        com.opentune.i18n.Tr.use(this, "")
        MusicRepository.init(this)
    }
}
