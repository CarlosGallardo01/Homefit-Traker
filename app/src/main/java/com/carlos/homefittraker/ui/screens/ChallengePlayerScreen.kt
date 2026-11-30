package com.carlos.homefittraker.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carlos.homefittraker.data.ChallengeExerciseItem
import com.carlos.homefittraker.data.CompletedWorkoutRecord
import com.carlos.homefittraker.data.ExerciseMode
import com.carlos.homefittraker.data.WorkoutHistoryStore
import com.carlos.homefittraker.utils.ExerciseTranslator
import com.carlos.homefittraker.utils.ReminderManager
import com.carlos.homefittraker.utils.getMuscleDrawable
import kotlinx.coroutines.delay
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

private enum class ChallengePhase { PREP, GET_READY, ACTIVE, REST, SUMMARY }
private enum class ExitOverlay { NONE, MOTIVATION, REASON }

@Composable
fun ChallengePlayerScreen(
    challengeTitle: String,
    dayNumber: Int = 1,
    initialExercises: List<ChallengeExerciseItem> = defaultDay1Exercises(),
    autoStart: Boolean = false,
    onExitWithoutSaving: () -> Unit,
    onCompleteAndOpenHistory: () -> Unit
) {
    val exercises = remember(initialExercises) {
        mutableStateListOf<ChallengeExerciseItem>().apply {
            addAll(initialExercises.ifEmpty { defaultDay1Exercises() })
        }
    }
    var phase by remember(initialExercises, autoStart) {
        mutableStateOf(if (autoStart) ChallengePhase.ACTIVE else ChallengePhase.PREP)
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var exitOverlay by remember { mutableStateOf(ExitOverlay.NONE) }

    var readySeconds by remember { mutableIntStateOf(10) }
    var activeSecondsLeft by remember(initialExercises, autoStart) { 
        mutableIntStateOf(if (autoStart) initialExercises.firstOrNull()?.value ?: 30 else 30) 
    }
    var restSecondsLeft by remember { mutableIntStateOf(15) }
    var isPaused by remember { mutableStateOf(false) }
    var totalElapsedSeconds by remember { mutableIntStateOf(0) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    val currentExercise = exercises.getOrNull(currentIndex)
    val remainingCount = (exercises.size - currentIndex).coerceAtLeast(1)

    LaunchedEffect(phase, isPaused, exitOverlay) {
        while ((phase == ChallengePhase.ACTIVE || phase == ChallengePhase.REST) && !isPaused && exitOverlay == ExitOverlay.NONE) {
            delay(1000L)
            totalElapsedSeconds++
        }
    }

    LaunchedEffect(phase, currentIndex, exitOverlay) {
        if (phase == ChallengePhase.GET_READY && exitOverlay == ExitOverlay.NONE) {
            readySeconds = 10
            while (readySeconds > 0 && phase == ChallengePhase.GET_READY && exitOverlay == ExitOverlay.NONE) {
                delay(1000L)
                readySeconds--
            }
            if (readySeconds == 0 && phase == ChallengePhase.GET_READY) {
                activeSecondsLeft = currentExercise?.value ?: 30
                isPaused = false
                phase = ChallengePhase.ACTIVE
            }
        }
    }

    LaunchedEffect(phase, currentIndex, isPaused, exitOverlay) {
        if (phase == ChallengePhase.ACTIVE &&
            currentExercise?.mode == ExerciseMode.SECONDS &&
            !isPaused &&
            exitOverlay == ExitOverlay.NONE
        ) {
            while (activeSecondsLeft > 0 && !isPaused && phase == ChallengePhase.ACTIVE && exitOverlay == ExitOverlay.NONE) {
                delay(1000L)
                activeSecondsLeft--
            }
            if (activeSecondsLeft == 0 && phase == ChallengePhase.ACTIVE) {
                if (currentIndex < exercises.lastIndex) {
                    currentIndex++
                    restSecondsLeft = 15
                    phase = ChallengePhase.REST
                } else {
                    phase = ChallengePhase.SUMMARY
                }
            }
        }
    }

    LaunchedEffect(phase, currentIndex, exitOverlay) {
        if (phase == ChallengePhase.REST && exitOverlay == ExitOverlay.NONE) {
            while (restSecondsLeft > 0 && phase == ChallengePhase.REST && exitOverlay == ExitOverlay.NONE) {
                delay(1000L)
                restSecondsLeft--
            }
            if (restSecondsLeft == 0 && phase == ChallengePhase.REST) {
                activeSecondsLeft = exercises[currentIndex].value
                isPaused = false
                phase = ChallengePhase.ACTIVE
            }
        }
    }

    BackHandler(enabled = phase != ChallengePhase.PREP && phase != ChallengePhase.SUMMARY) {
        exitOverlay = if (exitOverlay == ExitOverlay.NONE) ExitOverlay.MOTIVATION else ExitOverlay.NONE
    }

    fun startCurrentExercise() {
        activeSecondsLeft = exercises[currentIndex].value
        isPaused = false
        phase = ChallengePhase.ACTIVE
    }

    fun goToNext() {
        if (currentIndex < exercises.lastIndex) {
            currentIndex++
            restSecondsLeft = 15
            phase = ChallengePhase.REST
        } else {
            phase = ChallengePhase.SUMMARY
        }
    }

    var showScheduleSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        var translatedInstructions by remember(currentExercise?.id) {
            mutableStateOf<List<String>>(emptyList())
        }

        LaunchedEffect(currentExercise?.id) {
            currentExercise?.let { ex ->
                if (ex.instructions.isNotEmpty()) {
                    translatedInstructions = ExerciseTranslator.translateInstructionsToSpanish(ex.instructions)
                } else {
                    translatedInstructions = emptyList()
                }
            }
        }
        
        when (phase) {
            ChallengePhase.PREP -> {
                PrepExerciseListScreen(
                    dayNumber = dayNumber,
                    exercises = exercises,
                    onBack = onExitWithoutSaving,
                    onMoveUp = { idx ->
                        if (idx > 0) {
                            val item = exercises.removeAt(idx)
                            exercises.add(idx - 1, item)
                        }
                    },
                    onMoveDown = { idx ->
                        if (idx < exercises.lastIndex) {
                            val item = exercises.removeAt(idx)
                            exercises.add(idx + 1, item)
                        }
                    },
                    onEditItem = { idx -> editingIndex = idx },
                    onStart = {
                        currentIndex = 0
                        totalElapsedSeconds = 0
                        phase = ChallengePhase.GET_READY
                    }
                )
            }

            ChallengePhase.GET_READY -> {
                currentExercise?.let { ex ->
                    GetReadyScreen(
                        exercise = ex,
                        secondsLeft = readySeconds,
                        progress = (currentIndex + 1f) / exercises.size.coerceAtLeast(1),
                        onBackClick = { exitOverlay = ExitOverlay.MOTIVATION },
                        onSkip = { startCurrentExercise() }
                    )
                }
            }

            ChallengePhase.ACTIVE -> {
                currentExercise?.let { ex ->
                    ActiveExerciseScreen(
                        exercise = ex,
                        isFirstExercise = currentIndex == 0,
                        secondsLeft = activeSecondsLeft,
                        isPaused = isPaused,
                        progress = (currentIndex + 1f) / exercises.size.coerceAtLeast(1),
                        onBackClick = { exitOverlay = ExitOverlay.MOTIVATION },
                        onTogglePause = { isPaused = !isPaused },
                        onPrevious = {
                            if (currentIndex == 0) {
                                exitOverlay = ExitOverlay.MOTIVATION
                            } else {
                                currentIndex--
                                startCurrentExercise()
                            }
                        },
                        onCheckComplete = { goToNext() },
                        onSkipNext = { goToNext() },
                        translatedInstructions = translatedInstructions
                    )
                }
            }

            ChallengePhase.REST -> {
                currentExercise?.let { nextEx ->
                    RestBetweenExercisesScreen(
                        nextExercise = nextEx,
                        stepIndex = currentIndex + 1,
                        totalSteps = exercises.size,
                        restSecondsLeft = restSecondsLeft,
                        onAdd20s = { restSecondsLeft += 20 },
                        onSkipRest = { startCurrentExercise() }
                    )
                }
            }

            ChallengePhase.SUMMARY -> {
                WorkoutSummaryScreen(
                    challengeTitle = challengeTitle,
                    dayNumber = dayNumber,
                    exercisesCount = exercises.size,
                    totalSeconds = totalElapsedSeconds,
                    onSaveAndNext = { feeling, weightText ->
                        val estimatedCalories = ((totalElapsedSeconds / 60.0) * 6.5).toInt()
                        val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())
                        val currentTime = LocalTime.now().format(formatter)
                        
                        val isChallenge = exercises.size > 1
                        
                        WorkoutHistoryStore.saveRecord(
                            CompletedWorkoutRecord(
                                id = UUID.randomUUID().toString(),
                                title = challengeTitle,
                                dateStr = LocalDate.now().toString(),
                                time = currentTime,
                                durationSeconds = totalElapsedSeconds,
                                kcal = estimatedCalories,
                                gifUrl = if (exercises.isNotEmpty()) exercises.first().gifUrl else "",
                                isChallenge = isChallenge,
                                feeling = feeling,
                                weightText = weightText
                            )
                        )
                        showScheduleSheet = true
                    }
                )
            }
        }

        val context = LocalContext.current
        if (showScheduleSheet) {
            ScheduleNextWorkoutSheet(
                onSchedule = { date, time ->
                    showScheduleSheet = false
                    ReminderManager.scheduleReminder(
                        context = context,
                        date = date,
                        time = time,
                        challengeTitle = challengeTitle
                    )
                    onCompleteAndOpenHistory()
                },
                onSkip = {
                    showScheduleSheet = false
                    onCompleteAndOpenHistory()
                }
            )
        }

        if (exitOverlay == ExitOverlay.MOTIVATION) {
            ExitMotivationOverlay(
                remainingExercises = remainingCount,
                onContinue = { exitOverlay = ExitOverlay.NONE },
                onRestartExercise = {
                    exitOverlay = ExitOverlay.NONE
                    startCurrentExercise()
                },
                onDoLater = { exitOverlay = ExitOverlay.REASON }
            )
        } else if (exitOverlay == ExitOverlay.REASON) {
            ExitReasonOverlay(
                onBack = { exitOverlay = ExitOverlay.MOTIVATION },
                onConfirmExit = {
                    exitOverlay = ExitOverlay.NONE
                    onExitWithoutSaving()
                }
            )
        }
    }

    editingIndex?.let { idx ->
        val item = exercises[idx]
        var tempValue by remember(idx) { mutableIntStateOf(item.value) }
        AlertDialog(
            onDismissRequest = { editingIndex = null },
            title = { Text("Editar ${item.name}", fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(onClick = { if (tempValue > 2) tempValue -= if (item.mode == ExerciseMode.SECONDS) 5 else 1 }) {
                        Icon(Icons.Default.Remove, contentDescription = "Restar")
                    }
                    Text(
                        text = if (item.mode == ExerciseMode.SECONDS) "${tempValue}s" else "x$tempValue",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    FilledTonalIconButton(onClick = { tempValue += if (item.mode == ExerciseMode.SECONDS) 5 else 1 }) {
                        Icon(Icons.Default.Add, contentDescription = "Sumar")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    exercises[idx] = item.copy(value = tempValue)
                    editingIndex = null
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editingIndex = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PrepExerciseListScreen(
    dayNumber: Int,
    exercises: List<ChallengeExerciseItem>,
    onBack: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onEditItem: (Int) -> Unit,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text(
                text = "$dayNumber °Día",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Text(
            text = "Ejercicios (${exercises.size})",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(exercises, key = { _, it -> it.id }) { index, ex ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditItem(index) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            IconButton(onClick = { onMoveUp(index) }, enabled = index > 0, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Subir")
                            }
                            IconButton(onClick = { onMoveDown(index) }, enabled = index < exercises.lastIndex, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Bajar")
                            }
                        }
                        if (ex.gifUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            AsyncImage(
                                model = ex.gifUrl,
                                contentDescription = ex.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                text = if (ex.mode == ExerciseMode.SECONDS) formatSeconds(ex.value) else "x${ex.value}",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                        IconButton(onClick = { onEditItem(index) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar cantidad", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Button(
            onClick = onStart,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0066FF)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(56.dp)
        ) {
            Text("Comienzo", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}

@Composable
private fun GetReadyScreen(
    exercise: ChallengeExerciseItem,
    secondsLeft: Int,
    progress: Float,
    onBackClick: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Salir")
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (exercise.gifUrl.isNotBlank()) {
                AsyncImage(
                    model = exercise.gifUrl,
                    contentDescription = exercise.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
            Text("PREPARADOS", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0055FF))
            Spacer(modifier = Modifier.height(8.dp))
            Text(exercise.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .border(8.dp, Color(0xFF0066FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$secondsLeft", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(modifier = Modifier.width(24.dp))
                IconButton(onClick = onSkip) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Omitir", modifier = Modifier.size(40.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ActiveExerciseScreen(
    exercise: ChallengeExerciseItem,
    isFirstExercise: Boolean,
    secondsLeft: Int,
    isPaused: Boolean,
    progress: Float,
    onBackClick: () -> Unit,
    onTogglePause: () -> Unit,
    onPrevious: () -> Unit,
    onCheckComplete: () -> Unit,
    onSkipNext: () -> Unit,
    translatedInstructions: List<String> = emptyList()
) {
    val uriHandler = LocalUriHandler.current
    val muscleEs = remember(exercise.target) { ExerciseTranslator.translateMuscle(exercise.target) }
    val bodyPartEs = remember(exercise.bodyPart) { ExerciseTranslator.translateMuscle(exercise.bodyPart) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Salir")
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (exercise.gifUrl.isNotBlank()) {
                AsyncImage(
                    model = exercise.gifUrl,
                    contentDescription = exercise.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            Text(
                text = exercise.name,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (exercise.mode == ExerciseMode.SECONDS) formatSeconds(secondsLeft) else "×${exercise.value}",
                fontSize = 48.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )

            if (isFirstExercise) {
                Text(
                    text = "Primer ejercicio • Pulsa ⏮ para reiniciar",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Instrucciones",
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    if (translatedInstructions.isNotEmpty()) {
                        translatedInstructions.forEachIndexed { idx, ins ->
                            Text(
                                text = "${idx + 1}. $ins",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp
                            )
                        }
                    } else if (exercise.instructions.isNotEmpty()) {
                        exercise.instructions.forEachIndexed { idx, ins ->
                            Text(
                                text = "${idx + 1}. $ins",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp
                            )
                        }
                    } else {
                        Text(
                            text = "1. Mantén la postura firme y respira de manera constante.\n" +
                                    "2. Enfoca la tensión en ${muscleEs.lowercase()}.\n" +
                                    "3. Realiza el movimiento a un ritmo controlado sin usar impulso.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Zona principal", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = getMuscleDrawable(exercise.target)),
                            contentDescription = "Zona trabajada: $muscleEs",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Músculo objetivo: $muscleEs",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Área de trabajo: $bodyPartEs",
                            color = Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val query = URLEncoder.encode("${exercise.name} ejercicio tecnica", "UTF-8")
                    uriHandler.openUri("https://www.youtube.com/results?search_query=$query")
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF0000)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.PlayCircleFilled, contentDescription = "YouTube")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ver tutorial en YouTube", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(onClick = onPrevious, modifier = Modifier.size(58.dp)) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior")
            }

            if (exercise.mode == ExerciseMode.REPS) {
                Button(
                    onClick = onCheckComplete,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0055FF)),
                    modifier = Modifier.width(150.dp).height(58.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Completado", tint = Color.White, modifier = Modifier.size(32.dp))
                }
            } else {
                FilledTonalButton(
                    onClick = onTogglePause,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.width(150.dp).height(58.dp)
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "Pausar/Reanudar",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            FilledTonalIconButton(onClick = onSkipNext, modifier = Modifier.size(58.dp)) {
                Icon(Icons.Default.SkipNext, contentDescription = "Siguiente")
            }
        }
    }
}

@Composable
private fun RestBetweenExercisesScreen(
    nextExercise: ChallengeExerciseItem,
    stepIndex: Int,
    totalSteps: Int,
    restSecondsLeft: Int,
    onAdd20s: () -> Unit,
    onSkipRest: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0066FF))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("SIGUIENTE $stepIndex/$totalSteps", color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(nextExercise.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Text(
                    text = if (nextExercise.mode == ExerciseMode.SECONDS) formatSeconds(nextExercise.value) else "x${nextExercise.value}",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (nextExercise.gifUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                AsyncImage(
                    model = nextExercise.gifUrl,
                    contentDescription = nextExercise.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("DESCANSO", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(formatSeconds(restSecondsLeft), color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = onAdd20s,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Text("+20s", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Button(
                onClick = onSkipRest,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Text("OMITIR", color = Color(0xFF0066FF), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun ExitMotivationOverlay(
    remainingExercises: Int,
    onContinue: () -> Unit,
    onRestartExercise: () -> Unit,
    onDoLater: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White.copy(alpha = 0.96f))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("💪", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Solo quedan $remainingExercises ejercicios.", fontSize = 18.sp, color = Color(0xFF0055FF), fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "¡Has llegado tan lejos!\nContinuemos.",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                color = Color.Black
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onContinue,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0055FF)),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Sigue ejercitándote", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(modifier = Modifier.height(12.dp))
            FilledTonalButton(
                onClick = onRestartExercise,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Reiniciar este ejercicio", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Hacerlo luego",
                color = Color.DarkGray,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable { onDoLater() }.padding(8.dp)
            )
        }
    }
}

@Composable
private fun ExitReasonOverlay(
    onBack: () -> Unit,
    onConfirmExit: () -> Unit
) {
    val reasons = listOf("Solo echaba un vistazo", "Muy difícil", "No sé cómo hacerlo")
    var selectedReason by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0066FF).copy(alpha = 0.95f))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text("Salir", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(20.dp))
        reasons.forEach { reason ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selectedReason == reason) Color.White else Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clickable { selectedReason = reason }
            ) {
                Text(
                    text = reason,
                    color = if (selectedReason == reason) Color(0xFF0066FF) else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onConfirmExit) {
                Text("Salir >", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun WorkoutSummaryScreen(
    challengeTitle: String,
    dayNumber: Int,
    exercisesCount: Int,
    totalSeconds: Int,
    onSaveAndNext: (feeling: String, weightText: String) -> Unit
) {
    var selectedFeeling by remember { mutableStateOf("Adecuado") }
    var weightInput by remember { mutableStateOf("72.5") }
    var isKg by remember { mutableStateOf(true) }
    val calories = String.format(Locale.getDefault(), "%.1f", (totalSeconds / 60.0) * 6.5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("¡Genial, has completado el ejercicio!", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Text("$dayNumber °Día • $challengeTitle", color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                SummaryStat("Ejercicios", "$exercisesCount")
                SummaryStat("Calorías", calories)
                SummaryStat("Tiempo", formatSeconds(totalSeconds))
            }
        }

        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("¿Cómo te sientes?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("Muy difícil" to "😫", "Adecuado" to "🙂", "Demasiado fácil" to "😌").forEach { (label, emoji) ->
                        val selected = selectedFeeling == label
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) Color(0xFFFFD54F).copy(alpha = 0.35f) else Color.Transparent)
                                .clickable { selectedFeeling = label }
                                .padding(10.dp)
                        ) {
                            Text(emoji, fontSize = 32.sp)
                            Text(label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Peso", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    FilterChip(selected = isKg, onClick = { isKg = true }, label = { Text("KG") })
                    Spacer(modifier = Modifier.width(6.dp))
                    FilterChip(selected = !isKg, onClick = { isKg = false }, label = { Text("LB") })
                }
            }
        }

        Button(
            onClick = { onSaveAndNext(selectedFeeling, "$weightInput ${if (isKg) "kg" else "lb"}") },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0066FF)),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text("Siguiente", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0055FF))
    }
}

private fun formatSeconds(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.getDefault(), "%02d:%02d", m, s)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleNextWorkoutSheet(
    onSchedule: (LocalDate, LocalTime) -> Unit,
    onSkip: () -> Unit
) {
    var selectedDate by remember { mutableStateOf(LocalDate.now().plusDays(1)) }
    val dates = remember { (0..6).map { LocalDate.now().plusDays(it.toLong()) } }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onSkip,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Programa tu siguiente entrenamiento",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dates) { date ->
                    val isSelected = date == selectedDate
                    val dayName = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).replaceFirstChar { it.uppercase() }
                    
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .width(60.dp)
                            .clickable { selectedDate = date }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = dayName,
                                fontSize = 12.sp,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = date.dayOfMonth.toString(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            val timePickerState = rememberTimePickerState(
                initialHour = LocalTime.now().hour,
                initialMinute = LocalTime.now().minute,
                is24Hour = false
            )
            
            TimePicker(state = timePickerState)
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(
                onClick = {
                    onSchedule(selectedDate, LocalTime.of(timePickerState.hour, timePickerState.minute))
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(25.dp)
            ) {
                Text("Listo", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            TextButton(onClick = onSkip) {
                Text(
                    text = "No quiero ser recordado",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.Underline
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun defaultDay1Exercises() = listOf(
    ChallengeExerciseItem("1", "Saltos de tijera", ExerciseMode.SECONDS, 30, target = "cardio", bodyPart = "full body"),
    ChallengeExerciseItem("2", "Sentadillas", ExerciseMode.REPS, 10, target = "legs", bodyPart = "legs"),
    ChallengeExerciseItem("3", "Flexiones en Caja", ExerciseMode.REPS, 12, target = "chest", bodyPart = "chest"),
    ChallengeExerciseItem("4", "Crunch Abdominales", ExerciseMode.REPS, 14, target = "abs", bodyPart = "abs"),
    ChallengeExerciseItem("5", "Estiramiento de cobra", ExerciseMode.SECONDS, 30, target = "back", bodyPart = "back")
)