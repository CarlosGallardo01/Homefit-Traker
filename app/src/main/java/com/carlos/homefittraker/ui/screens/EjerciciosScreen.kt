package com.carlos.homefittraker.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlos.homefittraker.data.ChallengeExerciseItem
import com.carlos.homefittraker.data.ExerciseMode
import com.carlos.homefittraker.utils.tr
import com.carlos.homefittraker.ui.components.*
import com.carlos.homefittraker.utils.ExerciseTranslator
import java.time.LocalDate

sealed class EjerciciosSubScreen {
    data object Home : EjerciciosSubScreen()
    data object WeeklyCalendarHistory : EjerciciosSubScreen()
    data class WorkoutDetail(
        val title: String,
        val subtitle: String,
        val badge: String,
        val themeColor: Color,
        val imageUrl: String? = null,
        val durationSeconds: Int = 30
    ) : EjerciciosSubScreen()
    data class ChallengePlayer(
        val title: String,
        val dayNumber: Int = 1,
        val exercises: List<ChallengeExerciseItem> = emptyList(),
        val autoStart: Boolean = true
    ) : EjerciciosSubScreen()
    data object CustomWorkoutBuilder : EjerciciosSubScreen()
    data object Streak : EjerciciosSubScreen()
    data object Reward : EjerciciosSubScreen()
}

@Composable
fun EjerciciosScreen(isDarkTheme: Boolean, onToggleTheme: () -> Unit, onHideBottomBar: (Boolean) -> Unit) {
    var currentSubScreen by remember { mutableStateOf<EjerciciosSubScreen>(EjerciciosSubScreen.Home) }

    // Avisar al contenedor principal que oculte la barra e icono de chatbot si NO estamos en la pantalla principal Home
    LaunchedEffect(currentSubScreen) {
        onHideBottomBar(currentSubScreen != EjerciciosSubScreen.Home)
    }

    BackHandler(enabled = currentSubScreen != EjerciciosSubScreen.Home && currentSubScreen !is EjerciciosSubScreen.ChallengePlayer) {
        currentSubScreen = EjerciciosSubScreen.Home
    }

    AnimatedContent(targetState = currentSubScreen, label = "EjerciciosSubNav") { screen ->
        when (screen) {
            is EjerciciosSubScreen.Home -> {
                EjerciciosMainContent(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenCalendar = { currentSubScreen = EjerciciosSubScreen.WeeklyCalendarHistory },
                    onOpenWorkoutDetail = { title, subtitle, badge, color, imageUrl ->
                        currentSubScreen = EjerciciosSubScreen.WorkoutDetail(title, subtitle, badge, color, imageUrl)
                    },
                    onOpenCustomBuilder = { currentSubScreen = EjerciciosSubScreen.CustomWorkoutBuilder },
                    onOpenStreak = { currentSubScreen = EjerciciosSubScreen.Streak }
                )
            }
            is EjerciciosSubScreen.WeeklyCalendarHistory -> {
                WeeklyCalendarHistoryScreen(
                    onBack = { currentSubScreen = EjerciciosSubScreen.Home }
                )
            }
            is EjerciciosSubScreen.WorkoutDetail -> {
                WorkoutExecutionScreen(
                    detail = screen,
                    onBack = { currentSubScreen = EjerciciosSubScreen.Home },
                    onStartChallenge = { dayNumber: Int, items: List<ChallengeExerciseItem> ->
                        currentSubScreen = EjerciciosSubScreen.ChallengePlayer(
                            title = screen.title,
                            dayNumber = dayNumber,
                            exercises = items
                        )
                    }
                )
            }
            is EjerciciosSubScreen.ChallengePlayer -> {
                ChallengePlayerScreen(
                    challengeTitle = screen.title,
                    dayNumber = screen.dayNumber,
                    initialExercises = screen.exercises,
                    autoStart = screen.autoStart,
                    onExitWithoutSaving = { currentSubScreen = EjerciciosSubScreen.Home },
                    onCompleteAndOpenHistory = {
                        currentSubScreen = EjerciciosSubScreen.WeeklyCalendarHistory
                    }
                )
            }
            is EjerciciosSubScreen.CustomWorkoutBuilder -> {
                CustomWorkoutBuilderScreen(
                    onBack = { currentSubScreen = EjerciciosSubScreen.Home },
                    onStartWorkout = { items ->
                        currentSubScreen = EjerciciosSubScreen.ChallengePlayer(
                            title = "Mi Entrenamiento Personalizado",
                            dayNumber = 1,
                            exercises = items,
                            autoStart = false
                        )
                    }
                )
            }
            is EjerciciosSubScreen.Streak -> {
                StreakScreen(
                    onBack = { currentSubScreen = EjerciciosSubScreen.Home },
                    onStartWorkout = { currentSubScreen = EjerciciosSubScreen.Home }, // Vuelve a Home o donde sea conveniente para iniciar el workout general
                    onViewReward = { currentSubScreen = EjerciciosSubScreen.Reward }
                )
            }
            is EjerciciosSubScreen.Reward -> {
                RewardScreen(
                    onBack = { currentSubScreen = EjerciciosSubScreen.Streak }
                )
            }
        }
    }
}

