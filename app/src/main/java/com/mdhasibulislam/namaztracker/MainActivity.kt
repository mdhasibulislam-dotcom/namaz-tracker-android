package com.mdhasibulislam.namaztracker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.concurrent.thread
import kotlin.math.cos
import kotlin.math.sin

data class NoorTheme(
    val name: String, val bg: Color, val card: Color, val accent: Color,
    val gold: Color, val muted: Color, val text: Color, val onAccent: Color
)

val THEMES = listOf(
    NoorTheme("Noor Green", Color(0xFF0F1F1A), Color(0xFF17352A), Color(0xFF2ECC8F), Color(0xFFF5C542), Color(0xFF9FC5B2), Color(0xFFEEF5F1), Color(0xFF0F1F1A)),
    NoorTheme("Midnight Blue", Color(0xFF0D1B2E), Color(0xFF122A44), Color(0xFFF5C542), Color(0xFFF5C542), Color(0xFF8FB8D8), Color(0xFFEEF5F1), Color(0xFF0D1B2E)),
    NoorTheme("Twilight Purple", Color(0xFF17102A), Color(0xFF241A40), Color(0xFFB388FF), Color(0xFFF5C542), Color(0xFFB9A8D8), Color(0xFFF1ECFA), Color(0xFF17102A)),
    NoorTheme("Desert Sand", Color(0xFF1F150C), Color(0xFF33200F), Color(0xFFF2994A), Color(0xFFF5C542), Color(0xFFD8BFA8), Color(0xFFFAF1E8), Color(0xFF1F150C)),
    NoorTheme("Cream Light", Color(0xFFF7F3E8), Color(0xFFFFFFFF), Color(0xFF1F7A5C), Color(0xFFB8860B), Color(0xFF5A7A6A), Color(0xFF0F3D33), Color(0xFFFFFFFF)),
    NoorTheme("Pure Black", Color(0xFF000000), Color(0xFF141414), Color(0xFFFFFFFF), Color(0xFFF5C542), Color(0xFF9A9A9A), Color(0xFFFFFFFF), Color(0xFF000000))
)

var currentTheme by mutableStateOf(THEMES[0])
val Bg: Color get() = currentTheme.bg
val Card: Color get() = currentTheme.card
val Green: Color get() = currentTheme.accent
val Gold: Color get() = currentTheme.gold
val Muted: Color get() = currentTheme.muted
val TextMain: Color get() = currentTheme.text
val OnAccent: Color get() = currentTheme.onAccent

data class Waqt(val key: String, val name: String)

val WAQTS = listOf(
    Waqt("fajr", "Fajr"), Waqt("dhuhr", "Dhuhr"), Waqt("asr", "Asr"),
    Waqt("maghrib", "Maghrib"), Waqt("isha", "Isha")
)

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("noor", Context.MODE_PRIVATE)
    fun isDone(date: LocalDate, key: String) = prefs.getBoolean("$date-$key", false)
    fun setDone(date: LocalDate, key: String, done: Boolean) =
        prefs.edit().putBoolean("$date-$key", done).apply()
    fun countOn(date: LocalDate) = WAQTS.count { isDone(date, it.key) }
    fun streak(): Int {
        var day = LocalDate.now()
        if (countOn(day) < 5) day = day.minusDays(1)
        var s = 0
        while (countOn(day) == 5) { s++; day = day.minusDays(1) }
        return s
    }
    fun monthPercent(): Int {
        val today = LocalDate.now()
        var done = 0; var total = 0
        for (d in 1..today.dayOfMonth) { done += countOn(today.withDayOfMonth(d)); total += 5 }
        return if (total == 0) 0 else done * 100 / total
    }
    var qaza: Int
        get() = prefs.getInt("qaza", 0)
        set(v) = prefs.edit().putInt("qaza", v.coerceAtLeast(0)).apply()
    fun qazaOf(key: String) = prefs.getInt("qaza-$key", 0)
    fun setQazaOf(key: String, v: Int) =
        prefs.edit().putInt("qaza-$key", v.coerceAtLeast(0)).apply()
    fun isMadeUp(date: LocalDate, key: String) = prefs.getBoolean("madeup-$date-$key", false)
    fun setMadeUp(date: LocalDate, key: String, v: Boolean) =
        prefs.edit().putBoolean("madeup-$date-$key", v).apply()
    fun trackingStart(): Long {
        var t = prefs.getLong("trackingStart", 0L)
        if (t == 0L) { t = System.currentTimeMillis(); prefs.edit().putLong("trackingStart", t).apply() }
        return t
    }
    fun cachedAyat(): List<String>? {
        val a = prefs.getString("ayatAr", null) ?: return null
        val e = prefs.getString("ayatEn", null) ?: return null
        val b = prefs.getString("ayatBn", null) ?: return null
        val r = prefs.getString("ayatRef", "") ?: ""
        return listOf(a, e, b, r)
    }
    fun saveAyat(parts: List<String>) = prefs.edit()
        .putString("ayatAr", parts[0]).putString("ayatEn", parts[1])
        .putString("ayatBn", parts[2]).putString("ayatRef", parts[3]).apply()
    var themeIndex: Int
        get() = prefs.getInt("theme", 0)
        set(v) = prefs.edit().putInt("theme", v).apply()
    var notificationsOn: Boolean
        get() = prefs.getBoolean("notif", true)
        set(v) = prefs.edit().putBoolean("notif", v).apply()
    var remindBefore: Boolean
        get() = prefs.getBoolean("remind10", false)
        set(v) = prefs.edit().putBoolean("remind10", v).apply()
    var asrHanafi: Boolean
        get() = prefs.getBoolean("asrHanafi", true)
        set(v) = prefs.edit().putBoolean("asrHanafi", v).apply()
    var methodIndex: Int
        get() = prefs.getInt("method", 1)
        set(v) = prefs.edit().putInt("method", v).apply()
    var weatherOn: Boolean
        get() = prefs.getBoolean("weatherOn", true)
        set(v) = prefs.edit().putBoolean("weatherOn", v).apply()
    var reportNotification: Boolean
        get() = prefs.getBoolean("reportNotif", true)
        set(v) = prefs.edit().putBoolean("reportNotif", v).apply()
    fun applyPrayerSettings() {
        val methods = listOf(18.0 to 18.0, 18.0 to 17.0, 15.0 to 15.0, 19.5 to 17.5, 18.5 to 18.5)
        val m = methods[methodIndex.coerceIn(0, methods.lastIndex)]
        PrayerTimes.fajrAngle = m.first
        PrayerTimes.ishaAngle = m.second
        PrayerTimes.asrFactor = if (asrHanafi) 2.0 else 1.0
    }
    fun location(): Pair<Double, Double> =
        prefs.getFloat("lat", 24.63f).toDouble() to prefs.getFloat("lng", 88.82f).toDouble()
    fun saveLocation(lat: Double, lng: Double) =
        prefs.edit().putFloat("lat", lat.toFloat()).putFloat("lng", lng.toFloat()).apply()
}

