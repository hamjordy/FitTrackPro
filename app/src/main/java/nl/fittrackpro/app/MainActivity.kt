package nl.fittrackpro.app

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
    val tabs = listOf(
        TabItem("Home", Icons.Default.Dashboard),
        TabItem("Training", Icons.Default.FitnessCenter),
        TabItem("Activiteit", Icons.Default.DirectionsRun),
        TabItem("Voortgang", Icons.Default.Insights),
        TabItem("Profiel", Icons.Default.Person)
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
            0 -> HomeScreen(Modifier.padding(padding))
            1 -> TrainingScreen(Modifier.padding(padding))
            2 -> PlaceholderScreen("Activiteit", "Registreer straks je wandelingen, runs en fietstochten.", Icons.Default.DirectionsRun, Modifier.padding(padding))
            3 -> ProgressScreen(Modifier.padding(padding))
            else -> PlaceholderScreen("Mijn profiel", "Jouw sportdoelen en persoonlijke instellingen.", Icons.Default.Person, Modifier.padding(padding))
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("FITTRACK", color = FitLime, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Jouw dag. Jouw tempo.", color = FitText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier.size(44.dp).background(FitSurfaceAlt, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Person, contentDescription = "Profiel", tint = FitLime) }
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
                            Text("WEEKDOEL", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            Text("Elke stap telt", color = FitText, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = FitLime, modifier = Modifier.size(30.dp))
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("0", color = FitLime, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        Text(" / 150 min", color = FitMuted, fontSize = 14.sp, modifier = Modifier.padding(start = 7.dp, bottom = 8.dp))
                    }
                    LinearProgressIndicator(
                        progress = { 0f },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = FitLime,
                        trackColor = FitSurfaceAlt
                    )
                    Text("Je voortgang verschijnt hier zodra je activiteiten registreert.", color = FitMuted, fontSize = 12.sp)
                }
            }
        }
        item {
            Text("JOUW OVERZICHT", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Trainingen", "0", "deze week", Icons.Default.FitnessCenter, Modifier.weight(1f))
                MetricCard("Afstand", "0,0", "kilometer", Icons.Default.Route, Modifier.weight(1f))
            }
        }
        item {
            Text("SNEL STARTEN", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Card(
                colors = CardDefaults.cardColors(containerColor = FitSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).background(FitSurfaceAlt, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = FitLime)
                    }
                    Column(Modifier.weight(1f).padding(start = 13.dp)) {
                        Text("Start een activiteit", color = FitText, fontWeight = FontWeight.SemiBold)
                        Text("Wandelen, hardlopen of fietsen", color = FitMuted, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = FitMuted)
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = FitCyan, modifier = Modifier.size(18.dp))
                Text(" Eerste versie in ontwikkeling — jouw gegevens worden nog niet geregistreerd.", color = FitMuted, fontSize = 11.sp, modifier = Modifier.padding(start = 7.dp))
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


private data class ProgressWorkout(val date: Long, val exerciseCount: Int, val completedSets: Int)
private data class ProgressRecord(val exercise: String, val maxWeight: Int)

@Composable
private fun ProgressScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val history = remember {
        try {
            val raw = context.getSharedPreferences("fittrack_workouts", Context.MODE_PRIVATE).getString("workout_history", "[]") ?: "[]"
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                ProgressWorkout(item.getLong("date"), item.getInt("exerciseCount"), item.getInt("completedSets"))
            }.sortedByDescending { it.date }
        } catch (_: Exception) { emptyList() }
    }
    val records = remember {
        try {
            val raw = context.getSharedPreferences("fittrack_workouts", Context.MODE_PRIVATE).getString("personal_records", "[]") ?: "[]"
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                ProgressRecord(item.getString("exercise"), item.getInt("maxWeight"))
            }.sortedByDescending { it.maxWeight }
        } catch (_: Exception) { emptyList() }
    }
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val weekStart = calendar.timeInMillis
    val week = history.filter { it.date >= weekStart }
    val totalSets = week.sumOf { it.completedSets }
    val dailySets = (0..6).map { day ->
        val start = weekStart + day * 86_400_000L
        week.filter { it.date >= start && it.date < start + 86_400_000L }.sumOf { it.completedSets }
    }
    val maxDay = (dailySets.maxOrNull() ?: 0).coerceAtLeast(1)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("JOUW ONTWIKKELING", color = FitLime, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Text("Voortgang", color = FitText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Gebaseerd op je opgeslagen krachttrainingen.", color = FitMuted, fontSize = 13.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Trainingen", week.size.toString(), "deze week", Icons.Default.FitnessCenter, Modifier.weight(1f))
                MetricCard("Sets", totalSets.toString(), "deze week", Icons.Default.CheckCircle, Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("SETS PER DAG", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        dailySets.forEachIndexed { index, count ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(count.toString(), color = FitMuted, fontSize = 10.sp)
                                Box(Modifier.width(25.dp).height(90.dp), contentAlignment = Alignment.BottomCenter) {
                                    Box(
                                        Modifier.fillMaxWidth()
                                            .height((count.toFloat() / maxDay * 90f).coerceAtLeast(if (count > 0) 5f else 2f).dp)
                                            .background(if (count > 0) FitLime else FitSurfaceAlt, RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                    )
                                }
                                Text(listOf("Ma", "Di", "Wo", "Do", "Vr", "Za", "Zo")[index], color = FitMuted, fontSize = 10.sp)
                            }
                        }
                    }
                    Text("Alleen afgeronde krachttrainingen tellen mee. GPS-activiteiten volgen in een latere fase.", color = FitMuted, fontSize = 11.sp)
                }
            }
        }
        item {
            Text("PERSOONLIJKE RECORDS", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            if (records.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(16.dp)) {
                    Text("Je records verschijnen hier zodra je gewichten registreert in Training.", color = FitMuted, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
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
            Text("RECENTE TRAININGEN", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            if (history.isEmpty()) Text("Je eerste afgeronde workout verschijnt hier.", color = FitMuted, fontSize = 12.sp)
        }
        items(history.take(8).size) { index ->
            val entry = history[index]
            Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(15.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EventAvailable, contentDescription = null, tint = FitCyan)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(entry.date)), color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(entry.exerciseCount.toString() + " oefeningen · " + entry.completedSets + " sets", color = FitMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
