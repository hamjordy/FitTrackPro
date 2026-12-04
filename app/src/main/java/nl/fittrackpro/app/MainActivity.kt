package nl.fittrackpro.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
            1 -> PlaceholderScreen("Training", "Bouw aan je volgende persoonlijke record.", Icons.Default.FitnessCenter, Modifier.padding(padding))
            2 -> PlaceholderScreen("Activiteit", "Registreer straks je wandelingen, runs en fietstochten.", Icons.Default.DirectionsRun, Modifier.padding(padding))
            3 -> PlaceholderScreen("Voortgang", "Ontdek je ontwikkeling met heldere statistieken.", Icons.Default.Insights, Modifier.padding(padding))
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
