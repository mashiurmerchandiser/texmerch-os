package com.texmerch.os

import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.texmerch.os.ui.MainViewModel
import com.texmerch.os.ui.home.Drawer
import com.texmerch.os.ui.home.HomeScreen
import com.texmerch.os.ui.home.Onboarding
import com.texmerch.os.ui.modules.Route
import com.texmerch.os.ui.theme.TexmerchTheme
import com.texmerch.os.widget.Widgets

class MainActivity : ComponentActivity() {
    private val model: MainViewModel by viewModels()

    lateinit var widgetHost: AppWidgetHost
        private set
    private var pendingWidget = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingPage = 0
    private var pendingLabel = ""

    private val bindWidget = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) configureWidget() else dropPendingWidget()
    }
    private val homeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        widgetHost = AppWidgetHost(applicationContext, HOST_ID)
        savedInstanceState?.let {
            pendingWidget = it.getInt("widget", pendingWidget)
            pendingPage = it.getInt("page")
            pendingLabel = it.getString("label", "")
        }
        if (savedInstanceState == null) handle(intent)

        setContent {
            val settings by model.settings.collectAsStateWithLifecycle()
            val s = settings ?: return@setContent
            TexmerchTheme(s) {
                BackHandler { model.back() } // on the home screen, Back does nothing
                when {
                    !s.onboarded -> Surface(Modifier.fillMaxSize()) { Onboarding(model, ::requestDefaultHome) }
                    model.stack.isEmpty() -> HomeScreen(model, s, this)
                    else -> AnimatedContent(model.stack.last(), label = "route") { route ->
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            if (route.startsWith("drawer")) Drawer(model, s, route == "drawer/search")
                            else Route(route, model, s, this@MainActivity)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** Widgets pass "route"; pressing Home while already here returns to the first page. */
    private fun handle(intent: Intent) {
        val route = intent.getStringExtra("route")
        if (route != null) {
            model.goHome()
            model.open(route)
        } else if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            model.goHome()
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { widgetHost.startListening() }
        model.refreshWeather()
    }

    override fun onStop() {
        super.onStop()
        runCatching { widgetHost.stopListening() }
        Widgets.refreshAsync(applicationContext)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("widget", pendingWidget)
        outState.putInt("page", pendingPage)
        outState.putString("label", pendingLabel)
    }

    fun isDefaultHome(): Boolean = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)

    fun requestDefaultHome() {
        val roles = getSystemService(RoleManager::class.java)
        if (roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
            homeRole.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
        } else {
            safeStart(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    fun safeStart(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            model.toast("No app can open this")
        } catch (e: SecurityException) {
            model.toast("Android did not allow opening this")
        }
    }

    // --- Hosting other apps' widgets ---
    fun addWidget(info: AppWidgetProviderInfo, page: Int) {
        pendingWidget = widgetHost.allocateAppWidgetId()
        pendingPage = page
        pendingLabel = info.loadLabel(packageManager)
        val manager = AppWidgetManager.getInstance(this)
        if (manager.bindAppWidgetIdIfAllowed(pendingWidget, info.profile, info.provider, null)) {
            configureWidget()
        } else {
            bindWidget.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidget)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            )
        }
    }

    private fun configureWidget() {
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(pendingWidget) ?: return dropPendingWidget()
        val optional = info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
        if (info.configure != null && !optional) {
            try {
                widgetHost.startAppWidgetConfigureActivityForResult(this, pendingWidget, 0, CONFIGURE, null)
            } catch (e: ActivityNotFoundException) {
                dropPendingWidget()
            } catch (e: SecurityException) {
                dropPendingWidget()
            }
        } else finishWidget()
    }

    @Deprecated("AppWidgetHost configuration still reports through onActivityResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == CONFIGURE) if (resultCode == RESULT_OK) finishWidget() else dropPendingWidget()
    }

    private fun finishWidget() {
        model.addHome(pendingPage, "widget", pendingWidget.toString(), pendingLabel)
        pendingWidget = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun dropPendingWidget() {
        if (pendingWidget != AppWidgetManager.INVALID_APPWIDGET_ID) widgetHost.deleteAppWidgetId(pendingWidget)
        pendingWidget = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private companion object {
        const val HOST_ID = 4210
        const val CONFIGURE = 4211
    }
}
