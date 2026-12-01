package com.carlos.homefittraker.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlos.homefittraker.data.AppSettingsStore
import com.carlos.homefittraker.data.AuthManager
import com.carlos.homefittraker.data.WeightHistoryStore
import com.carlos.homefittraker.data.WorkoutHistoryStore
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesEntrenamientoScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentGender by remember { mutableStateOf(AppSettingsStore.gender) }
    var musicEnabled by remember { mutableStateOf(AppSettingsStore.musicEnabled) }
    var workoutMode by remember { mutableStateOf(AppSettingsStore.workoutMode) }
    var restTimerSeconds by remember { mutableIntStateOf(AppSettingsStore.restTimerSeconds) }
    var prepTimerSeconds by remember { mutableIntStateOf(AppSettingsStore.prepTimerSeconds) }

    // Control de diálogos modales
    var showGenderDialog by remember { mutableStateOf(false) }
    var showWorkoutModeDialog by remember { mutableStateOf(false) }
    var showRestTimerDialog by remember { mutableStateOf(false) }
    var showPrepTimerDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    var isResetting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ajustes de entrenamiento",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // 1. Género
                    TrainingSettingItem(
                        icon = Icons.Filled.Person,
                        iconBg = Color(0xFFE91E63),
                        title = "Género",
                        subtitle = currentGender,
                        onClick = { showGenderDialog = true }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    // 2. Música
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF9C27B0)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Música",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (musicEnabled) "Activado" else "Desactivado",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = musicEnabled,
                            onCheckedChange = { checked ->
                                musicEnabled = checked
                                AppSettingsStore.saveMusicEnabled(context, checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFFFF5722)
                            )
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    // 3. Modo por repeticiones / tiempo
                    TrainingSettingItem(
                        icon = Icons.Filled.Repeat,
                        iconBg = Color(0xFF2196F3),
                        title = "Modo por repeticiones / tiempo",
                        subtitle = workoutMode,
                        onClick = { showWorkoutModeDialog = true }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    // 4. Temporizador de descanso
                    TrainingSettingItem(
                        icon = Icons.Filled.Timer,
                        iconBg = Color(0xFFFF9800),
                        title = "Temporizador de descanso",
                        subtitle = if (restTimerSeconds == 30) "30s (Predeterminado)" else "${restTimerSeconds}s",
                        onClick = { showRestTimerDialog = true }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    // 5. Temporizador de preparación
                    TrainingSettingItem(
                        icon = Icons.Filled.Timer,
                        iconBg = Color(0xFF00BCD4),
                        title = "Temporizador de preparación",
                        subtitle = "${prepTimerSeconds}s",
                        onClick = { showPrepTimerDialog = true }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    // 6. Opciones de sonido
                    TrainingSettingItem(
                        icon = Icons.Filled.VolumeUp,
                        iconBg = Color(0xFF4CAF50),
                        title = "Opciones de sonido",
                        subtitle = "Ajustar volumen de voz y efectos",
                        onClick = { showSoundDialog = true }
                    )
                }
            }

            // 7. Reiniciar progreso (Tarjeta independiente de acción)
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showResetDialog = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFE53935)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Reiniciar progreso",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE53935)
                        )
                        Text(
                            text = "Eliminar entrenamientos, historial de peso y rachas",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // --- DIÁLOGOS ---

    // Diálogo Género
    if (showGenderDialog) {
        val genders = listOf("Masculino", "Femenino", "Otro")
        AlertDialog(
            onDismissRequest = { showGenderDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Seleccionar Género", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    genders.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    currentGender = option
                                    AppSettingsStore.saveGender(context, option)
                                    // Sincronizar en perfil de Firestore si hay usuario activo
                                    coroutineScope.launch {
                                        val user = AuthManager.getCurrentUser()
                                        if (user != null) {
                                            val profile = AuthManager.getUserProfile(user.uid)
                                            if (profile != null) {
                                                AuthManager.saveUserProfile(profile.copy(gender = option))
                                            }
                                        }
                                    }
                                    showGenderDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (currentGender == option),
                                onClick = {
                                    currentGender = option
                                    AppSettingsStore.saveGender(context, option)
                                    coroutineScope.launch {
                                        val user = AuthManager.getCurrentUser()
                                        if (user != null) {
                                            val profile = AuthManager.getUserProfile(user.uid)
                                            if (profile != null) {
                                                AuthManager.saveUserProfile(profile.copy(gender = option))
                                            }
                                        }
                                    }
                                    showGenderDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF5722))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(option, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGenderDialog = false }) { Text("Cerrar") }
            }
        )
    }

    // Diálogo Modo Entrenamiento
    if (showWorkoutModeDialog) {
        val modes = listOf("Por repeticiones", "Por tiempo")
        AlertDialog(
            onDismissRequest = { showWorkoutModeDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Modo de entrenamiento", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    modes.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    workoutMode = mode
                                    AppSettingsStore.saveWorkoutMode(context, mode)
                                    showWorkoutModeDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (workoutMode == mode),
                                onClick = {
                                    workoutMode = mode
                                    AppSettingsStore.saveWorkoutMode(context, mode)
                                    showWorkoutModeDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF5722))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(mode, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorkoutModeDialog = false }) { Text("Cerrar") }
            }
        )
    }

    // Diálogo Temporizador de descanso
    if (showRestTimerDialog) {
        val restOptions = listOf(
            30 to "Predeterminado (30s)",
            10 to "10 segundos",
            15 to "15 segundos",
            20 to "20 segundos",
            30 to "30 segundos"
        )
        AlertDialog(
            onDismissRequest = { showRestTimerDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Temporizador de descanso", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    restOptions.forEach { (sec, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    restTimerSeconds = sec
                                    AppSettingsStore.saveRestTimer(context, sec)
                                    showRestTimerDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (restTimerSeconds == sec),
                                onClick = {
                                    restTimerSeconds = sec
                                    AppSettingsStore.saveRestTimer(context, sec)
                                    showRestTimerDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF5722))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(label, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRestTimerDialog = false }) { Text("Cerrar") }
            }
        )
    }

    // Diálogo Temporizador de preparación
    if (showPrepTimerDialog) {
        val prepOptions = listOf(
            10 to "10 segundos",
            15 to "15 segundos",
            20 to "20 segundos"
        )
        AlertDialog(
            onDismissRequest = { showPrepTimerDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Temporizador de preparación", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    prepOptions.forEach { (sec, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prepTimerSeconds = sec
                                    AppSettingsStore.savePrepTimer(context, sec)
                                    showPrepTimerDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (prepTimerSeconds == sec),
                                onClick = {
                                    prepTimerSeconds = sec
                                    AppSettingsStore.savePrepTimer(context, sec)
                                    showPrepTimerDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF5722))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(label, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrepTimerDialog = false }) { Text("Cerrar") }
            }
        )
    }

    // Diálogo Opciones de Sonido
    if (showSoundDialog) {
        var guideVol by remember { mutableFloatStateOf(AppSettingsStore.guideVoiceVolume) }
        var genVol by remember { mutableFloatStateOf(AppSettingsStore.generalSoundVolume) }

        AlertDialog(
            onDismissRequest = { showSoundDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Opciones de sonido", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Voz de guía
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Voz de guía", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("${(guideVol * 100).toInt()}%", fontWeight = FontWeight.Bold, color = Color(0xFFFF5722))
                        }
                        Slider(
                            value = guideVol,
                            onValueChange = { guideVol = it },
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFF5722),
                                activeTrackColor = Color(0xFFFF5722)
                            )
                        )
                    }

                    // Sonido general
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Sonido general", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("${(genVol * 100).toInt()}%", fontWeight = FontWeight.Bold, color = Color(0xFFFF5722))
                        }
                        Slider(
                            value = genVol,
                            onValueChange = { genVol = it },
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFF5722),
                                activeTrackColor = Color(0xFFFF5722)
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppSettingsStore.saveSoundVolumes(context, guideVol, genVol)
                        showSoundDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Guardar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSoundDialog = false }) { Text("Cancelar") }
            }
        )
    }

    // Diálogo Confirmación Reiniciar Progreso
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { if (!isResetting) showResetDialog = false },
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = null,
                    tint = Color(0xFFE53935),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "¿Estás seguro?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Text(
                    text = "¿Estás seguro de que deseas eliminar todo el progreso de tu cuenta? Esta acción no se puede deshacer.",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isResetting = true
                        coroutineScope.launch {
                            try {
                                val uid = AuthManager.getCurrentUser()?.uid
                                if (uid != null) {
                                    val db = FirebaseFirestore.getInstance()

                                    // 1. Eliminar colección workoutHistory en Firestore
                                    val workouts = db.collection("users").document(uid).collection("workoutHistory").get().await()
                                    for (doc in workouts.documents) {
                                        doc.reference.delete().await()
                                    }

                                    // 2. Eliminar colección weightHistory en Firestore
                                    val weights = db.collection("users").document(uid).collection("weightHistory").get().await()
                                    for (doc in weights.documents) {
                                        doc.reference.delete().await()
                                    }

                                    // 3. Restablecer datos y rachas en documento de usuario
                                    db.collection("users").document(uid).update(
                                        mapOf(
                                            "streakDays" to 0,
                                            "bestStreak" to 0,
                                            "totalWorkouts" to 0,
                                            "totalKcal" to 0,
                                            "totalMinutes" to 0
                                        )
                                    ).await()
                                }

                                // 4. Limpiar datos locales
                                WorkoutHistoryStore.clear()
                                WeightHistoryStore.clear()

                                Toast.makeText(context, "Todo el progreso ha sido eliminado correctamente", Toast.LENGTH_LONG).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error al reiniciar el progreso: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            } finally {
                                isResetting = false
                                showResetDialog = false
                            }
                        }
                    },
                    enabled = !isResetting,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    if (isResetting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                    } else {
                        Text("Sí, reiniciar", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                if (!isResetting) {
                    TextButton(onClick = { showResetDialog = false }) {
                        Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        )
    }
}

@Composable
private fun TrainingSettingItem(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
