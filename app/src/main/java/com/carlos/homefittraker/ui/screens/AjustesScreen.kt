package com.carlos.homefittraker.ui.screens

import android.net.Uri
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.carlos.homefittraker.data.AuthManager
import com.carlos.homefittraker.data.UserProfile
import com.carlos.homefittraker.ui.components.SettingsRowItem
import com.carlos.homefittraker.utils.ImageCopier
import kotlinx.coroutines.launch

@Composable
fun AjustesScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onLogout: () -> Unit
) {
    var healthConnectSync by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = "AJUSTES",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            MainSettingsCard(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                healthConnectSync = healthConnectSync,
                onHealthConnectChange = { healthConnectSync = it }
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingsRowItem(
                        icon = Icons.Filled.Share,
                        iconBg = Color(0xFF607D8B),
                        title = "Compartir con amigos"
                    )
                    SettingsRowItem(
                        icon = Icons.Filled.Logout,
                        iconBg = Color(0xFFE53935),
                        title = "Cerrar sesión",
                        onClick = onLogout
                    )
                }
            }
        }
    }
}

@Composable
private fun MainSettingsCard(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    healthConnectSync: Boolean,
    onHealthConnectChange: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        val context = LocalContext.current
        Column(modifier = Modifier.padding(16.dp)) {
            var refreshTrigger by remember { mutableStateOf(0) }
            val userProfile by produceState<UserProfile?>(initialValue = null, key1 = refreshTrigger) {
                val user = AuthManager.getCurrentUser()
                if (user != null) {
                    value = AuthManager.getUserProfile(user.uid)
                }
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = userProfile?.name?.takeIf { it.isNotBlank() } ?: "Usuario",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (userProfile?.isGuest == true) "Cuenta de Invitado" else (userProfile?.email ?: "Sincronizado"),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (userProfile != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${userProfile?.age ?: "--"} años • ${userProfile?.gender ?: "--"}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                if (userProfile?.photoUrl != null && userProfile?.photoUrl!!.isNotBlank()) {
                    AsyncImage(
                        model = userProfile?.photoUrl,
                        contentDescription = "Perfil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = "Perfil",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(50.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            var isEditingProfile by remember { mutableStateOf(false) }

            if (isEditingProfile && userProfile != null) {
                var editName by remember { mutableStateOf(userProfile?.name ?: "") }
                var editAge by remember { mutableStateOf(userProfile?.age?.toString() ?: "") }
                var editGender by remember { mutableStateOf(userProfile?.gender ?: "") }
                var expandedGender by remember { mutableStateOf(false) }
                val genders = listOf("Masculino", "Femenino", "Otro")
                val coroutineScope = rememberCoroutineScope()
                var isSaving by remember { mutableStateOf(false) }
                
                var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri ->
                    selectedImageUri = uri
                }
                
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { photoPickerLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedImageUri != null) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = "Nueva Foto",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (userProfile?.photoUrl != null && userProfile?.photoUrl!!.isNotBlank()) {
                            AsyncImage(
                                model = userProfile?.photoUrl,
                                contentDescription = "Foto Actual",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AddAPhoto,
                                contentDescription = "Cambiar Foto",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Nombre") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editAge,
                        onValueChange = { editAge = it },
                        label = { Text("Edad") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    @OptIn(ExperimentalMaterial3Api::class)
                    ExposedDropdownMenuBox(
                        expanded = expandedGender,
                        onExpandedChange = { expandedGender = it }
                    ) {
                        OutlinedTextField(
                            value = editGender,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Género") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGender) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = expandedGender,
                            onDismissRequest = { expandedGender = false }
                        ) {
                            genders.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        editGender = option
                                        expandedGender = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { isEditingProfile = false }) { Text("Cancelar") }
                        Button(
                            onClick = {
                                isSaving = true
                                val localContext = context
                                coroutineScope.launch {
                                    try {
                                        var newPhotoUrl = userProfile?.photoUrl
                                        // Copiamos la foto a los archivos persistentes de la app usando el context local superior
                                        if (selectedImageUri != null) {
                                            newPhotoUrl = ImageCopier.copyImageToInternalStorage(localContext, selectedImageUri!!, userProfile!!.uid)
                                        }
                                        
                                        val updatedProfile = userProfile!!.copy(
                                            name = editName,
                                            age = editAge.toIntOrNull() ?: userProfile!!.age,
                                            gender = editGender,
                                            photoUrl = newPhotoUrl
                                        )
                                        
                                        AuthManager.saveUserProfile(updatedProfile)
                                        refreshTrigger++
                                        isEditingProfile = false
                                    } catch (e: Exception) {
                                        // TODO: Show Error
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            enabled = !isSaving
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Guardar")
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = { isEditingProfile = true },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(21.dp)
                ) {
                    Text("Editar Perfil", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            // Se elimina botón Hazte Premium
            
            SettingsRowItem(
                icon = Icons.Filled.WaterDrop,
                iconBg = Color(0xFF4CAF50),
                title = "Ajustes de entrenamiento"
            )
            SettingsRowItem(
                icon = Icons.Filled.Settings,
                iconBg = Color(0xFF2196F3),
                title = "Ajustes generales"
            )
            SettingsRowItem(
                icon = Icons.Filled.Mic,
                iconBg = Color(0xFFFF9800),
                title = "Opciones de voz (TTS)"
            )
            SettingsRowItem(
                icon = Icons.Filled.ChatBubble,
                iconBg = Color(0xFF00BCD4),
                title = "Sugerir Otras Funciones"
            )
            SettingsRowItem(
                icon = Icons.Filled.Language,
                iconBg = Color(0xFF673AB7),
                title = "Opción de idiomas",
                subtitle = "Sistema predeterminado"
            )

            // Switch de Tema Claro / Oscuro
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
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Modo Oscuro",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isDarkTheme) "Activado" else "Modo Claro (Blanco con Naranja)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = { onToggleTheme() }
                )
            }

            // Switch de Sincronizar con Health Connect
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
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Sincronizar con Health Connect",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Switch(
                    checked = healthConnectSync,
                    onCheckedChange = onHealthConnectChange
                )
            }
        }
    }
}