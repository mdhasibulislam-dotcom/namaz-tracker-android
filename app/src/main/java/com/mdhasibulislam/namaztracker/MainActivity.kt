package com.mdhasibulislam.namaztracker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

val Bg = Color(0xFF0F1F1A)
val Card = Color(0xFF17352A)
val Green = Color(0xFF2ECC8F)
val Gold = Color(0xFFF5C542)
val Muted = Color(0xFF9FC5B2)
val TextMain = Color(0xFFEEF5F1)

data class Waqt(val key: String, val name: String, val icon: String, val hour: Int, val minute: Int)

val WAQTS = listOf(
    Waqt("fajr", "ফজর", "🌅", 5, 15),
    Waqt("dhuhr", "যোহর", "☀️", 12, 5),
    Waqt("asr", "আসর", "🌤️", 15, 25),
    Waqt("maghrib", "মাগরিব", "🌇", 17, 20),
    Waqt("isha", "এশা", "🌙", 18, 45),
)

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("namaz", Context.MODE_PRIVATE)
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
        for (d in 1..today.dayOfMonth) {
            done += countOn(today.withDayOfMonth(d)); total += 5
        }
        return if (total == 0) 0 else done * 100 / total
    }
    var qaza: Int
        get() = prefs.getInt("qaza", 0)
        set(v) = prefs.edit().putInt("qaza", v.coerceAtLeast(0)).apply()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        PrayerAlarms.scheduleAll(this)
        setContent { NamazApp() }
    }
}

@Composable
fun NamazApp() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var tab by remember { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Card, primary = Green)) {
        Surface(Modifier.fillMaxSize(), color = Bg) {
          Box(Modifier.fillMaxSize()) {
            SkyBackground()
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        0 -> TodayScreen(store)
                        1 -> CalendarScreen(store)
                        else -> QazaScreen(store)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().background(Card).padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    listOf("আজ", "Calendar", "কাজা").forEachIndexed { i, label ->
                        Text(
                            label,
                            color = if (tab == i) Green else Muted,
                            fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clickable { tab = i }.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
            }
          }
        }
    }
}

