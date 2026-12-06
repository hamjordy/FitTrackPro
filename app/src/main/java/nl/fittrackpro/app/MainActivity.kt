package nl.fittrackpro.app

import android.os.Bundle
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.fittrackpro.app.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FitTrackTheme { FitTrackApp() } }
    }
}

private data class TabItem(val label: String, val icon: ImageVector)

@Composable
private fun FitTrackApp() {
    val context = LocalContext.current
    var language by remember {
        mutableStateOf(context.getSharedPreferences("fittrack_profile", Context.MODE_PRIVATE).getString("app_language", "nl") ?: "nl")
    }
    val isEnglish = language == "en"
    val tabs = listOf(
        TabItem(if (isEnglish) "Home" else "Home", Icons.Default.Dashboard),
        TabItem(if (isEnglish) "Training" else "Training", Icons.Default.FitnessCenter),
        TabItem(if (isEnglish) "Activity" else "Activiteit", Icons.Default.DirectionsRun),
        TabItem(if (isEnglish) "Progress" else "Voortgang", Icons.Default.Insights),
        TabItem(if (isEnglish) "Profile" else "Profiel", Icons.Default.Person)
    )
    var selected by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = FitBackground,
        bottomBar = {
            NavigationBar(containerColor = FitSurface, contentColor = FitMuted) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FitLime,
                            selectedTextColor = FitLime,
                            indicatorColor = FitSurfaceAlt,
                            unselectedIconColor = FitMuted,
                            unselectedTextColor = FitMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        when (selected) {
            0 -> HomeScreen(Modifier.padding(padding), language) { selected = 2 }
            1 -> TrainingScreen(Modifier.padding(padding), language)
            2 -> ActivityScreen(Modifier.padding(padding), language)
            3 -> ProgressScreen(Modifier.padding(padding), language)
            else -> ProfileScreen(Modifier.padding(padding), language) { newLanguage ->
                language = newLanguage
                context.getSharedPreferences("fittrack_profile", Context.MODE_PRIVATE).edit().putString("app_language", newLanguage).apply()
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier, language: String = "nl", onStartActivity: () -> Unit = {}) {
    val isEnglish = language == "en"
    val context = LocalContext.current
    val weeklyGoalMinutes = context.getSharedPreferences("fittrack_profile", Context.MODE_PRIVATE)
        .getInt("weekly_goal_minutes", 150).coerceIn(30, 600)
    val activityStats = remember {
        val raw = context.getSharedPreferences("fittrack_activity", Context.MODE_PRIVATE)
            .getString("activity_history", "[]") ?: "[]"
        val array = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val weekStart = calendar.timeInMillis
        var distanceMeters = 0.0
        var durationSeconds = 0
        var count = 0
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            if (item.optLong("date") >= weekStart) {
                count++
                distanceMeters += item.optDouble("distanceMeters", 0.0)
                durationSeconds += item.optInt("durationSeconds", 0).coerceAtLeast(0)
            }
        }
        Triple(count, distanceMeters, durationSeconds)
    }
    val workoutCount = remember {
        val raw = context.getSharedPreferences("fittrack_workouts", Context.MODE_PRIVATE)
            .getString("workout_history", "[]") ?: "[]"
        val array = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        (0 until array.length()).count { index ->
            (array.optJSONObject(index)?.optLong("date") ?: 0L) >= calendar.timeInMillis
        }
    }
    val weeklyMinutes = activityStats.third / 60
    val weeklyProgress = (weeklyMinutes.toFloat() / weeklyGoalMinutes).coerceIn(0f, 1f)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("FITTRACK", color = FitLime, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(if (isEnglish) "Your day. Your pace." else "Jouw dag. Jouw tempo.", color = FitText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier.size(44.dp).background(FitSurfaceAlt, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Person, contentDescription = if (isEnglish) "Profile" else "Profiel", tint = FitLime) }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = FitSurface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (isEnglish) "WEEKLY GOAL" else "WEEKDOEL", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            Text(if (isEnglish) "Every step counts" else "Elke stap telt", color = FitText, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = FitLime, modifier = Modifier.size(30.dp))
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(weeklyMinutes.toString(), color = FitLime, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        Text(" / $weeklyGoalMinutes min", color = FitMuted, fontSize = 14.sp, modifier = Modifier.padding(start = 7.dp, bottom = 8.dp))
                    }
                    LinearProgressIndicator(
                        progress = { weeklyProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = FitLime,
                        trackColor = FitSurfaceAlt
                    )
                    Text(if (weeklyMinutes >= weeklyGoalMinutes) if (isEnglish) "Weekly goal reached! Great work." else "Weekdoel behaald! Goed bezig." else if (isEnglish) "You need ${weeklyGoalMinutes - weeklyMinutes} more minutes to reach your weekly goal." else "Je hebt nog ${weeklyGoalMinutes - weeklyMinutes} minuten nodig voor je weekdoel.", color = FitMuted, fontSize = 12.sp)
                }
            }
        }
        item {
            Text(if (isEnglish) "YOUR OVERVIEW" else "JOUW OVERZICHT", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(if (isEnglish) "Workouts" else "Trainingen", (activityStats.first + workoutCount).toString(), if (isEnglish) "this week" else "deze week", Icons.Default.FitnessCenter, Modifier.weight(1f))
                MetricCard(if (isEnglish) "Distance" else "Afstand", String.format(Locale.getDefault(), "%.1f", activityStats.second / 1000.0), if (isEnglish) "kilometres this week" else "kilometer deze week", Icons.Default.Route, Modifier.weight(1f))
            }
        }
        item {
            Text(if (isEnglish) "QUICK START" else "SNEL STARTEN", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Card(
                colors = CardDefaults.cardColors(containerColor = FitSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onStartActivity)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).background(FitSurfaceAlt, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = FitLime)
                    }
                    Column(Modifier.weight(1f).padding(start = 13.dp)) {
                        Text(if (isEnglish) "Start an activity" else "Start een activiteit", color = FitText, fontWeight = FontWeight.SemiBold)
                        Text(if (isEnglish) "Walk, run or cycle" else "Wandelen, hardlopen of fietsen", color = FitMuted, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = FitMuted)
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, unit: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = FitCyan)
            Text(value, color = FitText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(title, color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(unit, color = FitMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ProfileScreen(modifier: Modifier = Modifier, language: String = "nl", onLanguageChange: (String) -> Unit = {}) {
    val isEnglish = language == "en"
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("fittrack_profile", Context.MODE_PRIVATE) }
    var name by remember { mutableStateOf(prefs.getString("profile_name", "") ?: "") }
    var weeklyGoal by remember { mutableFloatStateOf(prefs.getInt("weekly_goal_minutes", 150).toFloat()) }
    var saved by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(if (isEnglish) "YOUR ACCOUNT" else "JOUW ACCOUNT", color = FitLime, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Text(if (isEnglish) "My profile" else "Mijn profiel", color = FitText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(if (isEnglish) "Set your personal details and fitness goals." else "Stel je persoonlijke gegevens en sportdoelen in.", color = FitMuted, fontSize = 13.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).background(FitSurfaceAlt, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = FitLime, modifier = Modifier.size(26.dp))
                        }
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(if (name.isBlank()) if (isEnglish) "Your profile" else "Jouw profiel" else name, color = FitText, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(if (isEnglish) "Personal details" else "Persoonlijke gegevens", color = FitMuted, fontSize = 11.sp)
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; saved = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (isEnglish) "Name (optional)" else "Naam (optioneel)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = FitText,
                            unfocusedTextColor = FitText,
                            focusedBorderColor = FitLime,
                            unfocusedBorderColor = FitMuted,
                            focusedLabelColor = FitLime,
                            unfocusedLabelColor = FitMuted,
                            cursorColor = FitLime
                        )
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (isEnglish) "WEEKLY ACTIVITY GOAL" else "WEKELIJKS BEWEEGDOEL", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(weeklyGoal.toInt().toString(), color = FitLime, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                        Text(if (isEnglish) " minutes per week" else " minuten per week", color = FitMuted, fontSize = 12.sp, modifier = Modifier.padding(start = 7.dp, bottom = 6.dp))
                    }
                    Slider(
                        value = weeklyGoal,
                        onValueChange = { weeklyGoal = it; saved = false },
                        valueRange = 30f..600f,
                        steps = 18,
                        colors = SliderDefaults.colors(
                            thumbColor = FitLime,
                            activeTrackColor = FitLime,
                            inactiveTrackColor = FitSurfaceAlt
                        )
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("30 min", color = FitMuted, fontSize = 10.sp)
                        Text("600 min", color = FitMuted, fontSize = 10.sp)
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (isEnglish) "APP LANGUAGE" else "APP-TAAL", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Text(if (isEnglish) "Choose your language" else "Kies je taal", color = FitText, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onLanguageChange("nl") },
                            colors = ButtonDefaults.buttonColors(containerColor = if (language == "nl") FitLime else FitSurfaceAlt, contentColor = if (language == "nl") FitBackground else FitText),
                            modifier = Modifier.weight(1f)
                        ) { Text("Nederlands") }
                        Button(
                            onClick = { onLanguageChange("en") },
                            colors = ButtonDefaults.buttonColors(containerColor = if (language == "en") FitLime else FitSurfaceAlt, contentColor = if (language == "en") FitBackground else FitText),
                            modifier = Modifier.weight(1f)
                        ) { Text("English") }
                    }
                    Text(if (isEnglish) "The language choice is saved on this device. More app screens will be translated in upcoming updates." else "Je taalkeuze wordt op dit apparaat bewaard. Meer schermen worden in volgende updates vertaald.", color = FitMuted, fontSize = 11.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Lock, tint = FitCyan, contentDescription = null)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(if (isEnglish) "Privacy & data" else "Privacy & gegevens", color = FitText, fontWeight = FontWeight.SemiBold)
                        Text(if (isEnglish) "Your profile settings are stored locally on this device. No account is needed for core features." else "Je profielinstellingen worden lokaal op dit apparaat opgeslagen. Voor de kernfuncties is geen account nodig.", color = FitMuted, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Button(
                onClick = {
                    prefs.edit()
                        .putString("profile_name", name.trim())
                        .putInt("weekly_goal_minutes", weeklyGoal.toInt())
                        .apply()
                    saved = true
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = FitLime, contentColor = FitBackground)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isEnglish) "Save profile" else "Profiel opslaan", fontWeight = FontWeight.Bold)
            }
            if (saved) {
                Text(if (isEnglish) "Your profile settings have been saved." else "Je profielinstellingen zijn opgeslagen.", color = FitCyan, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(76.dp).background(FitSurface, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = FitLime, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(title, color = FitText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(description, color = FitMuted, fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))
        Surface(color = FitSurfaceAlt, shape = RoundedCornerShape(50)) {
            Text("Binnenkort beschikbaar", color = FitCyan, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
        }
    }
}



@Composable
private fun ActivityScreen(modifier: Modifier = Modifier, language: String = "nl") {
    val isEnglish = language == "en"
    fun tr(dutch: String, english: String) = if (isEnglish) english else dutch
    val context = LocalContext.current
    val servicePrefs = remember { context.getSharedPreferences("fittrack_activity_service", Context.MODE_PRIVATE) }
    var activityType by remember { mutableStateOf(servicePrefs.getString("background_activity_type", "Wandelen") ?: "Wandelen") }
    var isTracking by remember { mutableStateOf(servicePrefs.getBoolean("background_tracking_active", false)) }
    var isPaused by remember { mutableStateOf(servicePrefs.getBoolean("background_tracking_paused", false)) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var distanceMeters by remember { mutableFloatStateOf(servicePrefs.getFloat("background_distance_meters", 0f)) }
    var elapsedSeconds by remember { mutableIntStateOf(servicePrefs.getLong("background_elapsed_seconds", 0L).toInt()) }
    var currentSpeedKmh by remember { mutableFloatStateOf(0f) }
    var lastLocation by remember { mutableStateOf<Location?>(null) }
    var status by remember { mutableStateOf(tr("Klaar om te starten", "Ready to start")) }
    var routePoints by remember { mutableStateOf(mutableListOf<Location>()) }
    var historyVersion by remember { mutableIntStateOf(0) }
    var selectedActivity by remember { mutableStateOf<org.json.JSONObject?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission = grants[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!hasLocationPermission) status = tr("Locatietoestemming is nodig voor GPS-registratie.", "Location permission is required for GPS tracking.")
    }

    LaunchedEffect(isTracking) {
        while (isTracking) {
            val active = servicePrefs.getBoolean("background_tracking_active", false)
            isPaused = servicePrefs.getBoolean("background_tracking_paused", false)
            elapsedSeconds = servicePrefs.getLong("background_elapsed_seconds", 0L).toInt()
            if (!isPaused) {
                distanceMeters = servicePrefs.getFloat("background_distance_meters", distanceMeters)
                currentSpeedKmh = servicePrefs.getFloat("background_speed_kmh", 0f)
                val rawRoute = servicePrefs.getString("background_route_points", "[]") ?: "[]"
                val route = try { JSONArray(rawRoute) } catch (_: Exception) { JSONArray() }
                val restoredPoints = mutableListOf<Location>()
                for (index in 0 until route.length()) {
                    val point = route.optJSONObject(index) ?: continue
                    restoredPoints.add(Location(LocationManager.GPS_PROVIDER).apply {
                        latitude = point.optDouble("latitude")
                        longitude = point.optDouble("longitude")
                        accuracy = point.optDouble("accuracy", 100.0).toFloat()
                        time = point.optLong("time")
                    })
                }
                routePoints = restoredPoints
            }
            if (!active) {
                isTracking = false
                isPaused = false
                status = tr("Tracking is beëindigd. Je kunt de opgeslagen route bekijken.", "Tracking has ended. You can view the saved route.")
            } else {
                status = if (isPaused) tr("Activiteit gepauzeerd", "Activity paused") else if (routePoints.isNotEmpty()) tr("GPS actief · ${routePoints.size} routepunten", "GPS active · ${routePoints.size} route points") else tr("GPS zoekt satellieten…", "GPS searching for satellites…")
            }
            kotlinx.coroutines.delay(1000)
        }
    }

    fun saveActivity() {
        val historyPrefs = context.getSharedPreferences("fittrack_activity", Context.MODE_PRIVATE)
        val raw = historyPrefs.getString("activity_history", "[]") ?: "[]"
        val history = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val servicePrefs = context.getSharedPreferences("fittrack_activity_service", Context.MODE_PRIVATE)
        val points = try { JSONArray(servicePrefs.getString("background_route_points", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
        val finalDistanceMeters = servicePrefs.getFloat("background_distance_meters", distanceMeters)
        val finalDurationSeconds = servicePrefs.getLong("background_elapsed_seconds", elapsedSeconds.toLong()).toInt()
        val entry = org.json.JSONObject()
            .put("date", System.currentTimeMillis())
            .put("type", activityType)
            .put("distanceMeters", finalDistanceMeters.toDouble())
            .put("durationSeconds", finalDurationSeconds)
            .put("routePoints", points)
        history.put(entry)
        while (history.length() > 50) history.remove(0)
        historyPrefs.edit().putString("activity_history", history.toString()).apply()
        historyVersion += 1
    }

    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    val distanceKm = distanceMeters / 1000f
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(tr("BUITENACTIVITEITEN", "OUTDOOR ACTIVITIES"), color = FitLime, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Text(tr("Activiteit", "Activity"), color = FitText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(tr("GPS-registratie blijft actief wanneer je andere apps gebruikt.", "GPS tracking continues while you use other apps."), color = FitMuted, fontSize = 13.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(tr("KIES JE ACTIVITEIT", "CHOOSE YOUR ACTIVITY"), color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Wandelen", "Hardlopen", "Fietsen").forEach { type ->
                            FilterChip(
                                selected = activityType == type,
                                onClick = { if (!isTracking) activityType = type },
                                label = { Text(if (isEnglish) when (type) { "Wandelen" -> "Walk"; "Hardlopen" -> "Run"; else -> "Cycle" } else type, fontSize = 12.sp) },
                                enabled = !isTracking,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FitLime,
                                    selectedLabelColor = FitBackground
                                )
                            )
                        }
                    }
                    HorizontalDivider(color = FitSurfaceAlt)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(tr("AFSTAND", "DISTANCE"), color = FitMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(String.format(Locale.getDefault(), "%.2f", distanceKm), color = FitText, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                            Text(tr("kilometer", "kilometres"), color = FitMuted, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(tr("DUUR", "DURATION"), color = FitMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds), color = FitText, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                            Text("uu:mm:ss".let { if (minutes >= 60) tr("uur : min", "hours : min") else tr("min : sec", "min : sec") }, color = FitMuted, fontSize = 11.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(tr("HUIDIGE SNELHEID", "CURRENT SPEED"), color = FitMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(String.format(Locale.getDefault(), if (isEnglish) "%.1f km/h" else "%.1f km/u", currentSpeedKmh), color = FitCyan, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(tr("GEMIDDELDE", "AVERAGE"), color = FitMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            val average = if (elapsedSeconds > 0) distanceKm / (elapsedSeconds / 3600f) else 0f
                            Text(String.format(Locale.getDefault(), if (isEnglish) "%.1f km/h" else "%.1f km/u", average), color = FitCyan, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(status, color = FitMuted, fontSize = 11.sp)
                    if (!isTracking) {
                        Button(
                            onClick = {
                                if (hasLocationPermission) {
                                    distanceMeters = 0f; elapsedSeconds = 0; currentSpeedKmh = 0f; lastLocation = null; routePoints = mutableListOf()
                                    isPaused = false; isTracking = true; status = tr("GPS wordt gestart…", "Starting GPS…")
                                    val serviceIntent = android.content.Intent(context, ActivityTrackingService::class.java)
                                        .setAction(ActivityTrackingService.ACTION_START)
                                        .putExtra(ActivityTrackingService.EXTRA_TYPE, activityType)
                                    ContextCompat.startForegroundService(context, serviceIntent)
                                } else {
                                    val permissions = mutableListOf(
                                        android.Manifest.permission.ACCESS_FINE_LOCATION,
                                        android.Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                    if (android.os.Build.VERSION.SDK_INT >= 33) {
                                        permissions.add(android.Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    permissionLauncher.launch(permissions.toTypedArray())
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = FitLime, contentColor = FitBackground)
                        ) { Icon(Icons.Default.PlayArrow, contentDescription = null); Spacer(Modifier.width(6.dp)); Text(tr("Start activiteit", "Start activity"), fontWeight = FontWeight.Bold) }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    isPaused = !isPaused
                                    lastLocation = null
                                    val action = if (isPaused) ActivityTrackingService.ACTION_PAUSE else ActivityTrackingService.ACTION_RESUME
                                    context.startService(android.content.Intent(context, ActivityTrackingService::class.java).setAction(action))
                                    status = if (isPaused) tr("Activiteit gepauzeerd", "Activity paused") else tr("GPS hervat…", "GPS resumed…")
                                },
                                modifier = Modifier.weight(1f)
                            ) { Icon(if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null); Text(if (isPaused) tr("Hervat", "Resume") else tr("Pauze", "Pause")) }
                            Button(
                                onClick = {
                                    saveActivity()
                                    context.startService(android.content.Intent(context, ActivityTrackingService::class.java).setAction(ActivityTrackingService.ACTION_STOP))
                                    isTracking = false
                                    isPaused = false
                                    lastLocation = null
                                    status = tr("Activiteit opgeslagen", "Activity saved")
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = FitLime, contentColor = FitBackground)
                            ) { Icon(Icons.Default.Stop, contentDescription = null); Text(tr("Stop & bewaar", "Stop & save")) }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MyLocation, tint = FitCyan, contentDescription = null)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(tr("GPS-registratie", "GPS tracking"), color = FitText, fontWeight = FontWeight.SemiBold)
                        Text(tr("Locatie wordt alleen gebruikt tijdens een actieve activiteit. Houd deze pagina open tijdens het registreren.", "Location is only used during an active activity. Keep this screen open while recording."), color = FitMuted, fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            Text(tr("OPGESLAGEN ACTIVITEITEN", "SAVED ACTIVITIES"), color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            val history = remember(historyVersion) {
                val raw = context.getSharedPreferences("fittrack_activity", Context.MODE_PRIVATE).getString("activity_history", "[]") ?: "[]"
                try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
            }
            if (history.length() == 0) {
                Text(tr("Je eerste route verschijnt hier nadat je een activiteit opslaat.", "Your first route will appear here after you save an activity."), color = FitMuted, fontSize = 12.sp)
            } else {
                (0 until history.length()).toList().reversed().take(5).forEach { index ->
                    val entry = history.getJSONObject(index)
                    val distanceKm = entry.optDouble("distanceMeters") / 1000.0
                    val durationSeconds = entry.optInt("durationSeconds").coerceAtLeast(0)
                    val averageSpeed = if (durationSeconds > 0) distanceKm / (durationSeconds / 3600.0) else 0.0
                    Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(14.dp), modifier = Modifier.clickable { selectedActivity = entry }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Route, tint = FitLime, contentDescription = null)
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(if (isEnglish) when (entry.optString("type")) { "Wandelen" -> "Walking"; "Hardlopen" -> "Running"; "Fietsen" -> "Cycling"; else -> entry.optString("type") } else entry.optString("type"), color = FitText, fontWeight = FontWeight.SemiBold)
                                Text(SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()).format(Date(entry.optLong("date"))), color = FitMuted, fontSize = 11.sp)
                                Text(String.format(Locale.getDefault(), "%02d:%02d min · %.1f km/u gemiddeld", durationSeconds / 60, durationSeconds % 60, averageSpeed), color = FitMuted, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(String.format(Locale.getDefault(), "%.2f km", distanceKm), color = FitLime, fontWeight = FontWeight.Bold)
                                Text(if (entry.optJSONArray("routePoints")?.length() ?: 0 > 0) tr("Route bewaard", "Route saved") else tr("Geen routepunten", "No route points"), color = FitMuted, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedActivity?.let { entry ->
        val points = entry.optJSONArray("routePoints") ?: JSONArray()
        val distanceKmDetail = entry.optDouble("distanceMeters") / 1000.0
        val durationDetail = entry.optInt("durationSeconds").coerceAtLeast(0)
        val averageDetail = if (durationDetail > 0) distanceKmDetail / (durationDetail / 3600.0) else 0.0
        AlertDialog(
            onDismissRequest = { selectedActivity = null },
            containerColor = FitSurface,
            title = { Text((if (isEnglish) when (entry.optString("type")) { "Wandelen" -> "Walking"; "Hardlopen" -> "Running"; "Fietsen" -> "Cycling"; else -> entry.optString("type") } else entry.optString("type")) + tr(" · activiteit", " · activity"), color = FitText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(SimpleDateFormat("EEEE dd MMMM yyyy · HH:mm", Locale.getDefault()).format(Date(entry.optLong("date"))), color = FitMuted, fontSize = 12.sp)
                    Text(String.format(Locale.getDefault(), tr("Afstand: %.2f km", "Distance: %.2f km"), distanceKmDetail), color = FitLime, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.getDefault(), tr("Duur: %02d:%02d", "Duration: %02d:%02d"), durationDetail / 60, durationDetail % 60), color = FitText)
                    Text(String.format(Locale.getDefault(), tr("Gemiddelde snelheid: %.1f km/u", "Average speed: %.1f km/h"), averageDetail), color = FitCyan)
                    Text(tr("Opgeslagen GPS-routepunten: ", "Saved GPS route points: ") + points.length(), color = FitMuted, fontSize = 12.sp)
                    if (points.length() >= 2) {
                        Canvas(
                            modifier = Modifier.fillMaxWidth()
                                .height(170.dp)
                                .background(FitBackground, RoundedCornerShape(12.dp))
                        ) {
                            val coordinates = (0 until points.length()).mapNotNull { index ->
                                val point = points.optJSONObject(index) ?: return@mapNotNull null
                                val latitude = point.optDouble("latitude", Double.NaN).toFloat()
                                val longitude = point.optDouble("longitude", Double.NaN).toFloat()
                                if (latitude.isFinite() && longitude.isFinite()) latitude to longitude else null
                            }
                            if (coordinates.size >= 2) {
                                val minLat = coordinates.minOf { it.first }
                                val maxLat = coordinates.maxOf { it.first }
                                val minLon = coordinates.minOf { it.second }
                                val maxLon = coordinates.maxOf { it.second }
                                val latSpan = (maxLat - minLat).coerceAtLeast(0.00001f)
                                val lonSpan = (maxLon - minLon).coerceAtLeast(0.00001f)
                                val inset = 18.dp.toPx()
                                val drawableWidth = (size.width - inset * 2).coerceAtLeast(1f)
                                val drawableHeight = (size.height - inset * 2).coerceAtLeast(1f)
                                val path = Path()
                                coordinates.forEachIndexed { index, coordinate ->
                                    val x = inset + ((coordinate.second - minLon) / lonSpan) * drawableWidth
                                    val y = size.height - inset - ((coordinate.first - minLat) / latSpan) * drawableHeight
                                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(path, FitLime, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
                                val first = coordinates.first()
                                val last = coordinates.last()
                                val start = androidx.compose.ui.geometry.Offset(
                                    inset + ((first.second - minLon) / lonSpan) * drawableWidth,
                                    size.height - inset - ((first.first - minLat) / latSpan) * drawableHeight
                                )
                                val end = androidx.compose.ui.geometry.Offset(
                                    inset + ((last.second - minLon) / lonSpan) * drawableWidth,
                                    size.height - inset - ((last.first - minLat) / latSpan) * drawableHeight
                                )
                                drawCircle(FitCyan, radius = 6.dp.toPx(), center = start)
                                drawCircle(FitLime, radius = 6.dp.toPx(), center = end)
                            }
                        }
                        Text(tr("Schematische routeweergave · geen straatkaart.", "Schematic route preview · not a street map."), color = FitMuted, fontSize = 11.sp)
                    } else {
                        Text(tr("Geen GPS-routepunten beschikbaar voor deze activiteit.", "No GPS route points available for this activity."), color = FitMuted, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedActivity = null }) { Text(tr("Sluiten", "Close"), color = FitLime) }
            }
        )
    }
}

private data class ProgressWorkout(val date: Long, val exerciseCount: Int, val completedSets: Int)
private data class ProgressRecord(val exercise: String, val maxWeight: Int)
private data class ProgressActivity(val date: Long, val type: String, val distanceMeters: Double, val durationSeconds: Int)

@Composable
private fun ProgressScreen(modifier: Modifier = Modifier, language: String = "nl") {
    val isEnglish = language == "en"
    fun tr(dutch: String, english: String) = if (isEnglish) english else dutch
    val context = LocalContext.current
    val history = remember {
        try {
            val raw = context.getSharedPreferences("fittrack_workouts", Context.MODE_PRIVATE).getString("workout_history", "[]") ?: "[]"
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                ProgressWorkout(item.optLong("date"), item.optInt("exerciseCount"), item.optInt("completedSets"))
            }.sortedByDescending { it.date }
        } catch (_: Exception) { emptyList() }
    }
    val records = remember {
        try {
            val raw = context.getSharedPreferences("fittrack_workouts", Context.MODE_PRIVATE).getString("personal_records", "[]") ?: "[]"
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                ProgressRecord(item.optString("exercise"), item.optInt("maxWeight"))
            }.sortedByDescending { it.maxWeight }
        } catch (_: Exception) { emptyList() }
    }
    val activities = remember {
        try {
            val raw = context.getSharedPreferences("fittrack_activity", Context.MODE_PRIVATE).getString("activity_history", "[]") ?: "[]"
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                ProgressActivity(
                    item.optLong("date"),
                    item.optString("type", "Activiteit"),
                    item.optDouble("distanceMeters", 0.0),
                    item.optInt("durationSeconds", 0).coerceAtLeast(0)
                )
            }.sortedByDescending { it.date }
        } catch (_: Exception) { emptyList() }
    }
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val weekStart = calendar.timeInMillis
    val weekWorkouts = history.filter { it.date >= weekStart }
    val weekActivities = activities.filter { it.date >= weekStart }
    val totalSets = weekWorkouts.sumOf { it.completedSets }
    val outdoorMinutes = weekActivities.sumOf { it.durationSeconds } / 60
    val outdoorDistanceKm = weekActivities.sumOf { it.distanceMeters } / 1000.0
    val weeklyGoal = context.getSharedPreferences("fittrack_profile", Context.MODE_PRIVATE)
        .getInt("weekly_goal_minutes", 150).coerceIn(30, 600)
    val totalTrainingSessions = weekWorkouts.size + weekActivities.size
    val activityTypes = listOf("Wandelen", "Hardlopen", "Fietsen")
    val typeStats = activityTypes.map { type ->
        val matching = weekActivities.filter { it.type.equals(type, ignoreCase = true) }
        Triple(type, matching.sumOf { it.durationSeconds } / 60, matching.sumOf { it.distanceMeters } / 1000.0)
    }
    val dailyOutdoorMinutes = (0..6).map { day ->
        val start = (calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, day) }
        val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        weekActivities.filter { it.date >= start.timeInMillis && it.date < end.timeInMillis }.sumOf { it.durationSeconds } / 60
    }
    val dailyLabels = (0..6).map { day ->
        val date = (calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, day) }
        SimpleDateFormat("EE", if (isEnglish) Locale.ENGLISH else Locale.getDefault()).format(date.time).replaceFirstChar { it.uppercase(Locale.getDefault()) }
    }
    val maxOutdoorMinutes = (dailyOutdoorMinutes.maxOrNull() ?: 0).coerceAtLeast(1)
    val goalProgress = (outdoorMinutes.toFloat() / weeklyGoal).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(tr("JOUW ONTWIKKELING", "YOUR PROGRESS"), color = FitLime, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Text(tr("Voortgang", "Progress"), color = FitText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(tr("Eén overzicht van je krachttraining en buitensport.", "One overview of your strength training and outdoor activities."), color = FitMuted, fontSize = 13.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(tr("Trainingen", "Workouts"), totalTrainingSessions.toString(), tr("deze week", "this week"), Icons.Default.FitnessCenter, Modifier.weight(1f))
                MetricCard("Sets", totalSets.toString(), tr("krachttraining deze week", "strength training this week"), Icons.Default.CheckCircle, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(tr("Buitensport", "Outdoor"), outdoorMinutes.toString(), tr("minuten deze week", "minutes this week"), Icons.Default.DirectionsRun, Modifier.weight(1f))
                MetricCard(tr("Afstand", "Distance"), String.format(Locale.getDefault(), "%.1f", outdoorDistanceKm), tr("kilometer deze week", "kilometres this week"), Icons.Default.Route, Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("ACTIVITEITEN PER SPORT", "ACTIVITIES BY SPORT"), color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    typeStats.forEach { (type, minutes, distance) ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (isEnglish) when (type) { "Wandelen" -> "Walking"; "Hardlopen" -> "Running"; "Fietsen" -> "Cycling"; else -> type } else type, color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(tr("$minutes min deze week", "$minutes min this week"), color = FitMuted, fontSize = 11.sp)
                            }
                            Text(String.format(Locale.getDefault(), "%.2f km", distance), color = FitLime, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        if (type != activityTypes.last()) HorizontalDivider(color = FitSurfaceAlt)
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("WEKELIJKS BEWEEGDOEL", "WEEKLY ACTIVITY GOAL"), color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$outdoorMinutes", color = FitLime, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Text(" / $weeklyGoal min", color = FitMuted, fontSize = 12.sp, modifier = Modifier.padding(start = 7.dp, bottom = 5.dp))
                    }
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = FitLime,
                        trackColor = FitSurfaceAlt
                    )
                    Text(
                        if (outdoorMinutes >= weeklyGoal) tr("Je wekelijkse beweegdoel is behaald!", "Weekly activity goal reached!") else tr("Nog ${weeklyGoal - outdoorMinutes} minuten tot je doel.", "${weeklyGoal - outdoorMinutes} minutes to reach your goal."),
                        color = FitMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(tr("BUITENACTIVITEITEN PER DAG", "OUTDOOR ACTIVITY PER DAY"), color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        dailyOutdoorMinutes.forEachIndexed { index, minutes ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(minutes.toString(), color = FitMuted, fontSize = 10.sp)
                                Box(Modifier.width(25.dp).height(90.dp), contentAlignment = Alignment.BottomCenter) {
                                    Box(
                                        Modifier.fillMaxWidth()
                                            .height((minutes.toFloat() / maxOutdoorMinutes * 90f).coerceAtLeast(if (minutes > 0) 5f else 2f).dp)
                                            .background(if (minutes > 0) FitCyan else FitSurfaceAlt, RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                    )
                                }
                                Text(dailyLabels[index], color = FitMuted, fontSize = 10.sp)
                            }
                        }
                    }
                    Text(tr("Minuten wandelen, hardlopen en fietsen per dag.", "Daily minutes spent walking, running and cycling."), color = FitMuted, fontSize = 11.sp)
                }
            }
        }
        item {
            Text(tr("PERSOONLIJKE RECORDS", "PERSONAL RECORDS"), color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            if (records.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(16.dp)) {
                    Text(tr("Je records verschijnen hier zodra je gewichten registreert in Training.", "Your records will appear here once you log weights in Training."), color = FitMuted, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
                }
            }
        }
        items(records.size) { index ->
            val record = records[index]
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(15.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = FitLime)
                    Text(record.exercise, color = FitText, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 10.dp))
                    Text(record.maxWeight.toString() + " kg", color = FitLime, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Text(tr("RECENTE BUITENACTIVITEITEN", "RECENT OUTDOOR ACTIVITIES"), color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            if (activities.isEmpty()) Text(tr("Je opgeslagen wandel-, hardloop- en fietssessies verschijnen hier.", "Your saved walking, running and cycling sessions will appear here."), color = FitMuted, fontSize = 12.sp)
        }
        items(activities.take(8).size) { index ->
            val entry = activities[index]
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(15.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Route, contentDescription = null, tint = FitCyan)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(if (isEnglish) when (entry.type) { "Wandelen" -> "Walking"; "Hardlopen" -> "Running"; "Fietsen" -> "Cycling"; else -> entry.type } else entry.type, color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(SimpleDateFormat("dd MMM yyyy · HH:mm", if (isEnglish) Locale.ENGLISH else Locale.getDefault()).format(Date(entry.date)), color = FitMuted, fontSize = 11.sp)
                        Text(String.format(Locale.getDefault(), "%02d:%02d min", entry.durationSeconds / 60, entry.durationSeconds % 60), color = FitMuted, fontSize = 10.sp)
                    }
                    Text(String.format(Locale.getDefault(), "%.2f km", entry.distanceMeters / 1000.0), color = FitLime, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Text(tr("RECENTE KRACHTTRAININGEN", "RECENT STRENGTH WORKOUTS"), color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            if (history.isEmpty()) Text(tr("Je eerste afgeronde workout verschijnt hier.", "Your first completed workout will appear here."), color = FitMuted, fontSize = 12.sp)
        }
        items(history.take(8).size) { index ->
            val entry = history[index]
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(15.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EventAvailable, contentDescription = null, tint = FitLime)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(entry.date)), color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(if (isEnglish) entry.exerciseCount.toString() + " exercises · " + entry.completedSets + " sets" else entry.exerciseCount.toString() + " oefeningen · " + entry.completedSets + " sets", color = FitMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
