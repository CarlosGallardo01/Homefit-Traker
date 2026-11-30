package com.carlos.homefittraker.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import coil.compose.AsyncImage
import com.carlos.homefittraker.R
import com.carlos.homefittraker.data.AuthManager
import com.carlos.homefittraker.data.UserProfile
import com.carlos.homefittraker.utils.ImageCopier
import com.carlos.homefittraker.utils.ImageUploader
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class AuthState {
    OPTIONS,
    EMAIL_SIGN_IN,
    EMAIL_SIGN_UP,
    COMPLETE_PROFILE,
    LOADING
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    var authState by remember { mutableStateOf(AuthState.OPTIONS) }
    var isGuestFlow by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    fun checkProfileAndNavigate() {
        coroutineScope.launch {
            authState = AuthState.LOADING
            val user = AuthManager.getCurrentUser()
            if (user != null) {
                try {
                    val profile = AuthManager.getUserProfile(user.uid)
                    if (profile != null) {
                        onLoginSuccess()
                    } else {
                        // Si el perfil es nulo, significa que debe completarlo
                        authState = AuthState.COMPLETE_PROFILE
                    }
                } catch (e: Exception) {
                    // Si ocurre un error al consultar Firestore, pedir completar perfil
                    authState = AuthState.COMPLETE_PROFILE
                }
            } else {
                authState = AuthState.OPTIONS
            }
        }
    }

    fun handleGoogleSignIn() {
        val webClientIdResId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        val webClientId = if (webClientIdResId != 0) context.getString(webClientIdResId) else ""
        if (webClientId.isBlank()) {
            Toast.makeText(context, "Falta el ID web de Google en google-services.json", Toast.LENGTH_LONG).show()
            return
        }

        coroutineScope.launch {
            authState = AuthState.LOADING
            try {
                val googleIdOption: GetGoogleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()

                val request: GetCredentialRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(context, request)
                val credential = result.credential
                
                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                    AuthManager.auth.signInWithCredential(authCredential).await()
                    checkProfileAndNavigate()
                } else {
                    authState = AuthState.OPTIONS
                }
            } catch (e: Exception) {
                errorMessage = "Error con Google: ${e.localizedMessage}"
                authState = AuthState.OPTIONS
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        when (authState) {
            AuthState.OPTIONS -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "Logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Bienvenido a",
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "HomeFit Traker",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Spacer(modifier = Modifier.height(48.dp))
                    
                    Button(
                        onClick = { handleGoogleSignIn() },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(26.dp)
                    ) {
                        Text("Ingresar con Google", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = { authState = AuthState.EMAIL_SIGN_IN },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text("Ingresar con Correo", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedButton(
                        onClick = { 
                            isGuestFlow = true
                            authState = AuthState.COMPLETE_PROFILE
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(26.dp)
                    ) {
                        Text("Ingresar como Invitado", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            AuthState.EMAIL_SIGN_IN -> {
                EmailAuthForm(
                    isSignUp = false,
                    onSwitchToSignUp = { authState = AuthState.EMAIL_SIGN_UP },
                    onBack = { authState = AuthState.OPTIONS },
                    onSuccess = { checkProfileAndNavigate() },
                    onError = { errorMessage = it }
                )
            }
            
            AuthState.EMAIL_SIGN_UP -> {
                EmailAuthForm(
                    isSignUp = true,
                    onSwitchToSignUp = { authState = AuthState.EMAIL_SIGN_IN }, // Back to sign in
                    onBack = { authState = AuthState.OPTIONS },
                    onSuccess = { checkProfileAndNavigate() },
                    onError = { errorMessage = it }
                )
            }
            
            AuthState.COMPLETE_PROFILE -> {
                ProfileForm(
                    isGuestFlow = isGuestFlow,
                    onBack = { authState = AuthState.OPTIONS },
                    onProfileSaved = { onLoginSuccess() },
                    onError = { errorMessage = it }
                )
            }
            
            AuthState.LOADING -> {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    
    if (errorMessage != null) {
        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
        errorMessage = null
    }
}

@Composable
fun EmailAuthForm(
    isSignUp: Boolean,
    onSwitchToSignUp: () -> Unit,
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isSignUp) "Crear cuenta" else "Iniciar Sesión",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Correo Electrónico") },
            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña") },
            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = {
                coroutineScope.launch {
                    if (email.isBlank() || password.isBlank()) {
                        onError("Llena todos los campos")
                        return@launch
                    }
                    isLoading = true
                    try {
                        if (isSignUp) {
                            AuthManager.auth.createUserWithEmailAndPassword(email, password).await()
                        } else {
                            AuthManager.auth.signInWithEmailAndPassword(email, password).await()
                        }
                        onSuccess()
                    } catch (e: FirebaseAuthInvalidCredentialsException) {
                        onError("El correo electrónico no existe o la contraseña es incorrecta. Si eres nuevo, por favor regístrate.")
                    } catch (e: FirebaseAuthInvalidUserException) {
                        onError("El correo electrónico no existe en el sistema. Regístrate aquí abajo.")
                    } catch (e: Exception) {
                        onError(e.localizedMessage ?: "Error al autenticar")
                    } finally {
                        isLoading = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp),
            enabled = !isLoading
        ) {
            if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            else Text(if (isSignUp) "Registrarse" else "Ingresar", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        TextButton(onClick = onSwitchToSignUp) {
            Text(
                if (isSignUp) "¿Ya tienes cuenta? Inicia sesión" else "¿Nuevo? Regístrate aquí",
                color = MaterialTheme.colorScheme.primary
            )
        }
        
        TextButton(onClick = onBack) {
            Text("Volver", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileForm(
    isGuestFlow: Boolean,
    onBack: () -> Unit,
    onProfileSaved: () -> Unit,
    onError: (String) -> Unit
) {
    var name by remember { mutableStateOf(AuthManager.getCurrentUser()?.displayName ?: "") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Seleccionar") }
    var expanded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    
    val coroutineScope = rememberCoroutineScope()
    val localContext = LocalContext.current
    
    val genders = listOf("Masculino", "Femenino", "Otro")

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Completa tu perfil",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        
        Text(
            text = "Necesitamos unos datos básicos para personalizar tu entrenamiento.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )
        
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = age,
            onValueChange = { age = it },
            label = { Text("Edad") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value = gender,
                onValueChange = {},
                readOnly = true,
                label = { Text("Género") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                genders.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            gender = option
                            expanded = false
                        }
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            selectedImageUri = uri
        }
        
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
                    contentDescription = "Foto de perfil",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.AddAPhoto,
                        contentDescription = "Añadir Foto",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text("Foto (Opcional)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = {
                val ageInt = age.toIntOrNull()
                if (name.isBlank() || ageInt == null || gender == "Seleccionar") {
                    onError("Por favor completa todos los campos correctamente.")
                    return@Button
                }
                
                coroutineScope.launch {
                    isLoading = true
                    try {
                        var user = AuthManager.getCurrentUser()
                        if (user == null && isGuestFlow) {
                            val result = AuthManager.auth.signInAnonymously().await()
                            user = result.user
                        }
                        
                        if (user != null) {
                            var finalPhotoUrl: String? = null
                            if (selectedImageUri != null) {
                                finalPhotoUrl = ImageCopier.copyImageToInternalStorage(localContext, selectedImageUri!!, user.uid)
                            }
                            
                            val profile = UserProfile(
                                uid = user.uid,
                                name = name,
                                age = ageInt,
                                gender = gender,
                                email = user.email,
                                isGuest = isGuestFlow,
                                photoUrl = finalPhotoUrl
                            )
                            AuthManager.saveUserProfile(profile)
                            onProfileSaved()
                        } else {
                            onError("No se pudo obtener el usuario de Firebase Auth.")
                            onBack()
                        }
                    } catch (e: Throwable) {
                        onError("Error guardando perfil: ${e.message}")
                        onBack()
                    } finally {
                        isLoading = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp),
            enabled = !isLoading
        ) {
            if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            else Text("Guardar y Continuar", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        
        if (isGuestFlow || AuthManager.getCurrentUser() == null) {
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onBack) {
                Text("Volver", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}