data class Weather(val temp: Double, val code: Int, val cloud: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNextPermission()
        updateLocation(this)
        PrayerAlarms.scheduleAll(this)
        setContent { NoorApp() }
    }

    override fun onResume() {
        super.onResume()
        updateLocation(this)
        PrayerAlarms.scheduleAll(this)
    }

    /** Ask one permission group at a time so Android shows every dialog. */
    private fun requestNextPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
        } else if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                1
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        updateLocation(this)
        PrayerAlarms.scheduleAll(this)
        requestNextPermission()
    }
}

fun updateLocation(context: Context) {
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .firstNotNullOfOrNull { p ->
                try { lm.getLastKnownLocation(p) } catch (e: SecurityException) { null }
            }
        if (loc != null) {
            Store(context).saveLocation(loc.latitude, loc.longitude)
            PrayerAlarms.scheduleAll(context)
        }
        // Actively request a fresh fix (last-known is often empty)
        val listener = object : android.location.LocationListener {
            override fun onLocationChanged(location: android.location.Location) {
                Store(context).saveLocation(location.latitude, location.longitude)
                PrayerAlarms.scheduleAll(context)
                try { lm.removeUpdates(this) } catch (e: Exception) {}
            }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("deprecated") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
        }
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
            try {
                if (lm.isProviderEnabled(provider)) {
                    lm.requestLocationUpdates(provider, 0L, 0f, listener, android.os.Looper.getMainLooper())
                }
            } catch (e: SecurityException) { /* permission not granted yet */ }
              catch (e: Exception) { /* provider unavailable */ }
        }
    } catch (e: Exception) { /* keep saved/default location */ }
}

@Composable
fun NoorApp() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    remember { currentTheme = THEMES[store.themeIndex.coerceIn(0, THEMES.lastIndex)]; store.applyPrayerSettings(); true }
    var tab by remember { mutableIntStateOf(0) }
    var weather by remember { mutableStateOf<Weather?>(null) }
    LaunchedEffect(Unit) {
        // Weather API when online; silently falls back to time-based sky offline
        if (!store.weatherOn) return@LaunchedEffect
        thread {
            try {
                val (lat, lng) = store.location()
                val json = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng" +
                        "&current=temperature_2m,weather_code,cloud_cover"
                ).readText()
                fun num(field: String): Double =
                    Regex("\"$field\":\\s*([0-9.\\-]+)").find(json)?.groupValues?.get(1)?.toDouble() ?: 0.0
                weather = Weather(num("temperature_2m"), num("weather_code").toInt(), num("cloud_cover").toInt())
            } catch (e: Exception) { weather = null }
        }
    }
    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Card, primary = Green)) {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            0 -> TodayScreen(store, weather)
                            1 -> CalendarScreen(store)
                            2 -> QazaScreen(store)
                            else -> SettingsScreen(store)
                        }
                    }
                }
                // Floating nav bar (PingChat style, icons)
                Row(
                    Modifier.align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Card.copy(alpha = 0.95f))
                        .border(1.dp, Green.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                        .padding(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NavIcon(0, tab) { tab = 0 }
                    NavIcon(1, tab) { tab = 1 }
                    NavIcon(2, tab) { tab = 2 }
                    NavIcon(3, tab) { tab = 3 }
                }
            }
        }
    }
}

@Composable
fun NavIcon(index: Int, tab: Int, onClick: () -> Unit) {
    val selected = index == tab
    Box(
        Modifier.size(width = 54.dp, height = 44.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Green else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(24.dp)) {
            val c = if (selected) OnAccent else Muted
            val sw = 2.1.dp.toPx()
            when (index) {
                0 -> { // home
                    drawLine(c, Offset(size.width * .15f, size.height * .48f), Offset(size.width * .5f, size.height * .14f), sw, StrokeCap.Round)
                    drawLine(c, Offset(size.width * .5f, size.height * .14f), Offset(size.width * .85f, size.height * .48f), sw, StrokeCap.Round)
                    drawLine(c, Offset(size.width * .26f, size.height * .4f), Offset(size.width * .26f, size.height * .86f), sw, StrokeCap.Round)
                    drawLine(c, Offset(size.width * .74f, size.height * .4f), Offset(size.width * .74f, size.height * .86f), sw, StrokeCap.Round)
                    drawLine(c, Offset(size.width * .26f, size.height * .86f), Offset(size.width * .74f, size.height * .86f), sw, StrokeCap.Round)
                }
                1 -> { // calendar
                    drawRoundRect(c, Offset(size.width * .1f, size.height * .18f),
                        Size(size.width * .8f, size.height * .7f),
                        androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                        style = Stroke(sw))
                    drawLine(c, Offset(size.width * .1f, size.height * .38f), Offset(size.width * .9f, size.height * .38f), sw)
                    drawLine(c, Offset(size.width * .32f, size.height * .08f), Offset(size.width * .32f, size.height * .26f), sw, StrokeCap.Round)
                    drawLine(c, Offset(size.width * .68f, size.height * .08f), Offset(size.width * .68f, size.height * .26f), sw, StrokeCap.Round)
                }
                3 -> { // settings gear
                    drawCircle(c, radius = size.width * .17f, center = center, style = Stroke(sw))
                    for (i in 0 until 8) {
                        val a = Math.toRadians(i * 45.0)
                        drawLine(c,
                            Offset(center.x + (size.width * .30f * cos(a)).toFloat(), center.y + (size.width * .30f * sin(a)).toFloat()),
                            Offset(center.x + (size.width * .42f * cos(a)).toFloat(), center.y + (size.width * .42f * sin(a)).toFloat()),
                            sw, StrokeCap.Round)
                    }
                }
                else -> { // crescent
                    drawCircle(c, radius = size.width * .36f, center = Offset(size.width * .44f, size.height * .52f))
                    drawCircle(if (selected) Green else Card, radius = size.width * .31f,
                        center = Offset(size.width * .62f, size.height * .38f))
                }
            }
        }
    }
}


