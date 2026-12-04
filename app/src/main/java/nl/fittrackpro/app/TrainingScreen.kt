package nl.fittrackpro.app

import android.content.Context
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import nl.fittrackpro.app.ui.theme.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class WorkoutExercise(
    val id: Int,
    val name: String,
    val target: String,
    val sets: Int = 3,
    val reps: Int = 10,
    val weight: Int = 0,
    val completedSets: Int = 0
)

private data class WorkoutHistory(
    val date: Long,
    val exerciseCount: Int,
    val completedSets: Int
)
private data class PersonalRecord(val exercise: String, val maxWeight: Int, val updatedAt: Long)

private object WorkoutStorage {
    private const val PREFS = "fittrack_workouts"
    private const val EXERCISES = "current_exercises"
    private const val ACTIVE = "workout_active"
    private const val HISTORY = "workout_history"
    private const val RECORDS = "personal_records"

    fun loadExercises(context: Context): List<WorkoutExercise> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(EXERCISES, null)
            ?: return defaultExercises()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                WorkoutExercise(
                    id = item.getInt("id"),
                    name = item.getString("name"),
                    target = item.getString("target"),
                    sets = item.optInt("sets", 3),
                    reps = item.optInt("reps", 10),
                    weight = item.optInt("weight", 0),
                    completedSets = item.optInt("completedSets", 0)
                )
            }
        } catch (_: Exception) {
            defaultExercises()
        }
    }

    fun saveExercises(context: Context, exercises: List<WorkoutExercise>) {
        val array = JSONArray()
        exercises.forEach { exercise ->
            array.put(JSONObject().apply {
                put("id", exercise.id)
                put("name", exercise.name)
                put("target", exercise.target)
                put("sets", exercise.sets)
                put("reps", exercise.reps)
                put("weight", exercise.weight)
                put("completedSets", exercise.completedSets)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(EXERCISES, array.toString()).apply()
    }

    fun loadActive(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ACTIVE, false)

    fun saveActive(context: Context, active: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ACTIVE, active).apply()
    }

    fun loadHistory(context: Context): List<WorkoutHistory> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(HISTORY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                WorkoutHistory(item.getLong("date"), item.getInt("exerciseCount"), item.getInt("completedSets"))
            }.sortedByDescending { it.date }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadRecords(context: Context): List<PersonalRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(RECORDS, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                PersonalRecord(item.getString("exercise"), item.getInt("maxWeight"), item.getLong("updatedAt"))
            }.sortedByDescending { it.maxWeight }
        } catch (_: Exception) { emptyList() }
    }

    fun saveRecord(context: Context, exercise: String, weight: Int) {
        if (weight <= 0) return
        val records = loadRecords(context).associateBy { it.exercise }.toMutableMap()
        val previous = records[exercise]
        if (previous == null || weight > previous.maxWeight) {
            records[exercise] = PersonalRecord(exercise, weight, System.currentTimeMillis())
            val array = JSONArray()
            records.values.forEach {
                array.put(JSONObject().apply {
                    put("exercise", it.exercise)
                    put("maxWeight", it.maxWeight)
                    put("updatedAt", it.updatedAt)
                })
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(RECORDS, array.toString()).apply()
        }
    }

    fun addHistory(context: Context, entry: WorkoutHistory) {
        val history = loadHistory(context).toMutableList()
        history.add(0, entry)
        val array = JSONArray()
        history.take(30).forEach {
            array.put(JSONObject().apply {
                put("date", it.date)
                put("exerciseCount", it.exerciseCount)
                put("completedSets", it.completedSets)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(HISTORY, array.toString()).apply()
    }

    private fun defaultExercises() = listOf(
        WorkoutExercise(1, "Squat", "Benen · Compound"),
        WorkoutExercise(2, "Bench press", "Borst · Compound"),
        WorkoutExercise(3, "Lat pulldown", "Rug · Machine")
    )
}

@Composable
fun TrainingScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var active by remember { mutableStateOf(WorkoutStorage.loadActive(context)) }
    var showAdd by remember { mutableStateOf(false) }
    var nextId by remember { mutableIntStateOf((WorkoutStorage.loadExercises(context).maxOfOrNull { it.id } ?: 0) + 1) }
    var exercises by remember { mutableStateOf(WorkoutStorage.loadExercises(context)) }
    var history by remember { mutableStateOf(WorkoutStorage.loadHistory(context)) }
    var records by remember { mutableStateOf(WorkoutStorage.loadRecords(context)) }
    var restSeconds by remember { mutableIntStateOf(90) }
    var restActive by remember { mutableStateOf(false) }

    LaunchedEffect(exercises) { WorkoutStorage.saveExercises(context, exercises) }
    LaunchedEffect(active) { WorkoutStorage.saveActive(context, active) }
    LaunchedEffect(restActive, restSeconds) {
        if (restActive && restSeconds > 0) {
            delay(1_000)
            restSeconds -= 1
        } else if (restSeconds == 0) {
            restActive = false
        }
    }

    fun completeWorkout() {
        val completed = exercises.sumOf { it.completedSets }
        if (completed > 0) {
            WorkoutStorage.addHistory(context, WorkoutHistory(System.currentTimeMillis(), exercises.size, completed))
            history = WorkoutStorage.loadHistory(context)
        }
        exercises = exercises.map { it.copy(completedSets = 0) }
        active = false
        restActive = false
        restSeconds = 90
    }

    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("TRAINING", color = FitLime, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("Jouw workout", color = FitText, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Je training wordt automatisch op dit toestel bewaard.", color = FitMuted, fontSize = 13.sp)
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
                    Text(if (active) "Workout pauzeren" else "Workout hervatten / starten", fontWeight = FontWeight.Bold)
                }
                if (active) {
                    OutlinedButton(onClick = { completeWorkout() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Training afronden en opslaan", color = FitCyan)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = FitCyan)
                    Text(" RUSTTIMER", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Spacer(Modifier.weight(1f))
                    Text(String.format(Locale.getDefault(), "%02d:%02d", restSeconds / 60, restSeconds % 60), color = FitLime, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { restSeconds / 90f },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = FitCyan,
                    trackColor = FitSurfaceAlt
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { restSeconds = 90; restActive = false }) { Text("90 sec", color = FitText) }
                    OutlinedButton(onClick = { restSeconds += 15 }) { Text("+15 sec", color = FitText) }
                    Button(
                        onClick = { if (restActive) restActive = false else restActive = true },
                        colors = ButtonDefaults.buttonColors(containerColor = FitLime, contentColor = FitBackground)
                    ) { Text(if (restActive) "Pauze" else "Start", fontWeight = FontWeight.Bold) }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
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
                        restSeconds = 90
                        restActive = true
                    },
                    onAddWeight = {
                        val updatedWeight = exercise.weight + 2
                        WorkoutStorage.saveRecord(context, exercise.name, updatedWeight)
                        records = WorkoutStorage.loadRecords(context)
                        exercises = exercises.map { if (it.id == exercise.id) it.copy(weight = updatedWeight) else it }
                    },
                    onRemoveWeight = {
                        exercises = exercises.map { if (it.id == exercise.id) it.copy(weight = (it.weight - 2).coerceAtLeast(0)) else it }
                    }
                )
            }
            if (exercises.isEmpty()) {
                item { Text("Voeg je eerste oefening toe om je workout op te bouwen.", color = FitMuted, modifier = Modifier.padding(vertical = 24.dp)) }
            }
            item {
                Text("TRAININGSGESCHIEDENIS", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
            if (history.isEmpty()) {
                item { Text("Je afgeronde trainingen verschijnen hier.", color = FitMuted, fontSize = 12.sp) }
            } else {
                items(history.take(5), key = { it.date }) { entry ->
                    HistoryCard(entry)
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text("PERSOONLIJKE RECORDS", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
            if (records.isEmpty()) {
                item { Text("Je records verschijnen zodra je gewichten registreert.", color = FitMuted, fontSize = 12.sp) }
            } else {
                items(records, key = { it.exercise }) { record -> RecordCard(record) }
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
private fun RecordCard(record: PersonalRecord) {
    Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = FitLime)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(record.exercise, color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("Hoogste geregistreerde gewicht", color = FitMuted, fontSize = 11.sp)
            }
            Text("${record.maxWeight} kg", color = FitLime, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
    }
}

@Composable
private fun HistoryCard(entry: WorkoutHistory) {
    val date = remember(entry.date) {
        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(entry.date))
    }
    Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FitLime)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(date, color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("${entry.exerciseCount} oefeningen · ${entry.completedSets} sets afgerond", color = FitMuted, fontSize = 11.sp)
            }
        }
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
