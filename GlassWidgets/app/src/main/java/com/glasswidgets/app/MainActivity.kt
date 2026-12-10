package com.glasswidgets.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.glasswidgets.app.data.WidgetKind
import com.glasswidgets.app.data.WidgetPreferences
import com.glasswidgets.app.data.WidgetSettings
import com.glasswidgets.app.ui.GlassStudioScreen
import com.glasswidgets.app.ui.theme.GlassWidgetsTheme
import com.glasswidgets.app.widget.WidgetScheduler
import com.glasswidgets.app.widget.WidgetUpdater

class MainActivity : ComponentActivity() {

    private var settingsState by mutableStateOf(WidgetSettings())
    private var activeEditorKind by mutableStateOf<WidgetKind?>(null)
    private var configureWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        settingsState = WidgetPreferences.load(this)
        handleIncomingIntent(intent)

        WidgetScheduler.schedulePeriodicRefresh(this)
        if (!settingsState.weatherHasLoaded) {
            WidgetScheduler.enqueueWeatherSyncNow(this)
        }

        setContent {
            val resolved = settingsState.resolveColors()

            GlassWidgetsTheme(colors = resolved) {
                GlassStudioScreen(
                    settings = settingsState,
                    editingWidget = activeEditorKind,
                    isSystemConfigureMode = configureWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID,
                    onOpenWidgetEditor = { activeEditorKind = it },
                    onCloseWidgetEditor = {
                        if (configureWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            WidgetUpdater.updateAllWidgets(this)
                            finish()
                        } else {
                            activeEditorKind = null
                        }
                    },
                    onSettingsChange = { updated ->
                        settingsState = updated
                        WidgetPreferences.save(this, updated)
                        WidgetUpdater.updateAllWidgets(this)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            configureWidgetId = widgetId
            // Set RESULT_OK immediately so pressing Back never cancels widget placement
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            setResult(Activity.RESULT_OK, resultValue)
            activeEditorKind = WidgetUpdater.resolveWidgetKindForId(this, widgetId)
        } else {
            val openWidgetId = intent?.getStringExtra("open_widget")
            if (openWidgetId != null) {
                activeEditorKind = WidgetKind.fromId(openWidgetId)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        settingsState = WidgetPreferences.load(this)
    }
}
