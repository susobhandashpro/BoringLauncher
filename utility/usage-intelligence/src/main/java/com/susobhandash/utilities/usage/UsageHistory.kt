package com.susobhandash.utilities.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Process
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.*
import java.util.concurrent.TimeUnit

data class UsageBucket(val hour: Long, val pkg: String, val millis: Long, val visits: Int, val offsetSeconds: Int = ZoneId.systemDefault().rules.getOffset(Instant.ofEpochMilli(hour)).totalSeconds)
data class UsageReport(val buckets: List<UsageBucket> = emptyList(), val firstObserved: Long = 0, val observedMs: Long = 0, val error: String? = null)
private data class Event(val pkg: String, val cls: String, val type: Int, val at: Long)

/** Independent on-device store. No launcher entities, identity or layout database dependency. */
class UsageHistory(private val context: Context) {
    private val prefs = context.getSharedPreferences("usage_intelligence", Context.MODE_PRIVATE)
    private val db = synchronized(UsageHistory::class.java) { database ?: HistoryDb(context.applicationContext).also { database=it } }
    val enabled get() = prefs.getBoolean("enabled", false)
    fun hasAccess(): Boolean = context.getSystemService(AppOpsManager::class.java)
        .unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
    fun setEnabled(value: Boolean) {
        val wasEnabled=enabled
        prefs.edit().putBoolean("enabled", value).apply()
        if(value && !wasEnabled) {
            if(prefs.getBoolean("ever_enabled",false)) prefs.edit().putLong("resume_from",System.currentTimeMillis()).apply()
            prefs.edit().putBoolean("ever_enabled",true).apply()
        }
        val work = WorkManager.getInstance(context)
        if (value) work.enqueueUniquePeriodicWork("utility-usage-history", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<UsageHistoryWorker>(6, TimeUnit.HOURS).build())
        else work.cancelUniqueWork("utility-usage-history")
    }
    suspend fun clear() = withContext(Dispatchers.IO) { lock.withLock {
        db.writableDatabase.execSQL("DELETE FROM buckets")
        db.writableDatabase.execSQL("DELETE FROM coverage")
        prefs.edit().remove("checkpoint").commit()
    } }
    suspend fun collect(): String? = withContext(Dispatchers.IO) { lock.withLock {
        if (!enabled) return@withLock "Collection is paused."
        if (!hasAccess()) return@withLock "Allow Usage Access to collect local history."
        runCatching { ingest() }.exceptionOrNull()?.let { "Android usage data is unavailable. Try again after unlocking the device." }
    } }
    private fun ingest() {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val previous = prefs.getLong("checkpoint", 0)
        // A short catch-up bound deliberately avoids claiming complete pre-install monthly detail.
        val from = maxOf(prefs.getLong("resume_from",0), now - 3 * 86_400_000L, if (previous in 1..now) previous - 24 * hour else now - 3 * 86_400_000L) / 60_000L * 60_000L
        val queryFrom = from - 12 * hour
        val stream = context.getSystemService(UsageStatsManager::class.java).queryEvents(queryFrom, now)
            ?: error("User locked or usage stream unavailable")
        val list = ArrayList<Event>()
        val item = UsageEvents.Event()
        while (stream.hasNextEvent()) {
            stream.getNextEvent(item)
            if (item.eventType in setOf(1,2,23,15,16,17,18,26,27))
                list += Event(item.packageName.orEmpty(), item.className.orEmpty(), item.eventType, item.timeStamp)
        }
        val homes = context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            .map { it.activityInfo.packageName }.toSet()
        val excluded = homes + setOf(context.packageName, "com.android.systemui")
        val output = aggregate(list.sortedBy { it.at }, from, now, excluded)
        val database = db.writableDatabase
        val offsets=HashMap<Long,Int>()
        database.rawQuery("SELECT hour,offset_seconds FROM buckets WHERE hour>=?",arrayOf(from.toString())).use { c -> while(c.moveToNext()) offsets[c.getLong(0)]=c.getInt(1) }
        database.beginTransaction()
        try {
            database.delete("buckets", "hour>=?", arrayOf(from.toString()))
            output.forEach { b -> database.insertOrThrow("buckets", null, ContentValues().apply {
                put("hour", b.hour); put("pkg", b.pkg); put("millis", b.millis); put("visits", b.visits); put("offset_seconds",offsets[b.hour] ?: b.offsetSeconds)
            }) }
            // Coverage is conservative: a first backfill begins with the first actual event.
            val earliest = list.firstOrNull { it.at >= from }?.at ?: now
            val coverageFrom = if (previous in from..now) maxOf(from, previous) else earliest
            if (coverageFrom < now) database.insertOrThrow("coverage", null, ContentValues().apply { put("start",coverageFrom); put("end",now) })
            database.delete("buckets", "hour<?", arrayOf((now - 90 * 86_400_000L).toString()))
            database.delete("coverage", "end<?", arrayOf((now - 90 * 86_400_000L).toString()))
            database.setTransactionSuccessful()
        } finally { database.endTransaction() }
        prefs.edit().putLong("checkpoint", now).commit()
    }
    suspend fun report(days: Int, offsetDays: Int = 0): UsageReport = withContext(Dispatchers.IO) { lock.withLock {
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val end = if (offsetDays == 0) now else LocalDate.now(zone).minusDays(offsetDays.toLong() - 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val start = LocalDate.now(zone).minusDays((days + offsetDays - 1).toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
        val buckets = mutableListOf<UsageBucket>()
        db.readableDatabase.rawQuery("SELECT hour,pkg,millis,visits,offset_seconds FROM buckets WHERE hour>=? AND hour<? ORDER BY hour", arrayOf((start / 60_000L * 60_000L).toString(),end.toString())).use { c ->
            while(c.moveToNext()) buckets += UsageBucket(c.getLong(0), c.getString(1), c.getLong(2), c.getInt(3), c.getInt(4))
        }
        val intervals = mutableListOf<Pair<Long,Long>>()
        db.readableDatabase.rawQuery("SELECT start,end FROM coverage WHERE end>? AND start<? ORDER BY start", arrayOf(start.toString(),end.toString())).use { c ->
            while(c.moveToNext()) intervals += maxOf(start,c.getLong(0)) to minOf(end,c.getLong(1))
        }
        var observed = 0L; var edge = start
        intervals.forEach { (a,b) -> if (b > maxOf(a,edge)) { observed += b - maxOf(a,edge); edge = b } }
        UsageReport(buckets,intervals.firstOrNull()?.first ?: 0,observed)
    } }
    companion object { private val lock = Mutex(); private var database: HistoryDb? = null }
}

private fun aggregate(events: List<Event>, start: Long, end: Long, excluded: Set<String>): List<UsageBucket> {
    val buckets = HashMap<Pair<Long,String>,LongArray>()
    var currentClass = ""
    var current: String? = null; var since = start; var awake = true; var unlocked = true
    var lastVisit: String? = null
    fun close(at: Long) {
        val pkg = current ?: return
        var t = maxOf(start,since)
        val limit = minOf(end,at)
        while (t < limit) {
            // Minute summaries preserve local-hour boundaries in half/quarter-hour timezones.
            val h = t / 60_000L * 60_000L
            val next = minOf(limit,h + 60_000L)
            buckets.getOrPut(h to pkg) { longArrayOf(0,0) }[0] += next-t
            t = next
        }
        since = at
    }
    for (e in events) {
        if (e.at > end) break
        when(e.type) {
            1 -> {
                val transient = e.pkg == "com.android.systemui" || e.pkg == "com.android.permissioncontroller" || e.pkg == "com.google.android.permissioncontroller" || e.cls.endsWith("AppLockGateActivity")
                if (transient) { close(e.at); current = null; continue }
                if (e.pkg == current) { currentClass=e.cls; continue }
                close(e.at); current = null
                if (e.pkg in excluded) { lastVisit = null; continue }
                if (awake && unlocked) {
                    current = e.pkg; currentClass=e.cls; since = e.at
                    if (lastVisit != e.pkg && e.at >= start) buckets.getOrPut((e.at/60_000L*60_000L) to e.pkg) { longArrayOf(0,0) }[1]++
                    lastVisit = e.pkg
                }
            }
            // Pause/stop ends foreground time; same-package activity resumes retain visit identity.
            2,23 -> if(e.pkg == current && (e.cls==currentClass || e.cls.isBlank())) { close(e.at); current = null }
            15 -> awake = true
            16 -> { close(e.at); current = null; awake = false; lastVisit = null }
            17 -> { close(e.at); current = null; unlocked = false; lastVisit = null }
            18 -> unlocked = true
            26,27 -> { close(e.at); current = null; lastVisit = null }
        }
    }
    close(end)
    return buckets.map { (k,v) -> UsageBucket(k.first,k.second,v[0],v[1].toInt()) }
}

private class HistoryDb(context: Context): SQLiteOpenHelper(context, "utility_usage.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE buckets(hour INTEGER NOT NULL,pkg TEXT NOT NULL,millis INTEGER NOT NULL,visits INTEGER NOT NULL,offset_seconds INTEGER NOT NULL,PRIMARY KEY(hour,pkg))")
        db.execSQL("CREATE TABLE coverage(start INTEGER NOT NULL,end INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) { error("Explicit history migration required") }
}
class UsageHistoryWorker(context: Context, params: WorkerParameters): CoroutineWorker(context,params) {
    override suspend fun doWork(): Result {
        val history = UsageHistory(applicationContext)
        if (!history.enabled || !history.hasAccess()) return Result.success()
        return if(history.collect() == null) Result.success() else Result.retry()
    }
}