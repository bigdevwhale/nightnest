package app.nightnest

import android.app.Application
import android.content.Context
import app.nightnest.data.Store
import app.nightnest.domain.Lang
import app.nightnest.work.Remind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var store: Store
        private set

    override fun onCreate() {
        super.onCreate()
        Lang.ru = resources.configuration.locales[0].language == "ru"
        store = Store(this, scope)
        if (!BuildConfig.DEMO) Remind.schedule(this, store.now())
    }
}

val Context.app: App get() = applicationContext as App
val Context.store: Store get() = app.store
