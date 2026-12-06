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

private data class WorkoutExerciseResult(
    val name: String,
    val sets: Int,
    val reps: Int,
    val weight: Int,
    val completedSets: Int
)

private data class WorkoutHistory(
    val date: Long,
    val exerciseCount: Int,
    val completedSets: Int,
    val details: List<WorkoutExerciseResult> = emptyList()
)
private data class PersonalRecord(val exercise: String, val maxWeight: Int, val updatedAt: Long)

private object WorkoutStorage {
    private const val PREFS = "fittrack_workouts"
    private const val EXERCISES = "current_exercises"
    private const val ACTIVE = "workout_active"
    private const val HISTORY = "workout_history"
    private const val RECORDS = "personal_records"
    private const val REST_SECONDS = "rest_seconds"
    private const val REST_ACTIVE = "rest_active"
    private const val REST_DEADLINE = "rest_deadline_millis"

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

    fun loadRestSeconds(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedSeconds = prefs.getInt(REST_SECONDS, 90).coerceIn(0, 3600)
        val running = prefs.getBoolean(REST_ACTIVE, false)
        val deadline = prefs.getLong(REST_DEADLINE, 0L)
        if (running && deadline > 0L) {
            return (((deadline - System.currentTimeMillis()).coerceAtLeast(0L)) / 1000L)
                .toInt().coerceIn(0, 3600)
        }
        return savedSeconds
    }

    fun loadRestActive(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val running = prefs.getBoolean(REST_ACTIVE, false)
        val deadline = prefs.getLong(REST_DEADLINE, 0L)
        return running && (deadline <= 0L || deadline > System.currentTimeMillis())
    }

    fun saveRestTimer(context: Context, seconds: Int, running: Boolean) {
        val safeSeconds = seconds.coerceIn(0, 3600)
        val isRunning = running && safeSeconds > 0
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(REST_SECONDS, safeSeconds)
            .putBoolean(REST_ACTIVE, isRunning)
            .putLong(REST_DEADLINE, if (isRunning) System.currentTimeMillis() + safeSeconds * 1000L else 0L)
            .apply()
    }

