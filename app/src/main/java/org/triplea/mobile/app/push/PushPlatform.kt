package org.triplea.mobile.app.push

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.triplea.mobile.app.AppSettings

/** This device's FCM token. Null without a Firebase config (no app/google-services.json) or Google services. Blocking. */
object PushPlatform {
    /** For registering: switches auto-init on (off in the manifest, so no token exists before the user plays online). */
    fun token(context: Context): String? {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        return fetch(enable = true)
    }

    /** For logout: the token only when Firebase is up and auto-init is already on; never enables it. */
    fun currentToken(context: Context): String? {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        return fetch(enable = false)
    }

    /**
     * Nobody is logged in any more: deletes the token, so pushes end even if the server never heard of the logout. Returns at
     * once. Without a network auto-init stays on, which tells the next app start to try again.
     */
    fun forget(context: Context) {
        if (FirebaseApp.getApps(context).isEmpty()) return
        thread(name = "push-forget", isDaemon = true) {
            synchronized(this) {
                val messaging = FirebaseMessaging.getInstance()
                // logged in again meanwhile: the token belongs to the new login
                if (!messaging.isAutoInitEnabled || AppSettings.tokens.tokens != null) return@synchronized
                runCatching { Tasks.await(messaging.deleteToken(), 10, TimeUnit.SECONDS) }.onSuccess { messaging.isAutoInitEnabled = false }
            }
        }
    }

    @Synchronized
    private fun fetch(enable: Boolean): String? = runCatching {
        val messaging = FirebaseMessaging.getInstance()
        if (enable) messaging.isAutoInitEnabled = true else if (!messaging.isAutoInitEnabled) return null
        Tasks.await(messaging.token, 10, TimeUnit.SECONDS)
    }.getOrNull()
}
