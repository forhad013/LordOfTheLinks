package com.greenrobotdev.lordofthelinks.android

import com.greenrobotdev.lordofthelinks.design.debug.DebugLog
import android.content.pm.ApplicationInfo
import android.app.Application
import android.util.Log
import com.greenrobotdev.lordofthelinks.ai.GemmaCategorySuggester
import com.greenrobotdev.lordofthelinks.ai.LocalAiModelManager
import com.greenrobotdev.lordofthelinks.ai.modelFile
import com.greenrobotdev.lordofthelinks.model.ai.AiModelManager
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.bookmarks.domain.reminder.ReminderManager
import com.greenrobotdev.lordofthelinks.bookmarks.domain.reminder.ReminderSync
import com.greenrobotdev.lordofthelinks.bookmarks.domain.reminder.WorkManagerReminderManager
import com.greenrobotdev.lordofthelinks.database.di.databaseModule
import com.greenrobotdev.lordofthelinks.di.appModule
import com.greenrobotdev.lordofthelinks.notification.AndroidNotificationManager
import com.greenrobotdev.lordofthelinks.notification.NotificationManager
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import com.greenrobotdev.lordofthelinks.bookmarks.domain.ImageImporter
import com.greenrobotdev.lordofthelinks.bookmarks.platform.AndroidImageImporter
import org.koin.core.context.startKoin
import org.koin.dsl.module

class Application : Application() {

    // Lives as long as the process; a failing reminder sync is logged, never crashes the app
    private val appScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default +
            CoroutineExceptionHandler { _, e -> Log.e("ReminderSync", "Reminder sync stopped", e) },
    )

    override fun onCreate() {
        super.onCreate()
        // LoL/ logcat lines only in debuggable (debug) builds
        DebugLog.enabled = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

        val koin = startKoin {
            androidContext(this@Application)
            modules(
                appModule,        // App services (HTTP client, metadata fetch service)
                databaseModule,   // Data repositories (common)
                reminderModule,   // Reminder scheduling and notifications (Android)
                aiModule,         // On-device category suggestions (Android)
            )
        }.koin

        // Keeps WorkManager in step with saved reminders while the process runs
        appScope.launch { koin.get<ReminderSync>().run() }
    }

}

private val reminderModule = module {
    single<NotificationManager> { AndroidNotificationManager(androidContext()) }
    single<ReminderManager> { WorkManagerReminderManager(androidContext()) }
    single { ReminderSync(get(), get()) }
    single<ImageImporter> { AndroidImageImporter(androidContext()) }
}

private val aiModule = module {
    single<AiModelManager> { LocalAiModelManager(modelFile(androidContext())) }
    single<CategorySuggester> { GemmaCategorySuggester(modelFile(androidContext()), androidContext().cacheDir) }
}