    fun loadHistory(context: Context): List<WorkoutHistory> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(HISTORY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                WorkoutHistory(
                    item.getLong("date"),
                    item.getInt("exerciseCount"),
                    item.getInt("completedSets"),
                    item.optJSONArray("details")?.let { details ->
                        (0 until details.length()).map { detailIndex ->
                            val detail = details.getJSONObject(detailIndex)
                            WorkoutExerciseResult(
                                detail.getString("name"),
                                detail.optInt("sets", 0),
                                detail.optInt("reps", 0),
                                detail.optInt("weight", 0),
                                detail.optInt("completedSets", 0)
                            )
                        }
                    } ?: emptyList()
                )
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
                put("details", JSONArray().apply {
                    it.details.forEach { detail ->
                        put(JSONObject().apply {
                            put("name", detail.name)
                            put("sets", detail.sets)
                            put("reps", detail.reps)
                            put("weight", detail.weight)
                            put("completedSets", detail.completedSets)
                        })
                    }
                })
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
fun TrainingScreen(modifier: Modifier = Modifier, language: String = "nl") {
    val isEnglish = language == "en"
    val context = LocalContext.current
    var active by remember { mutableStateOf(WorkoutStorage.loadActive(context)) }
    var showAdd by remember { mutableStateOf(false) }
    var nextId by remember { mutableIntStateOf((WorkoutStorage.loadExercises(context).maxOfOrNull { it.id } ?: 0) + 1) }
    var exercises by remember { mutableStateOf(WorkoutStorage.loadExercises(context)) }
    var history by remember { mutableStateOf(WorkoutStorage.loadHistory(context)) }
    var records by remember { mutableStateOf(WorkoutStorage.loadRecords(context)) }
    var restSeconds by remember { mutableIntStateOf(WorkoutStorage.loadRestSeconds(context)) }
    var restActive by remember { mutableStateOf(WorkoutStorage.loadRestActive(context)) }

    LaunchedEffect(exercises) { WorkoutStorage.saveExercises(context, exercises) }
    LaunchedEffect(active) { WorkoutStorage.saveActive(context, active) }
    LaunchedEffect(restActive, restSeconds) {
        WorkoutStorage.saveRestTimer(context, restSeconds, restActive)
    }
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
            val completedExercises = exercises.filter { it.completedSets > 0 }
            val details = completedExercises.map {
                WorkoutExerciseResult(it.name, it.sets, it.reps, it.weight, it.completedSets)
            }
            WorkoutStorage.addHistory(
                context,
                WorkoutHistory(System.currentTimeMillis(), completedExercises.size, completed, details)
            )
            history = WorkoutStorage.loadHistory(context)
        }
        exercises = exercises.map { it.copy(completedSets = 0) }
        active = false
        restActive = false
        restSeconds = 90
    }

    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text(if (isEnglish) "TRAINING" else "TRAINING", color = FitLime, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text(if (isEnglish) "Your workout" else "Jouw workout", color = FitText, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text(if (isEnglish) "Your workout is automatically saved on this device." else "Je training wordt automatisch op dit toestel bewaard.", color = FitMuted, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))

        Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (active) if (isEnglish) "WORKOUT IN PROGRESS" else "WORKOUT BEZIG" else if (isEnglish) "READY TO START" else "KLAAR OM TE STARTEN", color = FitCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                        Text(if (active) if (isEnglish) "Stay strong. Set by set." else "Blijf sterk. Set voor set." else if (isEnglish) "Strength training" else "Krachttraining", color = FitText, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.size(46.dp).background(FitSurfaceAlt, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = FitLime)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryPill(if (isEnglish) "${exercises.size} exercises" else "${exercises.size} oefeningen")
                    SummaryPill("${exercises.sumOf { it.sets }} ${if (isEnglish) "sets" else "sets"}")
                }
                Button(
                    onClick = { active = !active },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (active) FitSurfaceAlt else FitLime, contentColor = if (active) FitText else FitBackground),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text(if (active) if (isEnglish) "Pause workout" else "Workout pauzeren" else if (isEnglish) "Resume / start workout" else "Workout hervatten / starten", fontWeight = FontWeight.Bold)
                }
                if (active) {
                    OutlinedButton(onClick = { completeWorkout() }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isEnglish) "Finish and save workout" else "Training afronden en opslaan", color = FitCyan)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = FitCyan)
                    Text(if (isEnglish) " REST TIMER" else " RUSTTIMER", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Spacer(Modifier.weight(1f))
                    Text(String.format(Locale.getDefault(), "%02d:%02d", restSeconds / 60, restSeconds % 60), color = FitLime, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { (restSeconds / 90f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = FitCyan,
                    trackColor = FitSurfaceAlt
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { restSeconds = 90; restActive = false }) { Text("90 sec", color = FitText) }
                    OutlinedButton(onClick = { restSeconds = (restSeconds + 15).coerceAtMost(3600) }) { Text("+15 sec", color = FitText) }
                    Button(
                        onClick = { if (restActive) restActive = false else restActive = true },
                        colors = ButtonDefaults.buttonColors(containerColor = FitLime, contentColor = FitBackground)
                    ) { Text(if (restActive) "Pauze" else "Start", fontWeight = FontWeight.Bold) }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (isEnglish) "EXERCISES" else "OEFENINGEN", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = null, tint = FitLime)
                Text(if (isEnglish) "Add" else "Toevoegen", color = FitLime)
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
                    language = language,
                    onCompleteSet = {
                        val completedExercise = exercises.firstOrNull { it.id == exercise.id }
                        if (completedExercise != null && completedExercise.completedSets < completedExercise.sets) {
                            WorkoutStorage.saveRecord(context, completedExercise.name, completedExercise.weight)
                            records = WorkoutStorage.loadRecords(context)
                            exercises = exercises.map {
                                if (it.id == exercise.id) it.copy(completedSets = it.completedSets + 1) else it
                            }
                        }
                        restSeconds = 90
                        restActive = true
                    },
                    onAddWeight = {
                        val updatedWeight = exercise.weight + 2
                        exercises = exercises.map { if (it.id == exercise.id) it.copy(weight = updatedWeight) else it }
                    },
                    onRemoveWeight = {
                        exercises = exercises.map { if (it.id == exercise.id) it.copy(weight = (it.weight - 2).coerceAtLeast(0)) else it }
                    }
                )
            }
            if (exercises.isEmpty()) {
                item { Text(if (isEnglish) "Add your first exercise to build your workout." else "Voeg je eerste oefening toe om je workout op te bouwen.", color = FitMuted, modifier = Modifier.padding(vertical = 24.dp)) }
            }
            item {
                Text(if (isEnglish) "WORKOUT HISTORY" else "TRAININGSGESCHIEDENIS", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
            if (history.isEmpty()) {
                item { Text(if (isEnglish) "Your completed workouts will appear here." else "Je afgeronde trainingen verschijnen hier.", color = FitMuted, fontSize = 12.sp) }
            } else {
                items(history.take(5), key = { it.date }) { entry ->
                    HistoryCard(entry, language)
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text(if (isEnglish) "PERSONAL RECORDS" else "PERSOONLIJKE RECORDS", color = FitMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
            if (records.isEmpty()) {
                item { Text(if (isEnglish) "Your records will appear when you log weights." else "Je records verschijnen zodra je gewichten registreert.", color = FitMuted, fontSize = 12.sp) }
            } else {
                items(records, key = { it.exercise }) { record -> RecordCard(record, language) }
            }
        }
    }

    if (showAdd) {
        AddExerciseDialog(
            language = language,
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
private fun RecordCard(record: PersonalRecord, language: String) {
    val isEnglish = language == "en"
    Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = FitLime)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(record.exercise, color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(if (isEnglish) "Highest recorded weight" else "Hoogste geregistreerde gewicht", color = FitMuted, fontSize = 11.sp)
            }
            Text("${record.maxWeight} kg", color = FitLime, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
    }
}

@Composable
private fun HistoryCard(entry: WorkoutHistory, language: String) {
    val isEnglish = language == "en"
    val date = remember(entry.date) {
        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(entry.date))
    }
    Card(colors = CardDefaults.cardColors(containerColor = FitSurface), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FitLime)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(date, color = FitText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(if (isEnglish) "${entry.exerciseCount} exercises · ${entry.completedSets} sets completed" else "${entry.exerciseCount} oefeningen · ${entry.completedSets} sets afgerond", color = FitMuted, fontSize = 11.sp)
                entry.details.forEach { detail ->
                    Text(
                        "• ${detail.name}: ${detail.completedSets} × ${detail.reps} · ${if (detail.weight > 0) "${detail.weight} kg" else if (isEnglish) "Bodyweight" else "Eigen gewicht"}",
                        color = FitCyan,
                        fontSize = 11.sp
                    )
                }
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
    language: String,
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
                    Text(if (language == "en") "${exercise.sets} sets × ${exercise.reps} reps" else "${exercise.sets} sets × ${exercise.reps} herhalingen", color = FitMuted, fontSize = 12.sp)
                    Text(if (exercise.weight == 0) if (language == "en") "Bodyweight" else "Eigen lichaamsgewicht" else "${exercise.weight} kg", color = FitText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onRemoveWeight, enabled = enabled && exercise.weight > 0) {
                    Icon(Icons.Default.Remove, contentDescription = if (language == "en") "Decrease weight" else "Gewicht verlagen", tint = FitMuted)
                }
                IconButton(onClick = onAddWeight, enabled = enabled) {
                    Icon(Icons.Default.Add, contentDescription = if (language == "en") "Increase weight" else "Gewicht verhogen", tint = FitLime)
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
private fun AddExerciseDialog(language: String, onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    val isEnglish = language == "en"
    val choices = listOf("Squat", "Deadlift", "Bench press", "Shoulder press", "Lat pulldown", "Lunges", "Bicep curl", "Plank")
    var selected by remember { mutableStateOf(choices.first()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FitSurface,
        title = { Text(if (isEnglish) "Add exercise" else "Oefening toevoegen", color = FitText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isEnglish) "Choose an exercise for your workout plan." else "Kies een oefening voor je trainingsschema.", color = FitMuted, fontSize = 13.sp)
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
                Text(if (isEnglish) "Add" else "Toevoegen", color = FitLime, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isEnglish) "Cancel" else "Annuleren", color = FitMuted) } }
    )
}