@Composable
private fun EjerciciosMainContent(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWorkoutDetail: (String, String, String, Color, String?) -> Unit,
    onOpenCustomBuilder: () -> Unit,
    onOpenStreak: () -> Unit
) {
    var selectedBodyFocus by remember { mutableStateOf("Abdominales") }
    var selectedPopularGoal by remember { mutableStateOf("Quema grasa") }
    val primaryBlue = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item { HeaderEjercicios(isDarkTheme, onToggleTheme, onOpenStreak) }
        item { SearchBarEjercicios(onClick = onOpenCustomBuilder) }
        item { WeeklyGoalCard(onClick = onOpenCalendar) }
        item {
            ChallengeCarouselSection(
                onSelectChallenge = { title, subtitle, badge, color, imageUrl ->
                    onOpenWorkoutDetail(title, subtitle, badge, color, imageUrl)
                }
            )
        }
        item {
            BodyFocusSection(
                selectedBodyFocus = selectedBodyFocus,
                onSelectBodyFocus = { selectedBodyFocus = it },
                onSelectWorkout = { title, subtitle ->
                    onOpenWorkoutDetail(title, subtitle, "ENFOQUE CORPORAL", primaryBlue, null)
                }
            )
        }
        item { QuickFilterTagsSection() }
        item { CreateCustomWorkoutBanner(onClick = onOpenCustomBuilder) }
        item { StretchAndWarmupSection() }
        item {
            PopularGoalsSection(
                selectedGoal = selectedPopularGoal,
                onSelectGoal = { selectedPopularGoal = it }
            )
        }
    }
}

