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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.concurrent.thread
import kotlin.math.cos
import kotlin.math.sin

val Bg = Color(0xFF0F1F1A)
val Card = Color(0xFF17352A)
val Green = Color(0xFF2ECC8F)
val Gold = Color(0xFFF5C542)
val Muted = Color(0xFF9FC5B2)
val TextMain = Color(0xFFEEF5F1)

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
    fun location(): Pair<Double, Double> =
        prefs.getFloat("lat", 24.63f).toDouble() to prefs.getFloat("lng", 88.82f).toDouble()
    fun saveLocation(lat: Double, lng: Double) =
        prefs.edit().putFloat("lat", lat.toFloat()).putFloat("lng", lng.toFloat()).apply()
}

data class Weather(val temp: Double, val code: Int, val cloud: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val perms = mutableListOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = perms.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) ActivityCompat.requestPermissions(this, missing.toTypedArray(), 1)
        updateLocation(this)
        PrayerAlarms.scheduleAll(this)
        setContent { NoorApp() }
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
    } catch (e: Exception) { /* keep saved/default location */ }
}

@Composable
fun NoorApp() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var tab by remember { mutableIntStateOf(0) }
    var weather by remember { mutableStateOf<Weather?>(null) }
    LaunchedEffect(Unit) {
        // Weather API when online; silently falls back to time-based sky offline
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
                            else -> QazaScreen(store)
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
            val c = if (selected) Bg else Muted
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
                else -> { // crescent
                    drawCircle(c, radius = size.width * .36f, center = Offset(size.width * .44f, size.height * .52f))
                    drawCircle(if (selected) Green else Card, radius = size.width * .31f,
                        center = Offset(size.width * .62f, size.height * .38f))
                }
            }
        }
    }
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Sky + city header
        Box(Modifier.fillMaxWidth().height(190.dp)) {
            SkyBackground(weather, times)
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")) +
                        (weather?.let { "  ·  ${it.temp.toInt()}°C" } ?: ""),
                    color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp
                )
                Text("Today's Prayer", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
        }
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
                            .clickable { store.setDone(today, w.key, !done); refresh++ },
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
                StatCard("${WAQTS.sumOf { store.qazaOf(it.key) }}", "qaza left", TextMain, Modifier.weight(1f))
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
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(horizontal = 16.dp, vertical = 6.dp)) {
                WAQTS.forEachIndexed { i, w ->
                    val done = store.isDone(today, w.key)
                    Row(
                        Modifier.fillMaxWidth().clickable { store.setDone(today, w.key, !done); refresh++ }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WaqtIcon(w.key, Modifier.size(23.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(w.name, color = TextMain, fontSize = 15.sp)
                        Spacer(Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatTime(times[i]), color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            val endTime = if (i == 0) PrayerTimes.sunriseTime(today, lat, lng)
                                else if (i < 4) times[i + 1]
                                else times[0]
                            Text("ends " + formatTime(endTime), color = Muted, fontSize = 10.sp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Box(
                            Modifier.size(25.dp).clip(CircleShape)
                                .background(if (done) Green else Color(0xFF1F4D3A)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) Text("✓", color = Bg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (i < WAQTS.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1F4D3A)))
                }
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        Text(today.format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = Muted, fontSize = 12.sp)
        Text("Calendar", color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Text(it, color = Muted, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val firstDow = today.withDayOfMonth(1).dayOfWeek.value % 7
        val days = today.lengthOfMonth()
        val cells = firstDow + days
        for (rowStart in 0 until cells step 7) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (c in rowStart until rowStart + 7) {
                    val d = c - firstDow + 1
                    if (d < 1 || d > days) {
                        Spacer(Modifier.size(40.dp))
                    } else {
                        val date = today.withDayOfMonth(d)
                        val count = remember(refresh, d) { store.countOn(date) }
                        val bg = when {
                            date.isAfter(today) -> Color(0xFF142A21)
                            count == 5 -> Green
                            count > 0 -> Gold
                            else -> Color(0xFF5A2E2E)
                        }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(bg)
                                .then(if (date == today) Modifier.border(2.dp, Green, CircleShape) else Modifier)
                                .clickable(enabled = !date.isAfter(today)) {
                                    val target = count < 5
                                    WAQTS.forEach { store.setDone(date, it.key, target) }
                                    refresh++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$d",
                                color = if (count == 5 || (count > 0 && !date.isAfter(today))) Bg else TextMain,
                                fontSize = 12.sp,
                                fontWeight = if (date == today) FontWeight.ExtraBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text("Green = all 5 done · Gold = some done · Red = missed", color = Muted, fontSize = 11.sp)
        Text("Tap a day to fill or clear it.", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("This month", color = Muted, fontSize = 13.sp)
            Text("${store.monthPercent()}%", color = TextMain, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
fun QazaScreen(store: Store) {
    var refresh by remember { mutableIntStateOf(0) }
    val total = remember(refresh) { WAQTS.sumOf { store.qazaOf(it.key) } }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth()) {
            Text("Missed prayers", color = Muted, fontSize = 12.sp)
            Text("Qaza", color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(26.dp))
        Text("$total", color = Gold, fontSize = 58.sp, fontWeight = FontWeight.ExtraBold)
        Text("prayers left to make up", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(24.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(horizontal = 16.dp, vertical = 6.dp)) {
            WAQTS.forEachIndexed { i, w ->
                val count = store.qazaOf(w.key)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WaqtIcon(w.key, Modifier.size(23.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(w.name, color = TextMain, fontSize = 15.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "−", color = Muted, fontSize = 20.sp,
                        modifier = Modifier.clickable {
                            if (count > 0) { store.setQazaOf(w.key, count - 1); refresh++ }
                        }.padding(horizontal = 10.dp)
                    )
                    Text("$count", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        "+", color = Green, fontSize = 20.sp,
                        modifier = Modifier.clickable { store.setQazaOf(w.key, count + 1); refresh++ }
                            .padding(horizontal = 10.dp)
                    )
                }
                if (i < WAQTS.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1F4D3A)))
            }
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
