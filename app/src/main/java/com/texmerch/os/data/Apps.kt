package com.texmerch.os.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.widget.Toast
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** [key] is "userSerial|component", stable across restarts and work profiles. */
data class AppEntry(val key: String, val label: String, val component: ComponentName, val user: UserHandle, val icon: Drawable)

class AppRepository(private val context: Context) {
    private val launcher = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)

    fun load(): List<AppEntry> = launcher.profiles.flatMap { user ->
        val serial = users.getSerialNumberForUser(user)
        launcher.getActivityList(null, user)
            .filter { it.componentName.packageName != context.packageName }
            .map {
                AppEntry("$serial|${it.componentName.flattenToString()}", it.label.toString(), it.componentName, user, it.getBadgedIcon(0))
            }
    }.sortedBy { it.label.lowercase() }

    /** Emits whenever an app is installed, removed, updated or becomes unavailable. */
    fun changes(): Flow<Unit> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(p: String, u: UserHandle) { trySend(Unit) }
            override fun onPackageRemoved(p: String, u: UserHandle) { trySend(Unit) }
            override fun onPackageChanged(p: String, u: UserHandle) { trySend(Unit) }
            override fun onPackagesAvailable(p: Array<out String>, u: UserHandle, r: Boolean) { trySend(Unit) }
            override fun onPackagesUnavailable(p: Array<out String>, u: UserHandle, r: Boolean) { trySend(Unit) }
        }
        launcher.registerCallback(callback, Handler(Looper.getMainLooper()))
        trySend(Unit)
        awaitClose { launcher.unregisterCallback(callback) }
    }

    fun launch(app: AppEntry) = guard { launcher.startMainActivity(app.component, app.user, null, null) }

    fun showInfo(app: AppEntry) = guard { launcher.startAppDetailsActivity(app.component, app.user, null, null) }

    private fun guard(block: () -> Unit) {
        try {
            block()
        } catch (e: ActivityNotFoundException) {
            missing()
        } catch (e: SecurityException) {
            missing()
        }
    }

    private fun missing() = Toast.makeText(context, "This app is no longer available", Toast.LENGTH_SHORT).show()
}