@Composable
private fun HeaderEjercicios(isDarkTheme: Boolean, onToggleTheme: () -> Unit, onOpenStreak: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "HomeFit Traker",
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onOpenStreak) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Racha",
                    tint = Color(0xFFFF5252),
                    modifier = Modifier.size(28.dp)
                )
            }
            IconButton(onClick = onToggleTheme) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = "Cambiar Tema",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SearchBarEjercicios(onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Buscar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Busca entrenamientos, planes...".tr("Search workouts, plans..."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
private fun WeeklyGoalCard(onClick: () -> Unit) {
    val today = remember { LocalDate.now() }
    val startOfWeek = remember { today.minusDays((today.dayOfWeek.value - 1).toLong()) }
    val weekDays = remember { (0..6).map { startOfWeek.plusDays(it.toLong()) } }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Objetivo semanal".tr("Weekly Goal"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = "Ver calendario",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "2",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "/3 ",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Abrir historial",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weekDays.forEach { date ->
                    val isToday = date == today
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isToday) MaterialTheme.colorScheme.primary
                                else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isToday) Color.White
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Toca aquí para abrir el calendario completo y revisar tu resumen semanal de ejercicios.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ChallengeCarouselSection(
    onSelectChallenge: (String, String, String, Color, String?) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    Column {
        SectionTitleWithMore(title = "Desafío".tr("Challenge"))
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                ChallengeCardPrimary(
                    onClick = {
                        onSelectChallenge(
                            "QUEMA DE GRASA TOTAL".tr("FULL BODY FAT BURN"),
                            "Plan de 28 días • 8-23 min diarios • Todo el cuerpo".tr("28-day plan • 8-23 min daily • Full body"),
                            "PERSONALIZADO PARA TI".tr("CUSTOMIZED FOR YOU"),
                            primaryColor,
                            "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSrvOEYZWDRtt0WmMKlfPu25yuFkcdyffOLQA_8QqNHMH_P4koFlCPmK-YT&s=10"
                        )
                    }
                )
            }
            item {
                ChallengeCardSecondary(
                    badgeText = "14 DÍAS".tr("14 DAYS"),
                    title = "IMPULSO DE\nPODER\nKEGEL".tr("KEGEL\nPOWER\nBOOST"),
                    description = "Fortalece tu suelo pélvico y zona media con sesiones guiadas progresivas.".tr("Strengthen pelvic floor and core with progressive guided sessions."),
                    containerColor = Color(0xFF5C7C99),
                    imageUrl = "https://www.pngmart.com/files/11/Fitness-Man-Transparent-Background.png",
                    onClick = {
                        onSelectChallenge(
                            "IMPULSO DE PODER KEGEL".tr("KEGEL POWER BOOST"),
                            "Plan de 14 días • 5-12 min diarios • Suelo pélvico y Core".tr("14-day plan • 5-12 min daily • Pelvic Floor & Core"),
                            "14 DÍAS".tr("14 DAYS"),
                            Color(0xFF5C7C99),
                            "https://cdn-ilbjgip.nitrocdn.com/hlfLetXciFCvnRePmpxCaGkbqENMZxqs/assets/images/optimized/rev-3b3d06b/fisioforhealth.com/wp-content/uploads/ejercicios-de-Kegel-para-hombres.jpg"
                        )
                    }
                )
            }
            item {
                ChallengeCardSecondary(
                    badgeText = "30 DÍAS".tr("30 DAYS"),
                    title = "PERDER PESO\nPARA\nHOMBRES".tr("LOSE WEIGHT\nFOR\nMEN"),
                    description = "¡Quema calorías con circuitos metabólicos de 10 minutos al día en casa!".tr("Burn calories with 10-minute metabolic circuits at home!"),
                    containerColor = Color(0xFFEB6B23),
                    imageUrl = "",
                    onClick = {
                        onSelectChallenge(
                            "PERDER PESO PARA HOMBRES".tr("LOSE WEIGHT FOR MEN"),
                            "Plan de 30 días • 10-18 min diarios • Cardio HIIT".tr("30-day plan • 10-18 min daily • HIIT Cardio"),
                            "30 DÍAS".tr("30 DAYS"),
                            Color(0xFFEB6B23),
                            "https://cdn0.uncomo.com/es/posts/1/5/0/como_bajar_de_peso_si_soy_hombre_3051_600.jpg"
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun ChallengeCardPrimary(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val imageScale by animateFloatAsState(
        targetValue = if (isPressed) 1.15f else 1.0f,
        animationSpec = tween(durationMillis = 300)
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D6EFD)),
        modifier = Modifier
            .width(305.dp)
            .height(295.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Fondo con la imagen (ahora ocupa todo el fondo)
            AsyncImage(
                model = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSrvOEYZWDRtt0WmMKlfPu25yuFkcdyffOLQA_8QqNHMH_P4koFlCPmK-YT&s=10",
                contentDescription = "Fondo",
                contentScale = ContentScale.Crop, // Llenar todo el fondo
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = imageScale
                        scaleY = imageScale
                        transformOrigin = TransformOrigin(0.8f, 1f)
                    }
            )

            // Máscara oscura para que se lean las letras
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f)) // Ajusta el alpha para más o menos sombra
            )
            
            // Contenido superpuesto
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFFE0B2)
                    ) {
                        Text(
                            text = "PERSONALIZADO PARA TI".tr("CUSTOMIZED FOR YOU"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF4E342E),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "QUEMA DE\nGRASA TOTAL".tr("FULL BODY\nFAT BURN"),
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        lineHeight = 27.sp
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(0.95f), horizontalArrangement = Arrangement.SpaceBetween) {
                        ChallengeFeatureItem(Icons.Filled.DateRange, "8-23 min", "Tiempo diario".tr("Daily time"))
                        ChallengeFeatureItem(Icons.Filled.Equalizer, "Principiante".tr("Beginner"), "NIVEL".tr("LEVEL"))
                    }
                    Row(modifier = Modifier.fillMaxWidth(0.95f), horizontalArrangement = Arrangement.SpaceBetween) {
                        ChallengeFeatureItem(Icons.Filled.TrackChanges, "TODO EL CUERPO".tr("FULL BODY"), "Zona objetivo".tr("Target area"))
                        ChallengeFeatureItem(Icons.Filled.Check, "Sin equipo".tr("No equipment"), "Equipo".tr("Equipment"))
                    }
                }

                Button(
                    onClick = onClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0D6EFD)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("EMPEZAR DÍA 1".tr("START DAY 1"), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ChallengeFeatureItem(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White.copy(alpha = 0.22f),
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun ChallengeCardSecondary(
    badgeText: String,
    title: String,
    description: String,
    containerColor: Color,
    imageUrl: String?,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val imageScale by animateFloatAsState(
        targetValue = if (isPressed) 1.15f else 1.0f,
        animationSpec = tween(durationMillis = 300)
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier
            .width(305.dp)
            .height(295.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Fondo con la imagen (opcional)
            if (imageUrl != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 120.dp, top = 20.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "Atleta",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = imageScale
                                scaleY = imageScale
                                transformOrigin = TransformOrigin(0.8f, 1f)
                            },
                        alpha = 0.8f // Un poco transparente para dejar leer bien los textos
                    )
                }
            }

            // Textos superpuestos
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = badgeText,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 27.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = description,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                Button(
                    onClick = onClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = containerColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth(if(imageUrl != null) 0.6f else 1f) // Acortar el botón para no tapar la imagen
                        .height(46.dp)
                ) {
                    Text("EMPEZAR".tr("START"), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    }
}
@Composable
private fun BodyFocusSection(
    selectedBodyFocus: String,
    onSelectBodyFocus: (String) -> Unit,
    onSelectWorkout: (String, String) -> Unit
) {
    Column {
        Text(
            text = "Centrado en el cuerpo".tr("Body Focus"),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))
        val bodyParts = listOf("Abdominales".tr("Abs"), "Brazo".tr("Arm"), "Antebrazo".tr("Forearm"), "Pecho".tr("Chest"), "Pierna".tr("Leg"))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(bodyParts.size) { idx ->
                val part = bodyParts[idx]
                SelectableChip(
                    text = part,
                    selected = selectedBodyFocus == part,
                    onClick = { onSelectBodyFocus(part) }
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WorkoutRowItem(
                title = "$selectedBodyFocus " + "Principiante".tr("Beginner"),
                subtitle = "14 min • 16 " + "Ejercicios".tr("Exercises"),
                activeBolts = 1,
                onClick = { onSelectWorkout("$selectedBodyFocus " + "Principiante".tr("Beginner"), "14 min • 16 " + "Ejercicios".tr("Exercises")) }
            )
            WorkoutRowItem(
                title = "$selectedBodyFocus " + "Intermedio".tr("Intermediate"),
                subtitle = "22 min • 21 " + "Ejercicios".tr("Exercises"),
                activeBolts = 2,
                onClick = { onSelectWorkout("$selectedBodyFocus " + "Intermedio".tr("Intermediate"), "22 min • 21 " + "Ejercicios".tr("Exercises")) }
            )
            WorkoutRowItem(
                title = "$selectedBodyFocus " + "Avanzado".tr("Advanced"),
                subtitle = "26 min • 21 " + "Ejercicios".tr("Exercises"),
                activeBolts = 3,
                onClick = { onSelectWorkout("$selectedBodyFocus " + "Avanzado".tr("Advanced"), "26 min • 21 " + "Ejercicios".tr("Exercises")) }
            )
        }
    }
}

@Composable
private fun QuickFilterTagsSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoTagChip(Icons.Outlined.Layers, "Intermedio".tr("Intermediate"))
            InfoTagChip(Icons.Outlined.LocalFireDepartment, "Quema grasa".tr("Fat Burn"))
            InfoTagChip(Icons.Outlined.FitnessCenter, "Aumentar músculo".tr("Build Muscle"))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoTagChip(Icons.Outlined.Schedule, ">15 min")
            InfoTagChip(Icons.Outlined.SelfImprovement, "Estirar".tr("Stretch"))
            InfoTagChip(Icons.Outlined.Speed, "Principiante".tr("Beginner"))
        }
    }
}