@Composable
fun TodayScreen(store: Store) {
    val today = LocalDate.now()
    var refresh by remember { mutableIntStateOf(0) }
    val doneCount = remember(refresh) { store.countOn(today) }
    val now = LocalTime.now()
    val currentIdx = WAQTS.indexOfLast { LocalTime.of(it.hour, it.minute) <= now }

    Column(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
            color = Muted, fontSize = 13.sp
        )
        Text("আজকের নামাজ", color = TextMain, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        // Unique dial: 5 waqt around a circle, like the sun's journey
        Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 14.dp.toPx()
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
                Text("$doneCount/৫", color = TextMain, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                Text("ওয়াক্ত সম্পন্ন", color = Muted, fontSize = 12.sp)
                if (doneCount == 5) Text("আলহামদুলিল্লাহ", color = Gold, fontSize = 14.sp)
            }
            WAQTS.forEachIndexed { i, w ->
                val angle = Math.toRadians(-90.0 + i * 72.0)
                val r = 128.dp
                val x = (r.value * cos(angle)).dp
                val y = (r.value * sin(angle)).dp
                val done = store.isDone(today, w.key)
                Box(
                    Modifier.offset(x = x, y = y).size(56.dp).clip(CircleShape)
                        .background(if (done) Green else if (i == currentIdx) Color(0xFF1C4032) else Card)
                        .clickable { store.setDone(today, w.key, !done); refresh++ },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (done) Text("✓", fontSize = 16.sp, color = Bg, fontWeight = FontWeight.Bold)
                        else WaqtIcon(w.key, Modifier.size(20.dp))
                        Text(w.name, fontSize = 10.sp, color = if (done) Bg else Muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("ওয়াক্তে tap করলেই tick হবে", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("${store.streak()} দিন", "টানা streak", Gold, Modifier.weight(1f))
            StatCard("${store.monthPercent()}%", "এই মাসে", TextMain, Modifier.weight(1f))
            StatCard("${store.qaza}", "কাজা বাকি", TextMain, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        val nextIdx = WAQTS.indexOfFirst { LocalTime.of(it.hour, it.minute) > now }
        val next = if (nextIdx >= 0) WAQTS[nextIdx] else WAQTS[0]
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WaqtIcon(next.key, Modifier.size(34.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text("পরের ওয়াক্ত", color = Muted, fontSize = 12.sp)
                Text(next.name, color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            Text(
                String.format("%d:%02d", if (next.hour > 12) next.hour - 12 else next.hour, next.minute),
                color = Gold, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(18.dp)) {
            WAQTS.forEachIndexed { i, w ->
                val done = store.isDone(today, w.key)
                Row(
                    Modifier.fillMaxWidth().clickable { store.setDone(today, w.key, !done); refresh++ }
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WaqtIcon(w.key, Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(w.name, color = TextMain, fontSize = 16.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        String.format("%d:%02d", if (w.hour > 12) w.hour - 12 else w.hour, w.minute),
                        color = Muted, fontSize = 14.sp
                    )
                    Spacer(Modifier.width(14.dp))
                    Box(
                        Modifier.size(26.dp).clip(CircleShape)
                            .background(if (done) Green else Color(0xFF1F4D3A)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (done) Text("✓", color = Bg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (i < WAQTS.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1F4D3A)))
            }
        }
    }
}

@Composable
fun StatCard(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Card).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Muted, fontSize = 11.sp)
    }
}

@Composable
fun CalendarScreen(store: Store) {
    val today = LocalDate.now()
    var refresh by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("এই মাসের হিসাব", color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        val days = today.lengthOfMonth()
        for (rowStart in 1..days step 7) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (d in rowStart until minOf(rowStart + 7, days + 1)) {
                    val date = today.withDayOfMonth(d)
                    val count = remember(refresh) { store.countOn(date) }
                    val bg = when {
                        date.isAfter(today) -> Color(0xFF142A21)
                        count == 5 -> Green
                        count > 0 -> Gold
                        else -> Color(0xFF5A2E2E)
                    }
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(bg)
                            .clickable(enabled = !date.isAfter(today)) {
                                // tap cycles: fill all -> clear all
                                val target = count < 5
                                WAQTS.forEach { store.setDone(date, it.key, target) }
                                refresh++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$d", color = if (count == 5) Bg else TextMain, fontSize = 13.sp,
                            fontWeight = if (date == today) FontWeight.ExtraBold else FontWeight.Normal)
                    }
                }
                repeat(7 - minOf(7, days - rowStart + 1)) { Spacer(Modifier.size(40.dp)) }
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text("সবুজ = ৫ ওয়াক্তই · সোনালি = আংশিক · লাল = বাদ", color = Muted, fontSize = 12.sp)
        Text("কোনো দিনে tap করলে সেই দিন পূর্ণ/খালি হবে", color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun QazaScreen(store: Store) {
    var qaza by remember { mutableIntStateOf(store.qaza) }
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("কাজা নামাজ", color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text("$qaza", color = Gold, fontSize = 64.sp, fontWeight = FontWeight.ExtraBold)
        Text("ওয়াক্ত কাজা বাকি", color = Muted)
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { if (qaza > 0) { qaza--; store.qaza = qaza } },
            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Bg),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("এক ওয়াক্ত আদায় করলাম ✓", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { qaza++; store.qaza = qaza },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("কাজা যোগ করো +", color = Muted) }
    }
}

/** Real sun in the background: sky colour and sun position change with the actual time. */
@Composable
fun SkyBackground() {
    val now = LocalTime.now()
    val hourFloat = now.hour + now.minute / 60f
    // Sky gradient by time of day
    val (top, bottom) = when {
        hourFloat < 5f -> Color(0xFF060D18) to Color(0xFF0F1F1A)      // deep night
        hourFloat < 7f -> Color(0xFF2B3A5E) to Color(0xFFE88B4A)      // dawn
        hourFloat < 11f -> Color(0xFF3E7CB1) to Color(0xFFBFE3F0)     // morning
        hourFloat < 15f -> Color(0xFF2F6FB4) to Color(0xFFD6EEF7)     // midday
        hourFloat < 17.5f -> Color(0xFF4A6FA5) to Color(0xFFF2C879)   // afternoon
        hourFloat < 19f -> Color(0xFF3A2E5E) to Color(0xFFE86A4A)      // sunset
        else -> Color(0xFF060D18) to Color(0xFF0F1F1A)                // night
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(top, bottom))
            )
            val isDay = hourFloat in 5.5f..18.5f
            if (isDay) {
                // Sun travels on an arc: sunrise left, noon top, sunset right
                val t = (hourFloat - 5.5f) / 13f // 0..1 across the day
                val angle = Math.PI * (1 - t)
                val cx = size.width / 2
                val cy = size.height * 0.52f
                val rx = size.width * 0.42f
                val ry = size.height * 0.34f
                val sunX = cx + (rx * cos(angle)).toFloat()
                val sunY = cy - (ry * sin(angle)).toFloat()
                // glow
                drawCircle(Color(0xFFFFD76A).copy(alpha = 0.25f), radius = 70.dp.toPx(), center = Offset(sunX, sunY))
                drawCircle(Color(0xFFFFE29A).copy(alpha = 0.45f), radius = 46.dp.toPx(), center = Offset(sunX, sunY))
                drawCircle(Color(0xFFFFC93C), radius = 30.dp.toPx(), center = Offset(sunX, sunY))
            } else {
                // Moon + stars at night
                val moonX = size.width * 0.78f
                val moonY = size.height * 0.16f
                drawCircle(Color(0xFFF4F1DE), radius = 17.dp.toPx(), center = Offset(moonX, moonY))
                drawCircle(top, radius = 14.dp.toPx(), center = Offset(moonX + 8.dp.toPx(), moonY - 4.dp.toPx()))
                val starPositions = listOf(
                    0.12f to 0.08f, 0.3f to 0.15f, 0.55f to 0.06f, 0.68f to 0.22f,
                    0.2f to 0.28f, 0.45f to 0.2f, 0.88f to 0.3f, 0.08f to 0.4f
                )
                starPositions.forEach { (fx, fy) ->
                    drawCircle(Color.White.copy(alpha = 0.8f), radius = 1.8.dp.toPx(),
                        center = Offset(size.width * fx, size.height * fy))
                }
            }

            // City skyline silhouette: sun rises in the east (left) and sets in the west (right) over the city
            val horizon = size.height * 0.94f
            val silhouette = Color(0xFF122A3A)
            val buildings = listOf(
                0.00f to 0.10f, 0.07f to 0.16f, 0.15f to 0.09f, 0.22f to 0.20f,
                0.31f to 0.12f, 0.39f to 0.17f, 0.48f to 0.10f, 0.56f to 0.22f,
                0.66f to 0.13f, 0.74f to 0.18f, 0.83f to 0.10f, 0.91f to 0.15f
            )
            buildings.forEach { (fx, fh) ->
                val bw = size.width * 0.085f
                val bh = size.height * fh
                drawRect(silhouette, topLeft = Offset(size.width * fx, horizon - bh), size = Size(bw, bh + size.height * 0.06f))
                // lit windows
                for (wy in 0..3) for (wx in 0..1) {
                    if ((fx * 100 + wy * 7 + wx * 13).toInt() % 3 == 0) {
                        drawRect(
                            Color(0xFFFFD76A).copy(alpha = 0.85f),
                            topLeft = Offset(size.width * fx + bw * (0.2f + wx * 0.4f), horizon - bh + bh * (0.15f + wy * 0.2f)),
                            size = Size(4.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }
            }
            // Mosque dome + minaret in the middle of the city
            val mosqueX = size.width * 0.5f
            val domeBase = horizon - size.height * 0.10f
            drawRect(silhouette, topLeft = Offset(mosqueX - size.width * 0.09f, domeBase), size = Size(size.width * 0.18f, size.height * 0.16f))
            drawArc(silhouette, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(mosqueX - size.width * 0.07f, domeBase - size.height * 0.075f),
                size = Size(size.width * 0.14f, size.height * 0.15f))
            drawRect(silhouette, topLeft = Offset(mosqueX - 1.5.dp.toPx(), domeBase - size.height * 0.115f), size = Size(3.dp.toPx(), size.height * 0.045f))
            val minaretX = mosqueX + size.width * 0.13f
            drawRect(silhouette, topLeft = Offset(minaretX, horizon - size.height * 0.26f), size = Size(size.width * 0.022f, size.height * 0.32f))
            drawArc(silhouette, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(minaretX - size.width * 0.012f, horizon - size.height * 0.295f),
                size = Size(size.width * 0.046f, size.height * 0.07f))

        }
    }
}


/** Original vector icons drawn in code — no emoji. */
@Composable
fun WaqtIcon(key: String, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val gold = Color(0xFFF5C542)
        val cx = size.width / 2
        when (key) {
            "fajr", "maghrib" -> { // half sun over horizon + arrow up/down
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
            "dhuhr", "asr" -> { // full sun with rays (asr: lower, warmer)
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
            else -> { // isha: crescent moon + star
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
