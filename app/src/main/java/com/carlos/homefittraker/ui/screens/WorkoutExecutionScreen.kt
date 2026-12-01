package com.carlos.homefittraker.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.background
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.ui.platform.LocalContext
import com.carlos.homefittraker.data.AppSettingsStore
import com.carlos.homefittraker.data.ChallengeExerciseItem
import com.carlos.homefittraker.data.ChallengePlanGenerator
import com.carlos.homefittraker.data.DatasetExercise
import com.carlos.homefittraker.data.ExerciseRepository
import com.carlos.homefittraker.ui.components.ExerciseDetailModal
import com.carlos.homefittraker.utils.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun WorkoutExecutionScreen(
    detail: EjerciciosSubScreen.WorkoutDetail,
    onBack: () -> Unit,
    onStartChallenge: (Int, List<ChallengeExerciseItem>) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    DisposableEffect(AppSettingsStore.keepScreenOn) {
        val activity = context.findActivity()
        val window = activity?.window
        if (AppSettingsStore.keepScreenOn && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (AppSettingsStore.keepScreenOn && window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    var selectedDay by remember { mutableIntStateOf(1) }
    var allExercises by remember { mutableStateOf<List<DatasetExercise>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var detailExerciseToShow by remember { mutableStateOf<DatasetExercise?>(null) }
    val checkedExercises = remember { mutableStateListOf<String>() }
    val customDurations = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            allExercises = ExerciseRepository.fetchHomeEquipmentExercises()
            isLoading = false
        }
    }

    val routineExercises = remember(allExercises, selectedDay, detail.title) {
        ChallengePlanGenerator.getExercisesForDay(
            allExercises = allExercises,
            challengeTitle = detail.title,
            dayNumber = selectedDay,
            count = 12 // Se cambia el conteo local de 5 a 12
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = detail.themeColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                    if (detail.imageUrl != null) {
                        // El fondo base azul oscuro
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(detail.themeColor)
                        )
                        // La imagen cubriendo toda la tarjeta
                        AsyncImage(
                            model = detail.imageUrl,
                            contentDescription = "Background",
                            contentScale = ContentScale.Crop, 
                            modifier = Modifier.fillMaxSize(),
                            alpha = 1f 
                        )
                        // Gradiente para oscurecer la parte izquierda y poder leer el texto
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            detail.themeColor, // 100% Sólido a la izquierda
                                            detail.themeColor.copy(alpha = 0.8f), // Casi sólido cubriendo el texto central
                                            detail.themeColor.copy(alpha = 0.5f), // Semitransparente pasando la mitad
                                            Color.Transparent // Transparente a la derecha (solo donde está el modelo)
                                        ),
                                        startX = 0f,
                                        endX = 750f // Ajuste exacto para que el color NO pase al personaje
                                    )
                                )
                        )
                    } else {
                         Box(modifier = Modifier.fillMaxSize().background(detail.themeColor))
                    }
                    Column(modifier = Modifier.padding(20.dp).fillMaxWidth(if(detail.imageUrl != null) 0.65f else 1f)) {
                        IconButton(
                            onClick = onBack,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = detail.badge,
                            color = Color(0xFFFFE0B2), // Color crema para el texto del badge
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = detail.title,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 28.sp, // Título un poco más grande
                            lineHeight = 32.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = detail.subtitle,
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 15.sp, // Subtítulo un poco más grande
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Progreso de días".tr("Day Progress"),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(14) { idx ->
                    val dayNum = idx + 1
                    val isSelected = dayNum == selectedDay
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(width = 68.dp, height = 64.dp)
                            .clickable { selectedDay = dayNum }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "DÍA".tr("DAY"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$dayNum",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Ejercicios para el Día".tr("Exercises for Day") + " $selectedDay",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(routineExercises, key = { "${selectedDay}_${it.id}" }) { ex ->
                val isAdded = checkedExercises.contains(ex.id)
                com.carlos.homefittraker.ui.components.DatasetExerciseRowCard(
                    exercise = ex,
                    isAdded = isAdded,
                    onClick = { detailExerciseToShow = ex },
                    onToggleAdd = {
                        if (isAdded) checkedExercises.remove(ex.id)
                        else checkedExercises.add(ex.id)
                    }
                )
            }
        }

        item {
            Button(
                onClick = {
                    val challengeItems = ChallengePlanGenerator.toChallengeItems(
                        exercises = routineExercises,
                        dayNumber = selectedDay,
                        challengeTitle = detail.title,
                        customDurations = customDurations.toMap()
                    )
                    onStartChallenge(selectedDay, challengeItems)
                },
                enabled = routineExercises.isNotEmpty(),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("INICIAR ENTRENAMIENTO DÍA".tr("START WORKOUT DAY") + " $selectedDay", fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    detailExerciseToShow?.let { exercise ->
        ExerciseDetailModal(
            exercise = exercise,
            imageLoader = null,
            initialDurationSeconds = customDurations[exercise.id] ?: 30,
            onDurationChanged = { newSeconds ->
                customDurations[exercise.id] = newSeconds
            },
            onDismiss = { detailExerciseToShow = null },
            onStartExercise = { selectedEx, durationSeconds ->
                customDurations[selectedEx.id] = durationSeconds
                val singleItem = ChallengePlanGenerator.toSingleChallengeItem(
                    exercise = selectedEx,
                    durationSeconds = durationSeconds
                )
                onStartChallenge(selectedDay, listOf(singleItem))
            }
        )
    }
}