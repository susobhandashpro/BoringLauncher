package com.susobhandash.utilities.usage

import android.content.Intent
import android.provider.Settings
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.time.*
import kotlin.math.roundToInt

private val chartColours=listOf(Color(0xFF73B4FF),Color(0xFFC2A6FF),Color(0xFF70DBB9),Color(0xFFFFAC82),Color(0xFFFF8DB0))
private val usageAppIconCache = LruCache<String, ImageBitmap>(64)

/** Portable visual content: the host supplies its readable ink and card surface. */
@Composable
fun UsageInsightsContent(enabled:Boolean=true,ink:Color=MaterialTheme.colorScheme.onSurface) {
    val context=LocalContext.current
    val history=remember { UsageHistory(context.applicationContext) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var days by rememberSaveable { mutableIntStateOf(7) }
    var report by remember { mutableStateOf(UsageReport()) }
    var week by remember { mutableStateOf(UsageReport()) }
    var previous by remember { mutableStateOf(UsageReport()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(days,refresh) {
        while(isActive) {
            try {
                error=history.collect()
                report=history.report(days); week=history.report(7,1); previous=history.report(7,8)
            } catch(_:Exception) { error="Usage history unavailable" }
            loading=false; delay(60_000)
        }
    }
    CompositionLocalProvider(LocalContentColor provides ink) {
      BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
        val compact=maxHeight<210.dp
        val tiny=maxHeight<125.dp
        Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Usage Insights",Modifier.weight(1f),fontSize=14.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                TextButton(onClick={days=when(days){1->7;7->30;else->1}},enabled=enabled,contentPadding=PaddingValues(horizontal=6.dp,vertical=0.dp),modifier=Modifier.height(30.dp)) { Text(if(days==1) "Today ↻" else "${days}d ↻",fontSize=12.sp,color=ink) }
            }
            if(!history.enabled || !history.hasAccess()) {
                Text(if(!history.enabled) "Enable collection in Usage & Status Pill settings" else "Usage Access is needed",fontSize=12.sp)
                if(!history.hasAccess()) TextButton(onClick={runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }},enabled=enabled) { Text("Allow access") }
                return@Column
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(),enabled=enabled),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                listOf("Time","Opens","Rhythm","Trends").forEachIndexed { i,label ->
                    val colour=chartColours[i]
                    Surface(onClick={tab=i},enabled=enabled,color=if(tab==i) colour.copy(alpha=.24f) else Color.Transparent,shape=RoundedCornerShape(20.dp)) {
                        Text(label,Modifier.padding(horizontal=10.dp,vertical=6.dp),color=ink.copy(alpha=if(tab==i) 1f else .7f),fontSize=11.sp,fontWeight=if(tab==i) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            if(loading) { LinearProgressIndicator(Modifier.fillMaxWidth()); return@Column }
            val total=report.buckets.sumOf { it.millis }
            val visits=report.buckets.sumOf { it.visits }
            val zone=ZoneId.systemDefault()
            if(tiny) { Text(if(tab==1) "$visits app visits" else prettyTime(total),fontSize=17.sp,fontWeight=FontWeight.Bold); return@Column }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState(),enabled=enabled),verticalArrangement=Arrangement.spacedBy(if(tab <= 1) 8.dp else 7.dp)) {
                when(tab) {
                    0,1 -> {
                        val opens=tab==1
                        val ranked=report.buckets.groupBy { it.pkg }.mapValues { (_,b) -> b.sumOf { if(opens) it.visits.toLong() else it.millis } }.toList().sortedByDescending { it.second }.filter { it.second>0 }
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            Canvas(Modifier.size(if(compact) 42.dp else 64.dp).semantics { contentDescription="App share chart. ${ranked.size} active apps." }) {
                                val sum=ranked.sumOf { it.second }.coerceAtLeast(1)
                                val stroke = size.minDimension * .13f
                                val origin = Offset(stroke / 2, stroke / 2)
                                val bounds = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                                var angle=-90f
                                ranked.take(5).forEachIndexed { i,(_,v) -> val sweep=(v.toDouble()/sum*360).toFloat(); drawArc(chartColours[i],angle,(sweep-3).coerceAtLeast(0f),false,topLeft=origin,size=bounds,style=Stroke(width=stroke,cap=StrokeCap.Round)); angle+=sweep }
                                val others=ranked.drop(5).sumOf { it.second }; if(others>0) drawArc(ink.copy(alpha=.3f),angle,(others.toDouble()/sum*360).toFloat(),false,topLeft=origin,size=bounds,style=Stroke(width=stroke))
                            }
                            Column { Text(if(opens) "$visits" else prettyTime(total),fontSize=if(compact) 22.sp else 28.sp,fontWeight=FontWeight.Bold); Text(if(opens) "foreground visits" else "foreground time",fontSize=11.sp,color=ink.copy(alpha=.7f)) }
                        }
                        ranked.take(if(compact) 5 else 10).forEachIndexed { i,(pkg,usageValue) ->
                            val label=remember(pkg) { runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg,0)).toString() }.getOrDefault(pkg.substringAfterLast('.')) }
                            val icon by produceState<ImageBitmap?>(initialValue = usageAppIconCache.get(pkg), key1 = pkg) {
                                if (value == null) {
                                    value = withContext(Dispatchers.IO) {
                                        runCatching {
                                            context.packageManager.getApplicationIcon(pkg)
                                                .toBitmap(48, 48)
                                                .asImageBitmap()
                                                .also { usageAppIconCache.put(pkg, it) }
                                        }.getOrNull()
                                    }
                                }
                            }
                            val activeDays=report.buckets.filter { it.pkg==pkg }.map { Instant.ofEpochMilli(it.hour).atOffset(ZoneOffset.ofTotalSeconds(it.offsetSeconds)).toLocalDate() }.distinct().size
                            MetricBar(label,"$activeDays" + (if(activeDays == 1) " day" else " days") + " · " + (if(opens) "$usageValue opens" else prettyTime(usageValue)),usageValue.toFloat()/ranked.first().second.coerceAtLeast(1),chartColours[i%chartColours.size],ink,icon=icon)
                        }
                        if(ranked.isEmpty()) Text("No recorded activity for this period",fontSize=12.sp)
                    }
                    2 -> {
                        val hours=LongArray(24)
                        report.buckets.forEach { hours[Instant.ofEpochMilli(it.hour).atOffset(ZoneOffset.ofTotalSeconds(it.offsetSeconds)).hour]+=it.millis }
                        Text("Foreground time by hour",fontSize=if(compact) 16.sp else 21.sp,fontWeight=FontWeight.Bold)
                        val peak = hours.indices.maxByOrNull { hours[it] } ?: 0
                        Text(if(total == 0L) "No recorded foreground time" else "Each bar totals one hour of the day. Peak %02d:00–%02d:00 · %s".format(peak,(peak+1)%24,prettyTime(hours[peak])),fontSize=11.sp)
                        Canvas(Modifier.fillMaxWidth().height(if(compact) 50.dp else 90.dp).semantics { contentDescription="Hourly usage. Highest recorded hour ${hours.indices.maxByOrNull { hours[it] } ?: 0}." }) {
                            val max=hours.max().coerceAtLeast(1); val w=size.width/24
                            hours.forEachIndexed { h,v -> val c=chartColours[when(h){in 6..11->0;in 12..17->1;in 18..21->2;else->3}]; drawLine(c,Offset((h+.5f)*w,size.height),Offset((h+.5f)*w,size.height-(v.toFloat()/max*size.height).coerceAtLeast(2f)),strokeWidth=w*.58f,cap=StrokeCap.Round) }
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { listOf("00","06","12","18","24").forEach { Text(it,fontSize=10.sp,color=ink.copy(alpha=.65f)) } }
                        listOf("Morning" to (6..11),"Afternoon" to (12..17),"Evening" to (18..21),"Night" to (0..5)).forEachIndexed { i,(label,range) -> val value=range.sumOf { hours[it] }+if(i==3) hours[22]+hours[23] else 0; MetricBar(label,prettyTime(value),value.toFloat()/total.coerceAtLeast(1),chartColours[i],ink) }
                    }
                    else -> {
                        Text("Daily foreground time",fontSize=if(compact) 16.sp else 21.sp,fontWeight=FontWeight.Bold)
                        val daily=report.buckets.groupBy { Instant.ofEpochMilli(it.hour).atOffset(ZoneOffset.ofTotalSeconds(it.offsetSeconds)).toLocalDate() }.mapValues { (_,b)->b.sumOf { it.millis } }
                        val values=(days-1 downTo 0).map { daily[LocalDate.now(zone).minusDays(it.toLong())] }
                        val recorded = values.count { it != null }
                        Text("$recorded of $days days with activity · " + prettyTime(total) + " recorded",fontSize=12.sp)
                        if(recorded > 0) Canvas(Modifier.fillMaxWidth().height(if(compact) 50.dp else 90.dp).semantics { contentDescription="Daily usage chart. ${values.count { it==null }} days have no recorded data." }) {
                            val max=values.filterNotNull().maxOrNull()?.coerceAtLeast(1) ?: 1
                            val w=size.width/values.size
                            values.forEachIndexed { i,v -> drawLine(if(v==null) ink.copy(alpha=.18f) else chartColours[i%chartColours.size],Offset((i+.5f)*w,size.height),Offset((i+.5f)*w,if(v==null) size.height-4.dp.toPx() else size.height-v.toFloat()/max*size.height),strokeWidth=(w*.6f).coerceAtMost(20.dp.toPx()),cap=StrokeCap.Round) }
                        }
                        Text(if(recorded == 0) "Daily bars appear when usage is recorded" else "Bars run from " + LocalDate.now(zone).minusDays(days.toLong()-1) + " to today. Tallest = " + prettyTime(values.filterNotNull().max()) + ". Faint = no data.",fontSize=10.sp,color=ink.copy(alpha=.65f))
                        val a=week.buckets.sumOf { it.millis }; val b=previous.buckets.sumOf { it.millis }
                        val enough=week.observedMs>=7*86_400_000L-3_600_000 && previous.observedMs>=7*86_400_000L-3_600_000
                        Text(if(!enough) "Building your weekly comparison" else if(b==0L) "No previous-week baseline" else "${if(a>=b) "+" else ""}${((a-b).toDouble()/b*100).roundToInt()}% versus previous week",fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                        Text(if(enough) "Compared across completed 7-day windows" else "Two sufficiently covered weeks are needed",fontSize=10.sp,color=ink.copy(alpha=.7f))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text(if(error!=null) error!! else "Local history · coverage may be partial",Modifier.weight(1f),fontSize=9.sp,color=ink.copy(alpha=.65f),maxLines=1,overflow=TextOverflow.Ellipsis)
                TextButton(onClick={refresh++},enabled=enabled,contentPadding=PaddingValues(0.dp),modifier=Modifier.height(24.dp)) { Text("↻",color=ink,fontSize=16.sp) }
            }
        }
      }
    }
}
@Composable
private fun MetricBar(label:String,value:String,fraction:Float,colour:Color,ink:Color,icon:ImageBitmap?=null) {
    Column(verticalArrangement=Arrangement.spacedBy(1.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            if(icon!=null) {
                Image(bitmap=icon,contentDescription=null,contentScale=ContentScale.Crop,modifier=Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)))
            }
            Text(label,Modifier.weight(1f),fontSize=12.sp,lineHeight=15.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(value,fontSize=11.sp,lineHeight=15.sp,maxLines=1,fontWeight=FontWeight.SemiBold)
        }
        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(8.dp)).background(ink.copy(alpha=.09f))) { Box(Modifier.fillMaxWidth(fraction.coerceIn(.005f,1f)).fillMaxHeight().background(colour)) }
    }
}
private fun prettyTime(ms:Long):String { val m=ms/60_000; return if(m>=60) "${m/60}h ${m%60}m" else "${m}m" }