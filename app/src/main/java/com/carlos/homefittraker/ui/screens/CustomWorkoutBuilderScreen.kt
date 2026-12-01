package com.carlos.homefittraker.ui.screens

import android.os.Build.VERSION.SDK_INT
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.carlos.homefittraker.data.ChallengeExerciseItem
import com.carlos.homefittraker.data.DatasetExercise
import com.carlos.homefittraker.data.ExerciseMode
import com.carlos.homefittraker.data.ExerciseRepository
import com.carlos.homefittraker.ui.components.ExerciseDetailModal
import com.carlos.homefittraker.ui.components.SelectableChip
import com.carlos.homefittraker.utils.ExerciseTranslator
import com.carlos.homefittraker.utils.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.filled.Check

@Composable
fun CustomWorkoutBuilderScreen(
    onBack: () -> Unit,
    onStartWorkout: (List<ChallengeExerciseItem>) -> Unit
) {
    val context = LocalContext.current
    val customDurations = remember { mutableStateMapOf<String, Int>() }
    val gifImageLoader = remember {
        ImageLoader.Builder(context)
            .components {
                if (SDK_INT >= 28) add(ImageDecoderDecoder.Factory())
                else add(GifDecoder.Factory())
            }
            .build()
    }

    var allExercises by remember { mutableStateOf<List<DatasetExercise>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedBodyPart by remember { mutableStateOf("Todos".tr("All")) }
    val selectedForCustomRoutine = remember { mutableStateListOf<DatasetExercise>() }
    var detailExerciseToShow by remember { mutableStateOf<DatasetExercise?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            allExercises = ExerciseRepository.fetchHomeEquipmentExercises()
            isLoading = false
        }
    }

    val bodyParts = remember(allExercises) {
        listOf("Todos".tr("All")) + allExercises.map { it.bodyPart }.distinct()
    }

    val filteredExercises = remember(allExercises, searchQuery, selectedBodyPart) {
        allExercises.filter { ex ->
            val nameEs = ExerciseTranslator.translateExerciseName(ex.name)
            val targetEs = ExerciseTranslator.translateMuscle(ex.target)
            val bodyPartEs = ExerciseTranslator.translateMuscle(ex.bodyPart)

            val matchesSearch = searchQuery.isBlank() ||
                    ex.name.contains(searchQuery, ignoreCase = true) ||
                    nameEs.contains(searchQuery, ignoreCase = true) ||
                    ex.target.contains(searchQuery, ignoreCase = true) ||
                    targetEs.contains(searchQuery, ignoreCase = true) ||
                    bodyPartEs.contains(searchQuery, ignoreCase = true) ||
                    ex.equipment.contains(searchQuery, ignoreCase = true)

            val matchesPart = selectedBodyPart == "Todos".tr("All") ||
                    ex.bodyPart.equals(selectedBodyPart, ignoreCase = true)

            matchesSearch && matchesPart
        }
    }

    Scaffold(
        floatingActionButton = {
            if (selectedForCustomRoutine.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        val items = selectedForCustomRoutine.mapIndexed { index, ex ->
                            val durationOrReps = customDurations[ex.id] ?: 12 // Usar el valor elegido por el usuario o 12 por defecto
                            val mode = if ((customDurations[ex.id] ?: 0) > 30) ExerciseMode.SECONDS else ExerciseMode.REPS

                            ChallengeExerciseItem(
                                id = "custom_${index}_${ex.id}",
                                name = ExerciseTranslator.translateExerciseName(ex.name),
                                mode = mode,
                                value = durationOrReps,
                                gifUrl = ex.gifUrl,
                                target = ex.target,
                                bodyPart = ex.bodyPart,
                                instructions = ex.instructions
                            )
                        }
                        onStartWorkout(items)
                    },
                    containerColor = Color(0xFFFF5252), // Naranja-rojo
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(imageVector = Icons.Filled.Check, contentDescription = "Empezar", modifier = Modifier.size(32.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                    Column {
                        Text(
                            text = "Crea tu Entrenamiento".tr("Create Your Workout"),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${selectedForCustomRoutine.size} " + "ejercicios seleccionados".tr("exercises selected"),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Buscar por nombre, músculo o equipo...".tr("Search by name, muscle or equipment...")) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            shape = CircleShape,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(bodyParts) { part ->
                val labelEs = if (part == "Todos".tr("All")) "Todos".tr("All") else ExerciseTranslator.translateMuscle(part)
                SelectableChip(
                    text = labelEs,
                    selected = selectedBodyPart == part,
                    onClick = { selectedBodyPart = part }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Cargando catálogo con equipo para casa...".tr("Loading equipment catalog..."), fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredExercises, key = { it.id }) { exercise ->
                    val isAdded = selectedForCustomRoutine.any { it.id == exercise.id }
                    com.carlos.homefittraker.ui.components.DatasetExerciseRowCard(
                        exercise = exercise,
                        imageLoader = gifImageLoader,
                        isAdded = isAdded,
                        customDuration = customDurations[exercise.id],
                        onCustomDurationClick = {
                            val current = customDurations[exercise.id] ?: 12
                            customDurations[exercise.id] = if (current == 12) 45 else 12
                        },
                        onClick = { detailExerciseToShow = exercise },
                        onToggleAdd = {
                            if (isAdded) selectedForCustomRoutine.removeAll { it.id == exercise.id }
                            else selectedForCustomRoutine.add(exercise)
                        }
                    )
                }
            }
        }
    }

    detailExerciseToShow?.let { exercise ->
        ExerciseDetailModal(
            exercise = exercise,
            imageLoader = gifImageLoader,
            onDismiss = { detailExerciseToShow = null },
            onStartExercise = { chosenExercise, seconds ->
                detailExerciseToShow = null
                // Actualmente la vista Modal de detalle permite "Iniciar", 
                // para rutinas personalizadas solo dejamos añadir, así que ignoramos
            }
        )
    }
}
}