/** End time of each waqt: Fajr ends at sunrise, others at next waqt, Isha at next Fajr. */
fun waqtEnds(date: LocalDate, lat: Double, lng: Double, times: List<LocalTime>): List<LocalDateTime> {
    val sunrise = PrayerTimes.sunriseTime(date, lat, lng)
    val nextFajr = PrayerTimes.forDate(date.plusDays(1), lat, lng)[0]
    return listOf(
        LocalDateTime.of(date, sunrise),
        LocalDateTime.of(date, times[2]),
        LocalDateTime.of(date, times[3]),
        LocalDateTime.of(date, times[4]),
        LocalDateTime.of(date.plusDays(1), nextFajr)
    )
}

data class Missed(val date: LocalDate, val waqt: Waqt, val start: LocalTime)

/** Prayers whose time has passed without Done, from tracking start onwards. */
fun missedInMonth(store: Store, month: YearMonth): List<Missed> {
    val (lat, lng) = store.location()
    val now = LocalDateTime.now()
    val startMs = store.trackingStart()
    val result = mutableListOf<Missed>()
    var date = month.atDay(1)
    val last = month.atEndOfMonth()
    while (!date.isAfter(last) && !date.isAfter(now.toLocalDate())) {
        val times = PrayerTimes.forDate(date, lat, lng)
        val ends = waqtEnds(date, lat, lng, times)
        WAQTS.forEachIndexed { i, w ->
            val endMs = ends[i].atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (ends[i].isBefore(now) && endMs > startMs && !store.isDone(date, w.key)) {
                result.add(Missed(date, w, times[i]))
            }
        }
        date = date.plusDays(1)
    }
    return result.sortedByDescending { it.date }
}

data class MonthStats(val done: Int, val missed: Int, val madeUp: Int, val percent: Int)

fun monthStats(store: Store, month: YearMonth): MonthStats {
    val missedList = missedInMonth(store, month)
    val madeUp = missedList.count { store.isMadeUp(it.date, it.waqt.key) }
    var done = 0
    var date = month.atDay(1)
    val last = minOf(month.atEndOfMonth(), LocalDate.now())
    while (!date.isAfter(last)) { done += store.countOn(date); date = date.plusDays(1) }
    val total = done + missedList.size
    return MonthStats(done, missedList.size, madeUp, if (total == 0) 0 else done * 100 / total)
}

val AYAT_REFS = listOf(
    "94:5" to "Surah Ash-Sharh · 94:5", "94:6" to "Surah Ash-Sharh · 94:6",
    "2:286" to "Surah Al-Baqarah · 2:286", "65:3" to "Surah At-Talaq · 65:3",
    "3:139" to "Surah Aal-e-Imran · 3:139", "13:28" to "Surah Ar-Ra'd · 13:28",
    "2:152" to "Surah Al-Baqarah · 2:152", "40:60" to "Surah Ghafir · 40:60",
    "14:7" to "Surah Ibrahim · 14:7", "29:69" to "Surah Al-Ankabut · 29:69",
    "20:114" to "Surah Ta-Ha · 20:114", "2:45" to "Surah Al-Baqarah · 2:45",
    "3:160" to "Surah Aal-e-Imran · 3:160", "8:46" to "Surah Al-Anfal · 8:46",
    "39:53" to "Surah Az-Zumar · 39:53", "2:186" to "Surah Al-Baqarah · 2:186",
    "4:103" to "Surah An-Nisa · 4:103", "11:115" to "Surah Hud · 11:115",
    "16:97" to "Surah An-Nahl · 16:97", "57:4" to "Surah Al-Hadid · 57:4"
)

fun unescapeJson(t: String): String {
    val sb = StringBuilder()
    var i = 0
    while (i < t.length) {
        if (t[i] == '\\' && i + 1 < t.length) {
            when (t[i + 1]) {
                'u' -> { sb.append(t.substring(i + 2, i + 6).toInt(16).toChar()); i += 6 }
                'n' -> { sb.append('\n'); i += 2 }
                else -> { sb.append(t[i + 1]); i += 2 }
            }
        } else { sb.append(t[i]); i++ }
    }
    return sb.toString()
}

