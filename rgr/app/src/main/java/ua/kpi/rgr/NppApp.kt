package ua.kpi.rgr

import android.app.Application
import ua.kpi.rgr.di.AppContainer

/** Клас застосунку: створює контейнер залежностей один раз на весь процес. */
class NppApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer.android(this)
    }
}
