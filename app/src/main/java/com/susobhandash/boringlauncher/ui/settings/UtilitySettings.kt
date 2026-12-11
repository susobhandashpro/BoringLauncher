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
fun UtilitySettings() {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val history=remember { UsageHistory(context.applicationContext) }
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    var revision by remember { mutableIntStateOf(0) }
    var collect by remember { mutableStateOf(history.enabled) }
    var pill by remember { mutableStateOf(CapsuleRuntime.enabled(context)) }
    var days by remember { mutableIntStateOf(7) }
    var byVisits by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf(UsageReport()) }
    var previous by remember { mutableStateOf(UsageReport()) }
    var currentWeek by remember { mutableStateOf(UsageReport()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val prefs=remember { CapsuleRuntime.prefs(context) }
    var privacy by remember { mutableStateOf(prefs.getBoolean("private",false)) }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications",true)) }
    var blocked by remember { mutableStateOf(prefs.getStringSet("blocked",emptySet()).orEmpty().toSet()) }
    val notices by CapsuleRuntime.notices.collectAsState()
    val policy by CapsuleRuntime.policy.collectAsState()
    DisposableEffect(lifecycle) {
        val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_RESUME) { revision++; pill=CapsuleRuntime.enabled(context); CapsuleRuntime.start(context) } }
        lifecycle.addObserver(observer); onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(days,revision,collect) {
        busy=true
        try {
            message=history.collect()
            report=history.report(days)
            currentWeek=history.report(7,1)
            previous=history.report(7,8)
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
    @Composable fun Bar(label:String,detail:String,fraction:Float) {
        Column(Modifier.padding(vertical=5.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium); Text(detail,style=MaterialTheme.typography.labelMedium) }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(progress={fraction.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(5.dp),gapSize=0.dp)
        }
    }
    Text("Personal usage",style=MaterialTheme.typography.titleLarge)
    Text("On-device history · personal profile · retained for 90 days",style=MaterialTheme.typography.bodySmall)
    Toggle("Collect usage history","Independent of the pill. Pause keeps existing history.",collect) { collect=it; history.setEnabled(it); revision++ }
    if(!history.hasAccess()) OutlinedButton(onClick={open(Settings.ACTION_USAGE_ACCESS_SETTINGS)}) { Text("Allow Usage Access") }
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { listOf(1,7,30).forEach { d -> FilterChip(days==d,{days=d},label={Text(if(d==1) "Today" else "$d days")}) } }
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        FilterChip(!byVisits,{byVisits=false},label={Text("Time used")})
        FilterChip(byVisits,{byVisits=true},label={Text("App visits")})
    }
    if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    message?.let { Text(it,style=MaterialTheme.typography.bodySmall) }
    val zone=ZoneId.systemDefault()
    Text(if(report.firstObserved>0) "Observed since ${Instant.ofEpochMilli(report.firstObserved).atZone(zone).toLocalDate()} · ${duration(report.observedMs)} of covered time. History may be partial."
        else "No recorded history yet. Missing history is not zero usage.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    val totals=report.buckets.groupBy { it.pkg }.mapValues { (_,b) -> b.sumOf { if(byVisits) it.visits.toLong() else it.millis } }.toList().sortedByDescending { it.second }
    val total=report.buckets.sumOf { it.millis }
    Text("${duration(total)} foreground · ${report.buckets.sumOf { it.visits }} visits",style=MaterialTheme.typography.titleMedium)
    Text("Visits include returns from Home, Recents and notifications; activity changes within an app do not add visits.",style=MaterialTheme.typography.bodySmall)
    totals.take(15).forEach { (pkg,value) ->
        val label=remember(pkg) { runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg,0)).toString() }.getOrDefault(pkg) }
        val activeDays=report.buckets.filter { it.pkg==pkg && it.millis>0 }.map { Instant.ofEpochMilli(it.hour).atOffset(ZoneOffset.ofTotalSeconds(it.offsetSeconds)).toLocalDate() }.distinct().size
        Bar("$label · $activeDays days",if(byVisits) "$value" else duration(value),value.toFloat()/(totals.firstOrNull()?.second ?: 1).coerceAtLeast(1))
    }
    if(report.buckets.isNotEmpty()) {
        Text("Time of day",style=MaterialTheme.typography.titleMedium)
        val bands=LongArray(4)
        report.buckets.forEach { val h=Instant.ofEpochMilli(it.hour).atOffset(ZoneOffset.ofTotalSeconds(it.offsetSeconds)).hour; val i=when(h) { in 6..11->0; in 12..17->1; in 18..21->2; else->3 }; bands[i]+=it.millis }
        listOf("Morning · 06–12","Afternoon · 12–18","Evening · 18–22","Night · 22–06").forEachIndexed { i,label -> Bar(label,duration(bands[i]),bands[i].toFloat()/bands.max().coerceAtLeast(1)) }
        Text("Daily pattern",style=MaterialTheme.typography.titleMedium)
        val daily=report.buckets.groupBy { Instant.ofEpochMilli(it.hour).atOffset(ZoneOffset.ofTotalSeconds(it.offsetSeconds)).toLocalDate() }
        (days-1 downTo 0).forEach { ago ->
            val day=LocalDate.now(zone).minusDays(ago.toLong())
            val b=daily[day]
            if(b==null) Text("$day · no recorded activity; coverage may be partial",style=MaterialTheme.typography.bodySmall)
            else Bar(day.toString(),duration(b.sumOf { it.millis }),b.sumOf { it.millis }.toFloat()/total.coerceAtLeast(1))
        }
    }
    val completeWindow=7*86_400_000L
    val previousTotal=previous.buckets.sumOf { it.millis }
    val weekTotal=currentWeek.buckets.sumOf { it.millis }
    Text("Week-over-week",style=MaterialTheme.typography.titleMedium)
    Text(if(previous.observedMs<completeWindow-3_600_000 || currentWeek.observedMs<completeWindow-3_600_000) "Two sufficiently covered completed weeks are needed for a fair comparison."
        else if(previousTotal==0L) "Previous week had no recorded usage; no percentage comparison."
        else "${((weekTotal-previousTotal).toDouble()/previousTotal*100).roundToInt()}% foreground time versus the previous completed 7 days",style=MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick={revision++},enabled=!busy) { Text("Refresh") }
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
    Toggle("Notification previews","New alerts expand for two seconds. DND is respected.",notifications) { notifications=it; prefs.edit().putBoolean("notifications",it).apply() }
    Toggle("Hide notification content","Show app identity; keep message text concealed.",privacy) { privacy=it; prefs.edit().putBoolean("private",it).apply() }
    Text("Tap to expand · swipe up to collapse · swipe sideways to switch activities",style=MaterialTheme.typography.bodySmall)
    Text("Delivery status and ETA appear only when Zomato, Swiggy, Instamart or Blinkit expose them in notifications. No account login or network access. Camera placement uses Android safe insets; some apps hide overlays.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    val sources=notices.values.distinctBy { it.pkg }.sortedBy { it.app }
    if(sources.isNotEmpty()) Text("Notification sources",style=MaterialTheme.typography.titleMedium)
    sources.forEach { n -> Toggle(n.app,"Show this app in the pill",n.pkg !in blocked) { show -> blocked=if(show) blocked-n.pkg else blocked+n.pkg; prefs.edit().putStringSet("blocked",blocked).apply(); revision++ } }
    if(confirmClear) AlertDialog(onDismissRequest={confirmClear=false},title={Text("Clear usage history?")},text={Text("Deletes only utility usage summaries. Launcher layouts and settings are preserved.")},
        confirmButton={TextButton(onClick={confirmClear=false; scope.launch { history.clear(); collect=false; history.setEnabled(false); revision++ }}) { Text("Clear and pause") }},
        dismissButton={TextButton(onClick={confirmClear=false}) { Text("Cancel") }})
}
private fun duration(ms:Long):String { val m=ms/60_000; return if(m>=60) "${m/60}h ${m%60}m" else "${m}m" }