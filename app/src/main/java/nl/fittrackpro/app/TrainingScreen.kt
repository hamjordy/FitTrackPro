package nl.fittrackpro.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.fittrackpro.app.ui.theme.*

private data class WorkoutExercise(
    val id: Int,
    val name: String,
    val target: String,
    val sets: Int = 3,
    val reps: Int = 10,
    val weight: Int = 0,
    val completedSets: Int = 0
)

@Composable
fun TrainingScreen(modifier: Modifier = Modifier) {
    var active by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var nextId by remember { mutableIntStateOf(4) }
    var exercises by remember {
        mutableStateOf(
            listOf(
                WorkoutExercise(1, "Squat", "Benen · Compound"),
                WorkoutExercise(2, "Bench press", "Borst · Compound"),
                WorkoutExercise(3, "Lat pulldown", "Rug · Machine")
            )
        )
    }

    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("TRAINING", color = FitLime, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("Jouw workout", color = FitText, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Stel je training samen en registreer je sets.", color = FitMuted, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))

        Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (active) "WORKOUT BEZIG" else "KLAAR OM TE STARTEN", color = FitCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                        Text(if (active) "Blijf sterk. Set voor set." else "Krachttraining", color = FitText, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.size(46.dp).background(FitSurfaceAlt, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = FitLime)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryPill("${exercises.size} oefeningen")
                    SummaryPill("${exercises.sumOf { it.sets }} sets")
                }
                Button(
                    onClick = { active = !active },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (active) FitSurfaceAlt else FitLime, contentColor = if (active) FitText else FitBackground),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text(if (active) "Workout pauzeren" else "Start workout", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("OEFENINGEN", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = null, tint = FitLime)
                Text("Toevoegen", color = FitLime)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 22.dp)
        ) {
            items(exercises, key = { it.id }) { exercise ->
                ExerciseCard(
                    exercise = exercise,
                    enabled = active,
                    onCompleteSet = {
                        exercises = exercises.map {
                            if (it.id == exercise.id) it.copy(completedSets = (it.completedSets + 1).coerceAtMost(it.sets)) else it
                        }
                    },
                    onAddWeight = {
                        exercises = exercises.map { if (it.id == exercise.id) it.copy(weight = it.weight + 2) else it }
                    },
                    onRemoveWeight = {
                        exercises = exercises.map { if (it.id == exercise.id) it.copy(weight = (it.weight - 2).coerceAtLeast(0)) else it }
                    }
                )
            }
            if (exercises.isEmpty()) {
                item {
                    Text("Voeg je eerste oefening toe om je workout op te bouwen.", color = FitMuted, modifier = Modifier.padding(vertical = 24.dp))
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = FitCyan, modifier = Modifier.size(18.dp))
                    Text(" Rusttimer en automatische opslag volgen in de volgende ontwikkelstap.", color = FitMuted, fontSize = 11.sp, modifier = Modifier.padding(start = 7.dp))
                }
            }
        }
    }

    if (showAdd) {
        AddExerciseDialog(
            onDismiss = { showAdd = false },
            onAdd = { name, target ->
                exercises = exercises + WorkoutExercise(nextId, name, target)
                nextId += 1
                showAdd = false
            }
        )
    }
}

@Composable
private fun SummaryPill(text: String) {
    Surface(color = FitSurfaceAlt, shape = RoundedCornerShape(50)) {
        Text(text, color = FitCyan, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
    }
}

@Composable
private fun ExerciseCard(
    exercise: WorkoutExercise,
    enabled: Boolean,
    onCompleteSet: () -> Unit,
    onAddWeight: () -> Unit,
    onRemoveWeight: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(19.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(exercise.name, color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(exercise.target, color = FitMuted, fontSize = 11.sp)
                }
                Text("${exercise.completedSets}/${exercise.sets}", color = FitLime, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${exercise.sets} sets × ${exercise.reps} herhalingen", color = FitMuted, fontSize = 12.sp)
                    Text(if (exercise.weight == 0) "Eigen lichaamsgewicht" else "${exercise.weight} kg", color = FitText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onRemoveWeight, enabled = enabled && exercise.weight > 0) {
                    Icon(Icons.Default.Remove, contentDescription = "Gewicht verlagen", tint = FitMuted)
                }
                IconButton(onClick = onAddWeight, enabled = enabled) {
                    Icon(Icons.Default.Add, contentDescription = "Gewicht verhogen", tint = FitLime)
                }
                Button(
                    onClick = onCompleteSet,
                    enabled = enabled && exercise.completedSets < exercise.sets,
                    colors = ButtonDefaults.buttonColors(containerColor = FitLime, contentColor = FitBackground, disabledContainerColor = FitSurfaceAlt, disabledContentColor = FitMuted),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Set", fontWeight = FontWeight.Bold)
                }
            }
            LinearProgressIndicator(
                progress = { exercise.completedSets.toFloat() / exercise.sets.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = FitLime,
                trackColor = FitSurfaceAlt
            )
        }
    }
}

@Composable
private fun AddExerciseDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    val choices = listOf("Squat", "Deadlift", "Bench press", "Shoulder press", "Lat pulldown", "Lunges", "Bicep curl", "Plank")
    var selected by remember { mutableStateOf(choices.first()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FitSurface,
        title = { Text("Oefening toevoegen", color = FitText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kies een oefening voor je trainingsschema.", color = FitMuted, fontSize = 13.sp)
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selected, color = FitText)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        choices.forEach { choice ->
                            DropdownMenuItem(text = { Text(choice) }, onClick = { selected = choice; expanded = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(selected, "Krachttraining") }) {
                Text("Toevoegen", color = FitLime, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuleren", color = FitMuted) } }
    )
}
