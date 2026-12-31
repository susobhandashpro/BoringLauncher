package com.susobhandash.boringwidgets

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

class ControlsActivity : Activity() {
    private val provider = ControlsProvider()
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var selection: MutableList<Control>
    private lateinit var entries: LinearLayout
    private lateinit var permissionButton: Button
    private lateinit var policyPermissionButton: Button
    private val panels = mutableListOf<Pair<ImageView, TextView>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (!isActive()) {
            finish()
            return
        }

        val savedSlots = provider.slots(this, widgetId)
        val restored = savedInstanceState?.getStringArrayList(KEY_DRAFT)
        selection = savedSlots.mapIndexed { index, saved ->
            Control.parse(restored?.getOrNull(index)) ?: saved
        }.toMutableList()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.bw_base))
            setOnApplyWindowInsetsListener { view, insets ->
                val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
                insets
            }
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        entries = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(14))
        }
        scroll.addView(entries)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        entries.addView(TextView(this).apply {
            text = "Control grid"
            textSize = 30f
            typeface = resources.getFont(R.font.doto_variable)
            fontVariationSettings = "'wght' 900, 'ROND' 100"
            setTextColor(getColor(R.color.bw_ink))
            isAccessibilityHeading = true
        })
        addGroup("Top row")
        repeat(3) { createSlot(it) }
        addGroup("Second row", "Shown below the first row or alongside it in a wide strip.")
        repeat(3) { createSlot(it + 3) }

        permissionButton = Button(this).apply {
            isAllCaps = false
            setBackgroundResource(R.drawable.bw_button)
            setOnClickListener { openPermission() }
        }
        entries.addView(permissionButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        policyPermissionButton = Button(this).apply {
            isAllCaps = false
            setBackgroundResource(R.drawable.bw_button)
            setOnClickListener { openPolicyPermission() }
        }
        entries.addView(policyPermissionButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(16), dp(6), dp(16), dp(10))
            setBackgroundColor(getColor(R.color.bw_base))
        }
        actions.addView(Button(this).apply {
            isAllCaps = false
            text = "Cancel"
            setBackgroundResource(R.drawable.bw_button)
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        actions.addView(Button(this).apply {
            isAllCaps = false
            text = "Save grid"
            setTextColor(getColor(R.color.bw_ink))
            setBackgroundResource(R.drawable.bw_primary)
            setOnClickListener { saveGrid() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(actions)
        setContentView(root)
        updateDraft()
        if (intent.action == "brightness-access" && savedInstanceState == null && !Settings.System.canWrite(this)) openPermission()
        if (intent.action == "policy-access" && savedInstanceState == null && !hasPolicyAccess(this)) openPolicyPermission()
    }

    override fun onResume() {
        super.onResume()
        if (this::permissionButton.isInitialized) {
            updateDraft()
            refresh(this, ControlsProvider::class.java)
            if (intent.action == "brightness-access" && Settings.System.canWrite(this)) {
                Toast.makeText(this, "Brightness access enabled.", Toast.LENGTH_SHORT).show()
                finish()
            } else if (intent.action == "policy-access" && hasPolicyAccess(this)) {
                Toast.makeText(this, "Do Not Disturb access enabled.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (this::selection.isInitialized) {
            outState.putStringArrayList(KEY_DRAFT, ArrayList(selection.map { it.name }))
        }
        super.onSaveInstanceState(outState)
    }

    private fun addGroup(title: String, hint: String? = null) {
        entries.addView(TextView(this).apply {
            text = title
            textSize = 16f
            isAccessibilityHeading = true
            typeface = resources.getFont(R.font.space_mono_regular)
            setTextColor(getColor(R.color.bw_ink))
            setPadding(0, dp(18), 0, dp(6))
        })
        if (hint != null) entries.addView(TextView(this).apply {
            text = hint
            textSize = 14f
            setTextColor(getColor(R.color.bw_secondary))
            setPadding(0, 0, 0, dp(8))
        })
    }

    private fun createSlot(index: Int) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bw_row)
            minimumHeight = dp(50)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            isFocusable = true
            setOnClickListener { chooseControl(index) }
        }
        val icon = ImageView(this).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        val label = TextView(this).apply {
            textSize = 16f
            setTextColor(getColor(R.color.bw_ink))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)))
        row.addView(label, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(14) })
        entries.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        row.addView(TextView(this).apply {
            text = "›"
            textSize = 24f
            setTextColor(getColor(R.color.bw_secondary))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        })
        panels += icon to label
    }

    private fun updateDraft() {
        panels.forEachIndexed { index, (icon, label) ->
            val current = selection[index]
            val shown = if (current.supported(this)) current.label else "${current.label} (unavailable)"
            if (current == Control.EMPTY) icon.setImageResource(R.drawable.control_empty)
            else icon.setImageBitmap(NothingPucks.draw(this, ControlPresentation(current, shown, ControlMode.READY)))
            label.text = shown
            val rowName = if (index < 3) "Top row" else "Second row"
            (label.parent as View).contentDescription = "$rowName, slot ${index % 3 + 1}, $shown"
        }
        permissionButton.visibility = if (selection.any { it.isBrightness }) View.VISIBLE else View.GONE
        permissionButton.text = if (Settings.System.canWrite(this)) "Manage brightness access" else "Allow brightness access"
        policyPermissionButton.visibility = if (selection.any { it.needsPolicyAccess || it == Control.RINGER }) View.VISIBLE else View.GONE
        policyPermissionButton.text = if (hasPolicyAccess(this)) "Manage Do Not Disturb access" else "Allow Do Not Disturb access (for Silent & DND)"
    }

    private fun chooseControl(index: Int) {
        val current = selection[index]
        val choices = Control.entries.filter { it == current || it.supported(this) }
        val labels = choices.map { if (it.supported(this)) it.label else "${it.label} (unavailable)" }
        AlertDialog.Builder(this)
            .setTitle("Choose control")
            .setSingleChoiceItems(labels.toTypedArray(), choices.indexOf(current)) { dialog, position ->
                selection[index] = choices[position]
                updateDraft()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openPermission() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.fromParts("package", packageName, null)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "This device does not expose brightness access settings.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android blocked access to the brightness permission screen.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openPolicyPermission() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "This device does not expose Do Not Disturb access settings.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android blocked access to Do Not Disturb settings.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun isActive(): Boolean =
        AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider ==
            ComponentName(this, ControlsProvider::class.java)

    private fun saveGrid() {
        if (isActive()) {
            provider.save(this, widgetId, selection)
            refresh(this, ControlsProvider::class.java)
        }
        finish()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val KEY_DRAFT = "controls_draft"
    }
}