@Composable
fun TodayScreen(store: Store, weather: Weather?) {
    val today = LocalDate.now()
    var refresh by remember { mutableIntStateOf(0) }
    val doneCount = remember(refresh) { store.countOn(today) }
    val now = LocalTime.now()
    val (lat, lng) = store.location()
    val times = remember(today, lat, lng) { PrayerTimes.forDate(today, lat, lng) }
    val currentIdx = times.indexOfLast { it <= now }
    val ends = remember(today, lat, lng) { waqtEnds(today, lat, lng, times) }
    fun locked(i: Int) = LocalDateTime.now().isAfter(ends[i])

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Sky + city header
        var showSupport by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth().height(215.dp)) {
            SkyBackground(weather, times)
            Box(
                Modifier.fillMaxWidth().height(100.dp).align(Alignment.BottomCenter)
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color.Transparent, Bg)))
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")) +
                        (weather?.let { "  ·  ${it.temp.toInt()}°C" } ?: ""),
                    color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp
                )
                Text("Today's Prayer", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier.size(38.dp).clip(CircleShape)
                    .background(Card.copy(alpha = 0.75f))
                    .border(1.dp, Green.copy(alpha = 0.35f), CircleShape)
                    .clickable { showSupport = true },
                contentAlignment = Alignment.Center
            ) { Text("?", color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            }
        }
        if (showSupport) SupportSheet { showSupport = false }
        Column(
            Modifier.padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(14.dp))
            // Small dial: 5 waqt around a circle
            Box(Modifier.size(225.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 11.dp.toPx()
                    drawArc(
                        color = Color(0xFF1F4D3A), startAngle = -90f, sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    if (doneCount > 0) drawArc(
                        color = Green, startAngle = -90f, sweepAngle = 360f * doneCount / 5f,
                        useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$doneCount/5", color = TextMain, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    Text("completed", color = Muted, fontSize = 11.sp)
                    if (doneCount == 5) Text("Alhamdulillah", color = Gold, fontSize = 13.sp)
                }
                WAQTS.forEachIndexed { i, w ->
                    val angle = Math.toRadians(-90.0 + i * 72.0)
                    val r = 96.dp
                    val x = (r.value * cos(angle)).dp
                    val y = (r.value * sin(angle)).dp
                    val done = store.isDone(today, w.key)
                    Box(
                        Modifier.offset(x = x, y = y).size(50.dp).clip(CircleShape)
                            .background(if (done) Green else if (i == currentIdx) Color(0xFF1C4032) else Card)
                            .then(if (i == currentIdx && !done) Modifier.border(2.dp, Gold, CircleShape) else Modifier)
                            .clickable(enabled = done || !locked(i)) { store.setDone(today, w.key, !done); refresh++ },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (done) Text("✓", fontSize = 15.sp, color = Bg, fontWeight = FontWeight.Bold)
                            else WaqtIcon(w.key, Modifier.size(18.dp))
                            Text(w.name, fontSize = 9.sp, color = if (done) Bg else Muted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("${store.streak()} days", "streak", Gold, Modifier.weight(1f))
                StatCard("${store.monthPercent()}%", "this month", TextMain, Modifier.weight(1f))
                StatCard("${remember(refresh) { missedInMonth(store, YearMonth.now()).count { !store.isMadeUp(it.date, it.waqt.key) } }}", "qaza left", TextMain, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            val nextIdx = times.indexOfFirst { it > now }
            val next = if (nextIdx >= 0) nextIdx else 0
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WaqtIcon(WAQTS[next].key, Modifier.size(32.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Next prayer", color = Muted, fontSize = 11.sp)
                    Text(WAQTS[next].name, color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Text(formatTime(times[next]), color = Gold, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(12.dp))
            WAQTS.forEachIndexed { i, w ->
                val done = store.isDone(today, w.key)
                val isNow = i == currentIdx && !locked(i)
                val missed = !done && locked(i)
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isNow) Color(0xFF1D4032) else Card)
                        .then(
                            when {
                                isNow -> Modifier.border(1.dp, Gold, RoundedCornerShape(14.dp))
                                done -> Modifier.border(0.dp, Color.Transparent)
                                else -> Modifier
                            }
                        )
                        .clickable(enabled = done || !locked(i)) { store.setDone(today, w.key, !done); refresh++ }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (done) Box(Modifier.width(4.dp).height(34.dp).clip(RoundedCornerShape(2.dp)).background(Green))
                    else Spacer(Modifier.width(4.dp))
                    Spacer(Modifier.width(10.dp))
                    WaqtIcon(w.key, Modifier.size(23.dp))
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(w.name, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            if (isNow) {
                                Spacer(Modifier.width(7.dp))
                                Text("NOW", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Text(
                            formatTime(times[i]) + " \u2192 " + formatTime(ends[i].toLocalTime()),
                            color = Muted, fontSize = 11.sp
                        )
                    }
                    when {
                        done -> Box(
                            Modifier.clip(RoundedCornerShape(999.dp)).background(Green)
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) { Text("\u2713 Done", color = Bg, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
                        missed -> Box(
                            Modifier.clip(RoundedCornerShape(999.dp))
                                .border(1.dp, Color(0xFFE06C5B), RoundedCornerShape(999.dp))
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) { Text("Missed", color = Color(0xFFE06C5B), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        isNow -> Box(
                            Modifier.clip(RoundedCornerShape(999.dp))
                                .border(1.5.dp, Green, RoundedCornerShape(999.dp))
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) { Text("Mark done", color = Green, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
                        else -> Text(formatTime(times[i]), color = Muted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
fun StatCard(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Card).padding(11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Muted, fontSize = 10.sp)
    }
}

@Composable
fun CalendarScreen(store: Store) {
    val today = LocalDate.now()
    var refresh by remember { mutableIntStateOf(0) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(today) }
    var ayat by remember {
        mutableStateOf(
            store.cachedAyat() ?: listOf(
                "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
                "So, surely with hardship comes ease.",
                "নিশ্চয়ই কষ্টের সাথে স্বস্তি রয়েছে।",
                "Surah Ash-Sharh · 94:5"
            )
        )
    }
    LaunchedEffect(Unit) {
        // Online: fetch today's ayat and cache it. Offline: old loaded ayat stays.
        thread {
            try {
                val (ref, name) = AYAT_REFS[today.dayOfYear % AYAT_REFS.size]
                val json = URL(
                    "https://api.alquran.cloud/v1/ayah/$ref/editions/quran-uthmani,en.asad,bn.bengali"
                ).readText()
                val texts = Regex("\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
                    .findAll(json).map { unescapeJson(it.groupValues[1]) }.toList()
                if (texts.size >= 3) {
                    val parts = listOf(texts[0], texts[1], texts[2], name)
                    store.saveAyat(parts)
                    ayat = parts
                }
            } catch (e: Exception) { /* offline: keep old loaded ayat */ }
        }
    }
    val stats = remember(refresh, month) { monthStats(store, month) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = Muted, fontSize = 12.sp)
                Text("Calendar", color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            MonthNavButton("‹") { month = month.minusMonths(1) }
            Spacer(Modifier.width(6.dp))
            MonthNavButton("›") { if (month < YearMonth.now()) month = month.plusMonths(1) }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("${store.streak()}", "day streak", Gold, Modifier.weight(1f))
            StatCard("${stats.percent}%", "this month", TextMain, Modifier.weight(1f))
            StatCard("${stats.done}/${stats.done + stats.missed}", "prayers", TextMain, Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Text(it, color = Muted, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val firstDow = month.atDay(1).dayOfWeek.value % 7
        val days = month.lengthOfMonth()
        val cells = firstDow + days
        for (rowStart in 0 until cells step 7) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (c in rowStart until rowStart + 7) {
                    val d = c - firstDow + 1
                    if (d < 1 || d > days) {
                        Spacer(Modifier.size(40.dp))
                    } else {
                        val date = month.atDay(d)
                        val count = remember(refresh, date) { store.countOn(date) }
                        val bg = when {
                            date.isAfter(today) -> Color(0xFF142A21)
                            count == 5 -> Green
                            count > 0 -> Gold
                            date == today -> Card
                            else -> Color(0xFF5A2E2E)
                        }
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(bg)
                                .then(
                                    when {
                                        date == today -> Modifier.border(2.dp, Green, RoundedCornerShape(12.dp))
                                        date == selected -> Modifier.border(1.5.dp, Gold, RoundedCornerShape(12.dp))
                                        else -> Modifier
                                    }
                                )
                                .clickable(enabled = !date.isAfter(today)) { selected = date },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$d",
                                color = if (!date.isAfter(today) && count > 0) Bg
                                    else if (date.isAfter(today)) Color(0xFF5A7A6A) else TextMain,
                                fontSize = 12.sp,
                                fontWeight = if (date == today) FontWeight.ExtraBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        // Selected day detail
        val (lat, lng) = store.location()
        val selTimes = remember(selected, lat, lng) { PrayerTimes.forDate(selected, lat, lng) }
        val selEnds = remember(selected, lat, lng) { waqtEnds(selected, lat, lng, selTimes) }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                    color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text("${store.countOn(selected)}/5", color = Gold, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WAQTS.forEachIndexed { i, w ->
                    val done = store.isDone(selected, w.key)
                    val lockedDay = LocalDateTime.now().isAfter(selEnds[i])
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (done) Green else Bg)
                            .then(if (!done && !lockedDay) Modifier.border(1.dp, Gold, RoundedCornerShape(10.dp)) else Modifier)
                            .clickable(enabled = done || !lockedDay) {
                                store.setDone(selected, w.key, !done); refresh++
                            }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (done) Text("✓", color = Bg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        else WaqtIcon(w.key, Modifier.size(16.dp))
                        Text(w.name, color = if (done) Bg else Muted, fontSize = 10.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Tap a waqt to change · tap a day above to see it here", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))
        // Ayat of the day
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF1D3A6E), Color(0xFF123528))))
                .border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("✦ AYAT OF THE DAY ✦", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(ayat[0], color = TextMain, fontSize = 22.sp, lineHeight = 40.sp)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.width(44.dp).height(2.dp).clip(RoundedCornerShape(2.dp)).background(Gold))
            Spacer(Modifier.height(10.dp))
            Text("\"" + ayat[1] + "\"", color = Color(0xFFD8ECDF), fontSize = 12.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(4.dp))
            Text("\"" + ayat[2] + "\"", color = TextMain, fontSize = 13.sp, lineHeight = 21.sp)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.clip(RoundedCornerShape(999.dp)).background(Gold.copy(alpha = 0.16f))
                    .padding(horizontal = 13.dp, vertical = 5.dp)
            ) { Text(ayat[3], color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
fun MonthNavButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(32.dp).clip(CircleShape).background(Card).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Text(label, color = TextMain, fontSize = 16.sp) }
}

@Composable
fun QazaScreen(store: Store) {
    var refresh by remember { mutableIntStateOf(0) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    val missedList = remember(refresh, month) { missedInMonth(store, month) }
    val stats = remember(refresh, month) { monthStats(store, month) }
    val prevStats = remember(refresh, month) { monthStats(store, month.minusMonths(1)) }
    val pending = missedList.count { !store.isMadeUp(it.date, it.waqt.key) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Monthly missed record", color = Muted, fontSize = 12.sp)
                Text("Qaza", color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            MonthNavButton("‹") { month = month.minusMonths(1) }
            Spacer(Modifier.width(6.dp))
            Text(month.format(DateTimeFormatter.ofPattern("MMM yyyy")), color = TextMain,
                fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            MonthNavButton("›") { if (month < YearMonth.now()) month = month.plusMonths(1) }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WAQTS.forEach { w ->
                val count = missedList.count { it.waqt.key == w.key }
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Card)
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WaqtIcon(w.key, Modifier.size(17.dp))
                    Text("$count", color = if (count > 0) Gold else TextMain,
                        fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(w.name, color = Muted, fontSize = 9.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val mostMissed = WAQTS.maxByOrNull { w -> missedList.count { it.waqt.key == w.key } }
        Text(
            "This month: ${missedList.size} missed · $pending pending" +
                (if (missedList.isNotEmpty() && mostMissed != null) " · most missed: ${mostMissed.name}" else ""),
            color = Muted, fontSize = 12.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(16.dp))
        Text("Missed this month", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        if (missedList.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Alhamdulillah", color = Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("No missed prayers this month.", color = Muted, fontSize = 12.sp)
            }
        }
        missedList.forEach { m ->
            val madeUp = store.isMadeUp(m.date, m.waqt.key)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Card)
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WaqtIcon(m.waqt.key, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.waqt.name, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        m.date.format(DateTimeFormatter.ofPattern("EEE d MMM")) + " · " + formatTime(m.start),
                        color = Muted, fontSize = 11.sp
                    )
                }
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp))
                        .then(if (madeUp) Modifier.background(Green)
                              else Modifier.border(1.dp, Gold, RoundedCornerShape(999.dp)))
                        .clickable { store.setMadeUp(m.date, m.waqt.key, !madeUp); refresh++ }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        if (madeUp) "✓ made up" else "pending",
                        color = if (madeUp) Bg else Gold,
                        fontSize = 11.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(7.dp))
        }
        Spacer(Modifier.height(12.dp))
        // Monthly report
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Card, Color(0xFF10281E))))
                .border(1.dp, Gold.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("MONTHLY REPORT", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            Text("${stats.percent}%", color = Green, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
            Text("prayers on time", color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StatCard("${stats.done}", "prayed", Green, Modifier.weight(1f))
                StatCard("${stats.missed}", "missed", Gold, Modifier.weight(1f))
                StatCard("${stats.madeUp}", "made up", TextMain, Modifier.weight(1f))
                StatCard("${store.streak()}", "best streak", TextMain, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            val best = WAQTS.minByOrNull { w -> missedList.count { it.waqt.key == w.key } }
            Column(Modifier.fillMaxWidth()) {
                if (best != null) Text(
                    "✓  Best waqt: ${best.name}" +
                        if (missedList.none { it.waqt.key == best.key }) " — never missed" else "",
                    color = TextMain, fontSize = 12.sp, lineHeight = 22.sp
                )
                if (missedList.isNotEmpty() && mostMissed != null) Text(
                    "◐  Most missed: ${mostMissed.name} — ${missedList.count { it.waqt.key == mostMissed.key }} times",
                    color = TextMain, fontSize = 12.sp, lineHeight = 22.sp
                )
                Text(
                    "↑  Last month ${prevStats.percent}% → this month ${stats.percent}%",
                    color = TextMain, fontSize = 12.sp, lineHeight = 22.sp
                )
            }
        }
        Spacer(Modifier.height(96.dp))
    }
}


@Composable
fun SupportSheet(onClose: () -> Unit) {
    val context = LocalContext.current
    fun open(url: String) {
        try {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
            )
        } catch (e: Exception) { /* no app to open link */ }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.padding(horizontal = 28.dp).fillMaxWidth()
                .clip(RoundedCornerShape(20.dp)).background(Card)
                .clickable(enabled = false) {}
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(Bg),
                contentAlignment = Alignment.Center
            ) { WaqtIcon("isha", Modifier.size(30.dp)) }
            Spacer(Modifier.height(12.dp))
            Text("Support", color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Problem or suggestion?\nMessage the developer directly.",
                color = Muted, fontSize = 12.sp, lineHeight = 18.sp
            )
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF25D366))
                    .clickable { open("https://wa.me/hasibulxyz") }
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("WhatsApp", color = Color(0xFF06281A), fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("›", color = Color(0xFF06281A), fontSize = 16.sp)
            }
            Spacer(Modifier.height(9.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF229ED9))
                    .clickable { open("https://t.me/hasibulxyz") }
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Telegram", color = Color.White, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("›", color = Color.White, fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun SettingToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMain, fontSize = 13.sp)
            if (subtitle.isNotEmpty()) Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = Green,
                uncheckedThumbColor = Muted, uncheckedTrackColor = Card
            )
        )
    }
}

@Composable
fun SettingsScreen(store: Store) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    fun changed() { refresh++; PrayerAlarms.scheduleAll(context) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        Text("Noor · prayer tracker", color = Muted, fontSize = 12.sp)
        Text("Settings", color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Bold)

        Spacer(Modifier.height(18.dp))
        Text("THEME", color = Green, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        Text("Customize theme", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))
        for (rowStart in THEMES.indices step 2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in rowStart until minOf(rowStart + 2, THEMES.size)) {
                    val theme = THEMES[i]
                    val selected = store.themeIndex == i
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                            .background(theme.bg)
                            .border(
                                if (selected) 2.dp else 1.dp,
                                if (selected) Green else theme.muted.copy(alpha = 0.4f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                store.themeIndex = i
                                currentTheme = theme
                                refresh++
                            }
                            .padding(10.dp)
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(58.dp)
                                .clip(RoundedCornerShape(11.dp)).background(theme.card)
                        ) {
                            Box(
                                Modifier.align(Alignment.BottomStart).padding(8.dp)
                                    .clip(RoundedCornerShape(999.dp)).background(theme.accent)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("✓ Done", color = theme.onAccent, fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(theme.name, color = theme.text, fontSize = 12.sp,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (selected) Text("✓", color = Green, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(theme.bg, theme.card, theme.accent, theme.gold).forEach { c ->
                                Box(Modifier.size(16.dp).clip(CircleShape).background(c)
                                    .border(1.dp, theme.muted.copy(alpha = 0.4f), CircleShape))
                            }
                        }
                    }
                }
                if (rowStart + 1 >= THEMES.size) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(8.dp))
        Text("NOTIFICATIONS", color = Green, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(horizontal = 15.dp)) {
            SettingToggle("Prayer notifications", "Popup at waqt time with Done / Skip",
                store.notificationsOn) { store.notificationsOn = it; changed() }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Muted.copy(alpha = 0.2f)))
            SettingToggle("Remind before waqt", "10 minutes early",
                store.remindBefore) { store.remindBefore = it; changed() }
        }

        Spacer(Modifier.height(16.dp))
        Text("PRAYER TIMES", color = Green, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(horizontal = 15.dp)) {
            val (lat, lng) = store.location()
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Location", color = TextMain, fontSize = 13.sp)
                    Text(String.format("%.3f, %.3f · auto", lat, lng), color = Muted, fontSize = 11.sp)
                }
                Text("Update", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { updateLocation(context); refresh++ }
                        .padding(6.dp))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Muted.copy(alpha = 0.2f)))
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Asr calculation", color = TextMain, fontSize = 13.sp, modifier = Modifier.weight(1f))
                listOf(true to "Hanafi", false to "Shafi").forEach { (value, label) ->
                    Box(
                        Modifier.clip(RoundedCornerShape(999.dp))
                            .background(if (store.asrHanafi == value) Green else Bg)
                            .clickable {
                                store.asrHanafi = value; store.applyPrayerSettings(); changed()
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(label, color = if (store.asrHanafi == value) OnAccent else Muted,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(6.dp))
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Muted.copy(alpha = 0.2f)))
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Text("Calculation method", color = TextMain, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                val methods = listOf("Karachi", "Muslim World League", "ISNA", "Egypt", "Makkah")
                methods.forEachIndexed { i, name ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (store.methodIndex == i) Bg else Color.Transparent)
                            .clickable {
                                store.methodIndex = i; store.applyPrayerSettings(); changed()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(name, color = TextMain, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        if (store.methodIndex == i)
                            Text("✓", color = Green, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("APP", color = Green, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(horizontal = 15.dp)) {
            SettingToggle("Weather in header", "Live sky when online",
                store.weatherOn) { store.weatherOn = it; refresh++ }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Muted.copy(alpha = 0.2f)))
            SettingToggle("Monthly report notification", "On the 1st of every month",
                store.reportNotification) { store.reportNotification = it; changed() }
        }
        Spacer(Modifier.height(96.dp))
    }
}

/** Realistic sky + city. Sun moves east→west along a fixed arc line by time.
 *  With weather data (online) clouds/rain show; offline it is purely time-based. */
@Composable
fun SkyBackground(weather: Weather?, times: List<LocalTime>) {
    val now = LocalTime.now()
    val hourFloat = now.hour + now.minute / 60f
    val sunrise = times[0].hour + times[0].minute / 60f - 1.2f
    val sunset = times[3].hour + times[3].minute / 60f
    val rainy = weather != null && weather.code in 51..67 || weather != null && weather.code in 80..82
    val cloudy = (weather?.cloud ?: 0) > 45
    val (top, bottom) = when {
        rainy -> Color(0xFF33414E) to Color(0xFF5A6B78)
        hourFloat < sunrise - 0.5f -> Color(0xFF060D18) to Color(0xFF12263A)
        hourFloat < sunrise + 1f -> Color(0xFF2B3A5E) to Color(0xFFE88B4A)
        hourFloat < 11f -> Color(0xFF3E7CB1) to Color(0xFFBFE3F0)
        hourFloat < 15f -> Color(0xFF2F6FB4) to Color(0xFFD6EEF7)
        hourFloat < sunset - 1f -> Color(0xFF4A6FA5) to Color(0xFFF2C879)
        hourFloat < sunset + 0.6f -> Color(0xFF3A2E5E) to Color(0xFFE86A4A)
        else -> Color(0xFF060D18) to Color(0xFF12263A)
    }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(top, bottom)))
        val horizon = size.height * 0.97f
        val cx = size.width / 2
        val cy = horizon
        val rx = size.width * 0.44f
        val ry = size.height * 0.72f
        // Fixed arc line the sun travels along
        drawArc(
            color = Color(0xFFFFE7AA).copy(alpha = 0.55f),
            startAngle = 180f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(cx - rx, cy - ry), size = Size(rx * 2, ry * 2),
            style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 7f)))
        )
        val isDay = hourFloat in sunrise..sunset
        if (isDay && !rainy) {
            val t = ((hourFloat - sunrise) / (sunset - sunrise)).coerceIn(0f, 1f)
            val angle = Math.PI * (1 - t)
            val sunX = cx + (rx * cos(angle)).toFloat()
            val sunY = cy - (ry * sin(angle)).toFloat()
            drawCircle(Color(0xFFFFD76A).copy(alpha = 0.28f), radius = 42.dp.toPx(), center = Offset(sunX, sunY))
            drawCircle(Color(0xFFFFE29A).copy(alpha = 0.5f), radius = 27.dp.toPx(), center = Offset(sunX, sunY))
            drawCircle(Color(0xFFFFC93C), radius = 17.dp.toPx(), center = Offset(sunX, sunY))
        } else if (!isDay) {
            val moonX = size.width * 0.82f
            val moonY = size.height * 0.3f
            drawCircle(Color(0xFFF4F1DE), radius = 15.dp.toPx(), center = Offset(moonX, moonY))
            drawCircle(top, radius = 12.5.dp.toPx(), center = Offset(moonX + 7.dp.toPx(), moonY - 4.dp.toPx()))
            listOf(0.1f to 0.18f, 0.28f to 0.34f, 0.52f to 0.14f, 0.66f to 0.4f, 0.18f to 0.52f, 0.9f to 0.55f)
                .forEach { (fx, fy) ->
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = 1.5.dp.toPx(),
                        center = Offset(size.width * fx, size.height * fy))
                }
        }
        if (cloudy || rainy) {
            val cloudColor = Color.White.copy(alpha = if (rainy) 0.35f else 0.55f)
            listOf(0.22f to 0.3f, 0.55f to 0.2f, 0.8f to 0.36f).forEach { (fx, fy) ->
                drawOval(cloudColor, topLeft = Offset(size.width * fx - 42.dp.toPx(), size.height * fy),
                    size = Size(84.dp.toPx(), 24.dp.toPx()))
                drawOval(cloudColor, topLeft = Offset(size.width * fx - 26.dp.toPx(), size.height * fy - 10.dp.toPx()),
                    size = Size(52.dp.toPx(), 22.dp.toPx()))
            }
        }
        if (rainy) {
            for (i in 0 until 46) {
                val x = size.width * ((i * 37 % 100) / 100f)
                val y = size.height * (0.35f + (i * 53 % 55) / 100f)
                drawLine(
                    Color(0xFFBFE3F0).copy(alpha = 0.65f),
                    Offset(x, y), Offset(x - 3.dp.toPx(), y + 11.dp.toPx()),
                    strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round
                )
            }
        }
        // City skyline with mosque dome + minaret
        val silhouette = Color(0xFF0B1A24)
        val buildings = listOf(
            0.00f to 0.16f, 0.07f to 0.26f, 0.15f to 0.15f, 0.22f to 0.32f,
            0.31f to 0.19f, 0.39f to 0.27f, 0.56f to 0.34f, 0.66f to 0.2f,
            0.74f to 0.29f, 0.83f to 0.16f, 0.91f to 0.24f
        )
        buildings.forEach { (fx, fh) ->
            val bw = size.width * 0.085f
            val bh = size.height * fh
            drawRect(silhouette, topLeft = Offset(size.width * fx, horizon - bh),
                size = Size(bw, bh + size.height * 0.05f))
            for (wy in 0..3) for (wx in 0..1) {
                if ((fx * 100 + wy * 7 + wx * 13).toInt() % 3 == 0) {
                    drawRect(
                        Color(0xFFFFD76A).copy(alpha = 0.9f),
                        topLeft = Offset(size.width * fx + bw * (0.2f + wx * 0.4f),
                            horizon - bh + bh * (0.15f + wy * 0.2f)),
                        size = Size(3.5.dp.toPx(), 4.5.dp.toPx())
                    )
                }
            }
        }
        val mosqueX = size.width * 0.5f
        val domeBase = horizon - size.height * 0.14f
        drawRect(silhouette, topLeft = Offset(mosqueX - size.width * 0.075f, domeBase),
            size = Size(size.width * 0.15f, size.height * 0.2f))
        drawArc(silhouette, startAngle = 180f, sweepAngle = 180f, useCenter = true,
            topLeft = Offset(mosqueX - size.width * 0.058f, domeBase - size.height * 0.11f),
            size = Size(size.width * 0.116f, size.height * 0.22f))
        drawRect(silhouette, topLeft = Offset(mosqueX - 1.2.dp.toPx(), domeBase - size.height * 0.16f),
            size = Size(2.4.dp.toPx(), size.height * 0.06f))
        val minaretX = mosqueX + size.width * 0.11f
        drawRect(silhouette, topLeft = Offset(minaretX, horizon - size.height * 0.4f),
            size = Size(size.width * 0.02f, size.height * 0.46f))
        drawArc(silhouette, startAngle = 180f, sweepAngle = 180f, useCenter = true,
            topLeft = Offset(minaretX - size.width * 0.011f, horizon - size.height * 0.45f),
            size = Size(size.width * 0.042f, size.height * 0.1f))
    }
}

/** Original vector icons drawn in code — no emoji. */
@Composable
fun WaqtIcon(key: String, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val gold = Color(0xFFF5C542)
        val cx = size.width / 2
        when (key) {
            "fajr", "maghrib" -> {
                val cy = size.height * 0.62f
                drawArc(gold, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                    topLeft = Offset(cx - size.width * 0.28f, cy - size.height * 0.28f),
                    size = Size(size.width * 0.56f, size.height * 0.56f))
                drawLine(gold, Offset(size.width * 0.12f, cy + 2.dp.toPx()),
                    Offset(size.width * 0.88f, cy + 2.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                val up = key == "fajr"
                val ay = if (up) size.height * 0.14f else size.height * 0.30f
                val dir = if (up) 1f else -1f
                drawLine(gold, Offset(cx, ay + dir * 6.dp.toPx()), Offset(cx, ay - dir * 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(gold, Offset(cx - 4.dp.toPx(), ay + dir * 2.dp.toPx()), Offset(cx, ay - dir * 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(gold, Offset(cx + 4.dp.toPx(), ay + dir * 2.dp.toPx()), Offset(cx, ay - dir * 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            "dhuhr", "asr" -> {
                val cy = size.height * (if (key == "dhuhr") 0.5f else 0.58f)
                val color = if (key == "dhuhr") gold else Color(0xFFF2994A)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val r1 = size.width * 0.30f; val r2 = size.width * 0.44f
                    drawLine(color,
                        Offset(cx + (r1 * cos(a)).toFloat(), cy + (r1 * sin(a)).toFloat()),
                        Offset(cx + (r2 * cos(a)).toFloat(), cy + (r2 * sin(a)).toFloat()),
                        strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
                drawCircle(color, radius = size.width * 0.24f, center = Offset(cx, cy))
            }
            else -> {
                drawCircle(Color(0xFFF4F1DE), radius = size.width * 0.34f,
                    center = Offset(cx - size.width * 0.06f, size.height * 0.5f))
                drawCircle(Card, radius = size.width * 0.30f,
                    center = Offset(cx + size.width * 0.10f, size.height * 0.38f))
                drawCircle(gold, radius = 2.2.dp.toPx(),
                    center = Offset(size.width * 0.80f, size.height * 0.24f))
            }
        }
    }
}
