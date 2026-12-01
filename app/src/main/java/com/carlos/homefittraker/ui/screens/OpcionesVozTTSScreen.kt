package com.carlos.homefittraker.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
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
import com.carlos.homefittraker.utils.tr
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpcionesVozTTSScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var ttsEngineType by remember { mutableStateOf(AppSettingsStore.ttsEngineType) }
    var selectedEngineName by remember { mutableStateOf(AppSettingsStore.selectedTtsEngine) }
    var ttsLanguage by remember { mutableStateOf(AppSettingsStore.ttsLanguage) }

    var textToSpeech by remember { mutableStateOf<TextToSpeech?>(null) }
    var isTtsReady by remember { mutableStateOf(false) }

    // Diálogos modales
    var showEngineDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isTtsReady = true
                // Buscar y forzar una voz femenina si está disponible en el motor por defecto
            }
        }
        textToSpeech = tts
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val playVoiceTest = {
        if (textToSpeech != null && isTtsReady) {
            val localeToUse = when (ttsLanguage) {
                "en" -> Locale.ENGLISH
                "es" -> Locale("es", "ES")
                else -> Locale.getDefault()
            }
            textToSpeech?.language = localeToUse
            
            // Intento de forzar voz femenina en caso de estar disponible
            try {
                val voices = textToSpeech?.voices
                if (voices != null) {
                    // Buscar voces que sean del mismo idioma y que su nombre contenga indicadores de voz femenina
                    val femaleVoice = voices.firstOrNull { 
                        it.locale.language == localeToUse.language && 
                        (it.name.contains("female", ignoreCase = true) || it.name.contains("mujer", ignoreCase = true) || it.name.contains("es-es-x-", ignoreCase = true)) 
                    }
                    if (femaleVoice != null) {
                        textToSpeech?.voice = femaleVoice
                    }
                }
            } catch (e: Exception) {
                // Ignore voice selection errors
            }

            val textToSay = if (AppSettingsStore.appLanguage == "en") {
                "This is a test of the HomeFit Tracker guide voice."
            } else {
                "Esta es una prueba de la voz de guía de HomeFit Tracker."
            }
            
            // Forzar volumen máximo para la prueba independientemente de los ajustes
            val bundle = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            
            textToSpeech?.speak(
                textToSay,
                TextToSpeech.QUEUE_FLUSH,
                bundle,
                "test_voice_id"
            )
            Toast.makeText(context, "Reproduciendo prueba de voz...".tr("Playing voice test..."), Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "El motor TTS se está inicializando".tr("TTS engine is initializing"), Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Opciones de voz (TTS)",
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Selecciona la tecnología de voz de guía para tus entrenamientos:",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Opción 1: Voz natural
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (ttsEngineType == "NATURAL") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        ttsEngineType = "NATURAL"
                        AppSettingsStore.saveTtsEngineType(context, "NATURAL")
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = (ttsEngineType == "NATURAL"),
                        onClick = {
                            ttsEngineType = "NATURAL"
                            AppSettingsStore.saveTtsEngineType(context, "NATURAL")
                        },
                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF5722))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF5722).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = null,
                            tint = Color(0xFFFF5722)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Voz natural",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Voz avanzada y más fluida",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Opción 2: Motor TTS de dispositivo
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (ttsEngineType == "DEVICE_TTS") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        ttsEngineType = "DEVICE_TTS"
                        AppSettingsStore.saveTtsEngineType(context, "DEVICE_TTS")
                    }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (ttsEngineType == "DEVICE_TTS"),
                            onClick = {
                                ttsEngineType = "DEVICE_TTS"
                                AppSettingsStore.saveTtsEngineType(context, "DEVICE_TTS")
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF5722))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2196F3).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = null,
                                tint = Color(0xFF2196F3)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Motor TTS de dispositivo",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Usa el motor de texto a voz instalado en tu Android",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Opciones secundarias expandibles
                    AnimatedVisibility(
                        visible = (ttsEngineType == "DEVICE_TTS"),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // 1. Prueba voz
                            TtsOptionSubItem(
                                icon = Icons.Filled.PlayArrow,
                                iconColor = Color(0xFF4CAF50),
                                title = "Prueba voz",
                                subtitle = "Escuchar ejemplo de voz",
                                onClick = playVoiceTest
                            )

                            // 2. Seleccionar motor TTS
                            TtsOptionSubItem(
                                icon = Icons.Filled.Settings,
                                iconColor = Color(0xFFFF9800),
                                title = "Seleccionar motor TTS",
                                subtitle = selectedEngineName,
                                onClick = { showEngineDialog = true }
                            )

                            // 3. Descarga motor TTS
                            TtsOptionSubItem(
                                icon = Icons.Filled.Download,
                                iconColor = Color(0xFF9C27B0),
                                title = "Descarga motor TTS",
                                subtitle = "Instalar Google Speech Services",
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.tts"))
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.tts")))
                                    }
                                }
                            )

                            // 4. Idioma de voz
                            TtsOptionSubItem(
                                icon = Icons.Filled.Language,
                                iconColor = Color(0xFF00BCD4),
                                title = "Idioma de voz",
                                subtitle = ttsLanguage,
                                onClick = { showLanguageDialog = true }
                            )

                            // 5. Descargar más idiomas TTS
                            TtsOptionSubItem(
                                icon = Icons.Filled.Download,
                                iconColor = Color(0xFF3F51B5),
                                title = "Descargar más idiomas TTS",
                                subtitle = "Obtener paquetes de voz en Google Play",
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=tts+voice+languages"))
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=tts+voice+languages")))
                                    }
                                }
                            )

                            // 6. Ajustes TTS del dispositivo
                            TtsOptionSubItem(
                                icon = Icons.Filled.Settings,
                                iconColor = Color(0xFF607D8B),
                                title = "Ajustes TTS del dispositivo",
                                subtitle = "Abrir configuración del sistema Android",
                                onClick = {
                                    try {
                                        val intent = Intent("com.android.settings.TTS_SETTINGS")
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        try {
                                            context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                                        } catch (e2: Exception) {
                                            Toast.makeText(context, "No se encontraron los ajustes TTS del sistema", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Diálogo Selector de Motor TTS
    if (showEngineDialog) {
        val engines = listOf(
            "Motor predeterminado del sistema",
            "Servicios de voz de Google",
            "Motor de síntesis TTS interno"
        )
        AlertDialog(
            onDismissRequest = { showEngineDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Seleccionar motor TTS", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    engines.forEach { engine ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedEngineName = engine
                                    AppSettingsStore.saveSelectedTtsEngine(context, engine)
                                    showEngineDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (selectedEngineName == engine),
                                onClick = {
                                    selectedEngineName = engine
                                    AppSettingsStore.saveSelectedTtsEngine(context, engine)
                                    showEngineDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF5722))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(engine, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEngineDialog = false }) { Text("Cerrar") }
            }
        )
    }

    // Diálogo Selector de Idioma de voz
    if (showLanguageDialog) {
        val languages = listOf("Sistema predeterminado", "Español", "English")
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Idioma de voz", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    languages.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    ttsLanguage = lang
                                    AppSettingsStore.saveTtsLanguage(context, lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (ttsLanguage == lang),
                                onClick = {
                                    ttsLanguage = lang
                                    AppSettingsStore.saveTtsLanguage(context, lang)
                                    showLanguageDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF5722))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(lang, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun TtsOptionSubItem(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