@Composable
private fun CreateCustomWorkoutBanner(onClick: () -> Unit) {
    Column {
        Text(
            text = "Diseña entrenamientos".tr("Design Workouts"),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFF5252)),
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clickable { onClick() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CREA EL\nTUYO".tr("CREATE\nYOUR OWN"),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        lineHeight = 30.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Ejercicios con mancuernas y barras en casa".tr("Dumbbell and barbell exercises at home"),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Crear entrenamiento",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StretchAndWarmupSection() {
    Column {
        SectionTitleWithMore(title = "Estira y Calienta".tr("Stretch & Warm Up"))
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            item { StretchPlaceholderCard("Estiramientos de espalda".tr("Back Stretches")) }
            item { StretchPlaceholderCard("Calentamiento de antes del entrenamiento".tr("Pre-workout Warm Up")) }
        }
    }
}

@Composable
private fun PopularGoalsSection(
    selectedGoal: String,
    onSelectGoal: (String) -> Unit
) {
    Column {
        Text(
            text = "Objetivos populares".tr("Popular Goals"),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))
        val goals = listOf("Quema grasa".tr("Fat Burn"), "Aumentar músculo".tr("Build Muscle"), "Mantenerse en forma".tr("Stay Fit"))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(goals.size) { index ->
                val goal = goals[index]
                SelectableChip(
                    text = goal,
                    selected = selectedGoal == goal,
                    onClick = { onSelectGoal(goal) }
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PopularGoalRow("HIIT de 7 min para quemar grasa".tr("7 min Fat Burning HIIT"), "8 min • " + "Principiante".tr("Beginner"))
                PopularGoalRow("Quema-calorías corporal".tr("Full Body Calorie Burner"), "28 min • " + "Avanzado".tr("Advanced"))
                PopularGoalRow("Define tus cuádriceps".tr("Define Your Quads"), "19 min • " + "Intermedio".tr("Intermediate"))
            }
        }
    }
}