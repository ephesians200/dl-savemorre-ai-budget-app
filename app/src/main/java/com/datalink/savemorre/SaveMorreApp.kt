package com.datalink.savemorre

import android.app.Application
import com.datalink.savemorre.notifications.NotificationHelper

class SaveMorreApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Supabase client is initialized lazily via the SupabaseClient singleton
        // No extra setup needed here — the client initializes on first use

        // Notification channels must exist before any notification is ever posted
        // on API 26+ devices; this is a no-op (safe) on older Android versions.
        NotificationHelper.createNotificationChannels(this)
    }
}
