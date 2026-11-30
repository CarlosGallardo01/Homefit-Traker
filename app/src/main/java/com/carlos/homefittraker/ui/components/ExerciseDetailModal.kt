package com.carlos.homefittraker.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.ImageLoader
import coil.compose.AsyncImage
import com.carlos.homefittraker.data.DatasetExercise
import com.carlos.homefittraker.utils.ExerciseTranslator
import com.carlos.homefittraker.utils.getMuscleDrawable
import java.net.URLEncoder
import java.util.Locale


@Composable
fun ExerciseDetailModal(
    exercise: DatasetExercise,
    imageLoader: ImageLoader? = null,
    initialDurationSeconds: Int = 30,
    onDurationChanged: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    onStartExercise: (DatasetExercise, Int) -> Unit = { _, _ -> }
) {
    var durationSeconds by remember(exercise.id, initialDurationSeconds) {
        mutableIntStateOf(initialDurationSeconds)
    }
    val uriHandler = LocalUriHandler.current

    val exerciseNameEs = remember(exercise.name) {
        ExerciseTranslator.translateExerciseName(exercise.name)
    }
    val muscleEs = remember(exercise.target) {
        ExerciseTranslator.translateMuscle(exercise.target)
    }
    val bodyPartEs = remember(exercise.bodyPart) {
        ExerciseTranslator.translateMuscle(exercise.bodyPart)
    }

    var translatedInstructions by remember(exercise.id) {
        mutableStateOf<List<String>>(emptyList())
    }
    var isTranslating by remember(exercise.id) {
        mutableStateOf(exercise.instructions.isNotEmpty())
    }

    LaunchedEffect(exercise.id) {
        if (exercise.instructions.isNotEmpty()) {
            isTranslating = true
            translatedInstructions = ExerciseTranslator.translateInstructionsToSpanish(exercise.instructions)
            isTranslating = false
        }
    }

    val minutes = durationSeconds / 60
    val seconds = durationSeconds % 60
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = exerciseNameEs,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Cerrar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (imageLoader != null) {
                                AsyncImage(
                                    model = exercise.gifUrl,
                                    imageLoader = imageLoader,
                                    contentDescription = "Animación de $exerciseNameEs",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = exercise.gifUrl,
                                    contentDescription = "Animación de $exerciseNameEs",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Duración del ejercicio",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                FilledIconButton(
                                    onClick = {
                                        if (durationSeconds > 5) {
                                            durationSeconds -= 5
                                            onDurationChanged(durationSeconds)
                                        }
                                    },
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "-5 seg")
                                }

                                Spacer(modifier = Modifier.width(20.dp))

                                Text(
                                    text = timeFormatted,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 32.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(modifier = Modifier.width(20.dp))

                                FilledIconButton(
                                    onClick = {
                                        if (durationSeconds < 300) {
                                            durationSeconds += 5
                                            onDurationChanged(durationSeconds)
                                        }
                                    },
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "+5 seg")
                                }
                            }
                        }
                    }

                    item {
                        Column {
                            Text("Músculos a trabajar", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                InfoTagChip(Icons.Outlined.FitnessCenter, muscleEs.uppercase())
                                if (!bodyPartEs.equals(muscleEs, ignoreCase = true)) {
                                    InfoTagChip(Icons.Outlined.AccessibilityNew, bodyPartEs.uppercase())
                                }
                            }
                        }
                    }

                    item {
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

                                when {
                                    isTranslating -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Traduciendo instrucciones...",
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    translatedInstructions.isNotEmpty() -> {
                                        val textEs = translatedInstructions.mapIndexed { index, step ->
                                            "${index + 1}. $step"
                                        }.joinToString("\n\n")
                                        Text(
                                            text = textEs,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 20.sp
                                        )
                                    }
                                    else -> {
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
                        }
                    }

                    item {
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
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )

                                Spacer(modifier = Modifier.height(14.dp))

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

                    item {
                        OutlinedButton(
                            onClick = {
                                val query = URLEncoder.encode("$exerciseNameEs ejercicio tecnica", "UTF-8")
                                uriHandler.openUri("https://www.youtube.com/results?search_query=$query")
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFFF0000)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayCircleFilled, contentDescription = "YouTube")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ver tutorial en YouTube", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            onDismiss()
                            onStartExercise(exercise, durationSeconds)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Empezar rutina ($timeFormatted)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}