package com.glasswidgets.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.glasswidgets.app.data.WidgetPreferences
import com.glasswidgets.app.data.WidgetSettings
import com.glasswidgets.app.ui.GlassStudioScreen
import com.glasswidgets.app.ui.theme.GlassWidgetsTheme
import com.glasswidgets.app.widget.WidgetScheduler
import com.glasswidgets.app.widget.WidgetUpdater

class MainActivity : ComponentActivity() {

    private var initialTab by mutableIntStateOf(0)
    private var settingsState by mutableStateOf(WidgetSettings())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initialTab = intent?.getIntExtra("open_tab", 0) ?: 0
        settingsState = WidgetPreferences.load(this)

        WidgetScheduler.schedulePeriodicRefresh(this)

        setContent {
            val resolved = settingsState.resolveColors()

            GlassWidgetsTheme(colors = resolved) {
                GlassStudioScreen(
                    settings = settingsState,
                    initialTab = initialTab,
                    onSettingsChange = { updated ->
                        settingsState = updated
                        WidgetPreferences.save(this, updated)
                        WidgetUpdater.updateAllWidgets(this)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        settingsState = WidgetPreferences.load(this)
    }
}
