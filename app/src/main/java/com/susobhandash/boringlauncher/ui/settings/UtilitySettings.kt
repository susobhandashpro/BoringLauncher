package com.susobhandash.boringlauncher.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker
import com.susobhandash.utilities.capsule.CapsuleRuntime
import com.susobhandash.utilities.usage.UsageHistory
import com.susobhandash.utilities.usage.UsageReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.*
import kotlin.math.roundToInt

@Composable
fun UtilitySettings(onAddWidget: () -> Unit = {}) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val history=remember { UsageHistory(context.applicationContext) }
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    var revision by remember { mutableIntStateOf(0) }
    var collect by remember { mutableStateOf(history.enabled) }
    var pill by remember { mutableStateOf(CapsuleRuntime.enabled(context)) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val prefs=remember { CapsuleRuntime.prefs(context) }
    val hostRevision by CapsuleRuntime.hostRevision.collectAsState()
    val accessReady=remember(hostRevision){CapsuleRuntime.hasAccessibilityHost()}
    var cameraInteraction by remember { mutableStateOf(prefs.getBoolean("accessibility_overlay",false)) }
    var offsetX by remember { mutableIntStateOf(CapsuleRuntime.offsetXdp(context)) }
    var offsetY by remember { mutableIntStateOf(CapsuleRuntime.offsetYdp(context)) }
    var widthPct by remember { mutableIntStateOf(CapsuleRuntime.widthPercent(context)) }
    var privacy by remember { mutableStateOf(prefs.getBoolean("private",false)) }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications",true)) }
    var blocked by remember { mutableStateOf(prefs.getStringSet("blocked",emptySet()).orEmpty().toSet()) }
    val notices by CapsuleRuntime.notices.collectAsState()
    val policy by CapsuleRuntime.policy.collectAsState()
    DisposableEffect(lifecycle) {
        val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_RESUME) { revision++; pill=CapsuleRuntime.enabled(context); CapsuleRuntime.start(context) } }
        lifecycle.addObserver(observer); onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(revision,collect) {
        busy=true
        try {
            message=history.collect()
        } catch(_:Exception) { message="History is temporarily unavailable. Try Refresh." }
        finally { busy=false }
    }
    fun open(action: String) { runCatching { context.startActivity(Intent(action).apply { if(action==Settings.ACTION_MANAGE_OVERLAY_PERMISSION) data=Uri.parse("package:${context.packageName}") }) } }
    @Composable fun Toggle(title:String,description:String,value:Boolean,onChange:(Boolean)->Unit) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { Text(title,fontWeight=FontWeight.SemiBold); Text(description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
            Switch(value,onChange)
        }
    }
    Text("Personal usage",style=MaterialTheme.typography.titleLarge)
    Text("On-device history · personal profile · retained for 90 days",style=MaterialTheme.typography.bodySmall)
    Toggle("Collect usage history","Independent of the pill. Pause keeps existing history.",collect) { collect=it; history.setEnabled(it); revision++ }
    if(!history.hasAccess()) OutlinedButton(onClick={open(Settings.ACTION_USAGE_ACCESS_SETTINGS)}) { Text("Allow Usage Access") }
    Text("Add Usage Insights from the Home widget picker for Time, Opens, Rhythm and Trends charts.",style=MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick=onAddWidget) { Text("Add widget") }
        TextButton(onClick={confirmClear=true},enabled=!busy) { Text("Clear history") }
    }
    HorizontalDivider(Modifier.padding(vertical=12.dp))
    Text("Status pill",style=MaterialTheme.typography.titleLarge)
    Text("Across apps in Regular mode. Always hidden in Minimal / Focus.",style=MaterialTheme.typography.bodyMedium)
    Text(if(policy.allowed) "Regular mode is active" else "Hidden by launcher mode / Focus",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    if(!Settings.canDrawOverlays(context)) OutlinedButton(onClick={open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)}) { Text("Allow display over apps") }
    if(!ShelfNotificationTracker.isPermissionGranted(context)) OutlinedButton(onClick={open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)}) { Text("Allow notification access") }
    Toggle("Enable status pill","Charging, music, timers, notifications and delivery updates.",pill) { value ->
        if(value && !Settings.canDrawOverlays(context)) { open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION) }
        else { pill=value; CapsuleRuntime.setEnabled(context,value) }
    }
    Toggle("Camera-area interaction","Optional Accessibility rendering; may affect payment apps.",cameraInteraction) { value -> cameraInteraction=value;CapsuleRuntime.setAccessibilityOverlay(context,value) }
    if(accessReady) {
        Text("Accessibility service is currently ON. Turn it off before using GPay if transactions are blocked.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
        OutlinedButton(onClick={open(Settings.ACTION_ACCESSIBILITY_SETTINGS)}) { Text("Turn off Accessibility service") }
    } else if(cameraInteraction) {
        OutlinedButton(onClick={open(Settings.ACTION_ACCESSIBILITY_SETTINGS)}) { Text("Enable optional service") }
    }
    Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text("Pill position & width",fontWeight=FontWeight.SemiBold)
            if(offsetX!=0 || offsetY!=0 || widthPct!=100) {
                TextButton(onClick={ offsetX=0; offsetY=0; widthPct=100; CapsuleRuntime.setManualGeometry(context,0,0,100) }) { Text("Reset") }
            }
        }
        Text("Horizontal offset: ${offsetX} dp",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(value=offsetX.toFloat(),onValueChange={ offsetX=it.roundToInt(); CapsuleRuntime.setManualGeometry(context,offsetX,offsetY,widthPct) },valueRange=-160f..160f)
        Text("Vertical offset: ${offsetY} dp",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(value=offsetY.toFloat(),onValueChange={ offsetY=it.roundToInt(); CapsuleRuntime.setManualGeometry(context,offsetX,offsetY,widthPct) },valueRange=-80f..160f)
        Text("Pill width: ${widthPct}%",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(value=widthPct.toFloat(),onValueChange={ widthPct=it.roundToInt(); CapsuleRuntime.setManualGeometry(context,offsetX,offsetY,widthPct) },valueRange=70f..160f)
    }
    Toggle("Notification previews","New alerts expand for two seconds. DND is respected.",notifications) { notifications=it; prefs.edit().putBoolean("notifications",it).apply() }
    Toggle("Hide notification content","Show app identity; keep message text concealed.",privacy) { privacy=it; prefs.edit().putBoolean("private",it).apply() }
    Text("Tap to expand · swipe up to collapse · swipe sideways to switch activities",style=MaterialTheme.typography.bodySmall)
    Text("Delivery status and ETA appear only when Zomato, Swiggy, Instamart or Blinkit expose them in notifications. No account login or network access. Camera-aligned taps use the optional Accessibility mode; without Accessibility, the ordinary overlay defaults below the status bar for usable touch targets (manual negative vertical offset can move it to camera height for passive previews, though Android's status bar intercepts touches there).",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    val sources=notices.values.distinctBy { it.pkg }.sortedBy { it.app }
    if(sources.isNotEmpty()) Text("Notification sources",style=MaterialTheme.typography.titleMedium)
    sources.forEach { n -> Toggle(n.app,"Show this app in the pill",n.pkg !in blocked) { show -> blocked=if(show) blocked-n.pkg else blocked+n.pkg; prefs.edit().putStringSet("blocked",blocked).apply(); revision++ } }
    if(confirmClear) AlertDialog(onDismissRequest={confirmClear=false},title={Text("Clear usage history?")},text={Text("Deletes only utility usage summaries. Launcher layouts and settings are preserved.")},
        confirmButton={TextButton(onClick={confirmClear=false; scope.launch { history.clear(); collect=false; history.setEnabled(false); revision++ }}) { Text("Clear and pause") }},
        dismissButton={TextButton(onClick={confirmClear=false}) { Text("Cancel") }})
}
private fun duration(ms:Long):String { val m=ms/60_000; return if(m>=60) "${m/60}h ${m%60}m" else "${m}m" }