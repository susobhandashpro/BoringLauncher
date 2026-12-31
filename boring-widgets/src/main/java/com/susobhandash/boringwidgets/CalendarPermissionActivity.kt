package com.susobhandash.boringwidgets

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class CalendarPermissionActivity : ComponentActivity() {
    private val provider = CalendarProvider()
    private val widgetId by lazy {
        intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    }
    private var showDeniedDialog by mutableStateOf(false)
    private var askedSettings by mutableStateOf(false)

    private val requestPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted || hasAgenda()) {
                enableAgendaAndFinish()
            } else {
                showDeniedDialog = true
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (hasAgenda()) {
            enableAgendaAndFinish()
            return
        }
        val appearance = WidgetThemeDefaults.read(this)
        setContent {
            BoringWidgetsTheme(
                look = appearance.theme,
                polarity = appearance.polarity,
                fontPreset = appearance.fontPreset,
                neonAccentArgb = appearance.accent
            ) {
                if (showDeniedDialog) {
                    AlertDialog(
                        onDismissRequest = { keepMonthAndFinish() },
                        title = { Text("Calendar access required") },
                        text = {
                            Text(
                                "Agenda and event dots read your device calendars offline. Month view works without permission."
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                askedSettings = true
                                runCatching {
                                    startActivity(
                                        Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", packageName, null)
                                        )
                                    )
                                }.onFailure { keepMonthAndFinish() }
                            }) {
                                Text("Open settings")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { keepMonthAndFinish() }) {
                                Text("Keep month view")
                            }
                        }
                    )
                }
            }
        }
        if (savedInstanceState == null) {
            requestPermission.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    override fun onResume() {
        super.onResume()
        if (askedSettings) {
            if (hasAgenda()) enableAgendaAndFinish()
            else keepMonthAndFinish()
        }
    }

    private fun enableAgendaAndFinish() {
        if (widgetId > 0) {
            provider.prefs(this, widgetId).edit()
                .putString("cal_variant", CalendarVariant.MONTH_EVENTS.name)
                .putBoolean("agenda", true)
                .apply()
            runCatching {
                AppWidgetManager.getInstance(this).updateAppWidget(widgetId, provider.render(this, widgetId))
            }
        }
        refresh(this, CalendarProvider::class.java)
        finish()
    }

    private fun keepMonthAndFinish() {
        if (widgetId > 0) {
            provider.prefs(this, widgetId).edit()
                .putString("cal_variant", CalendarVariant.MONTH_GRID.name)
                .putBoolean("agenda", false)
                .apply()
        }
        refresh(this, CalendarProvider::class.java)
        finish()
    }
}
