package com.texmerch.os

import android.app.Application
import com.texmerch.os.data.AppDatabase
import com.texmerch.os.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TexmerchApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Keep placed widgets in step with the database.
        scope.launch {
            AppDatabase.get(this@TexmerchApp).records().observe().collectLatest { Widgets.refresh(this@TexmerchApp) }
        }
    }
}
