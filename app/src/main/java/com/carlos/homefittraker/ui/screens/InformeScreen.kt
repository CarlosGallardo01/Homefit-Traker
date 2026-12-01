package com.carlos.homefittraker.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.roundToInt
import com.carlos.homefittraker.data.AppSettingsStore
import com.carlos.homefittraker.data.AuthManager
import com.carlos.homefittraker.utils.tr
import com.carlos.homefittraker.data.UserProfile
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import com.carlos.homefittraker.data.WeightHistoryStore
import com.carlos.homefittraker.data.WeightRecord
import com.carlos.homefittraker.data.WorkoutHistoryStore
import com.carlos.homefittraker.ui.components.ReportStatItem
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@Composable
fun InformeScreen() {
    val coroutineScope = rememberCoroutineScope()
    var userProfile by remember { mutableStateOf<UserProfile?>(null) }
    
    // Refresh user profile
    LaunchedEffect(Unit) {
        val uid = AuthManager.getCurrentUser()?.uid
        if (uid != null) {
            WeightHistoryStore.listenToHistory(uid)
            userProfile = AuthManager.getUserProfile(uid)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "INFORME".tr("REPORT"),
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        item { TopStatsSummaryCard() }
        item { HistoryCalendarCard() }
        item { WeightChartCard() }
        item {
            BmiCalculatorCard(
                userProfile = userProfile,
                onSaveHeightAndWeight = { newHeight, newHeightUnit, newWeight, newWeightUnit ->
                    coroutineScope.launch {
                        val uid = AuthManager.getCurrentUser()?.uid
                        if (uid != null) {
                            val updatedProfile = (userProfile ?: UserProfile(uid = uid)).copy(
                                height = newHeight,
                                heightUnit = newHeightUnit
                            )
                            AuthManager.saveUserProfile(updatedProfile)
                            userProfile = updatedProfile

                            if (newWeight > 0f) {
                                val todayStr = LocalDate.now().toString()
                                val record = WeightRecord(
                                    id = todayStr,
                                    dateStr = todayStr,
                                    weight = newWeight,
                                    unit = newWeightUnit,
                                    timestamp = System.currentTimeMillis()
                                )
                                WeightHistoryStore.saveRecord(record)
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun TopStatsSummaryCard() {
    val todayRecords = WorkoutHistoryStore.getRecordsByDate(LocalDate.now())
    val exercisesCompleted = todayRecords.size
    val totalKcal = todayRecords.sumOf { it.kcal }
    val totalMinutes = todayRecords.sumOf { it.durationSeconds } / 60

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ReportStatItem(Icons.Outlined.EmojiEvents, exercisesCompleted.toString(), "ejercicio".tr("exercise"))
            ReportStatItem(Icons.Outlined.LocalFireDepartment, totalKcal.toString(), "kcal")
            ReportStatItem(Icons.Outlined.Timer, totalMinutes.toString(), "Minuto".tr("Minutes"))
        }
    }
}

@Composable
private fun HistoryCalendarCard() {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Historial".tr("History"),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Todos los registros".tr("All records"),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val weekDays = listOf(
                    "Lun" to 16, "Mar" to 17, "Mié" to 18,
                    "Jue" to 19, "Vie" to 20, "Sáb" to 21, "Dom" to 22
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekDays.forEach { (label, dayNum) ->
                        val isToday = dayNum == 17
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isToday) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isToday) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Días de racha",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "0",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightChartCard() {
    var showWeightModal by remember { mutableStateOf(false) }
    val weights = WeightHistoryStore.history.toList()

    val latestRecord = WeightHistoryStore.getLatestRecord()
    val currentWeight = latestRecord?.weight ?: 0f
    val currentUnit = latestRecord?.unit ?: AppSettingsStore.weightUnit
    val maxWeight = if (weights.isNotEmpty()) weights.maxOf { it.weight } else 0f
    val minWeight = if (weights.isNotEmpty()) weights.minOf { it.weight } else 0f

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Peso".tr("Weight"),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Button(
                onClick = { showWeightModal = true },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Registro".tr("Log"), fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "Actual".tr("Current"),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (currentWeight > 0f) "$currentWeight $currentUnit" else "--",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 28.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Peso máx".tr("Max Weight") + "   ${if (maxWeight > 0f) maxWeight else "--"}",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Peso mín".tr("Min Weight") + "   ${if (minWeight > 0f) minWeight else "--"}",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Área para el gráfico
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    if (weights.size > 1) {
                        // Variables for interaction
                        var tappedIndex by remember { mutableStateOf<Int?>(null) }
                        
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(weights) {
                                        detectTapGestures { offset ->
                                            if (weights.size < 2) return@detectTapGestures
                                            val stepX = size.width / (weights.size - 1).coerceAtLeast(1)
                                            // Find the closest point on X axis
                                            val closestIndex = (offset.x / stepX).roundToInt().coerceIn(0, weights.lastIndex)
                                            tappedIndex = closestIndex
                                        }
                                    }
                            ) {
                                val maxW = maxWeight * 1.05f
                                val minW = minWeight * 0.95f
                                val range = maxW - minW
                                
                                val stepX = size.width / (weights.size - 1).coerceAtLeast(1)
                                
                                val path = Path()
                                val fillPath = Path()
                                
                                val points = mutableListOf<Offset>()

                                weights.forEachIndexed { index, record ->
                                    val x = index * stepX
                                    val y = size.height - ((record.weight - minW) / range) * size.height
                                    val point = Offset(x, y.toFloat())
                                    points.add(point)
                                    
                                    if (index == 0) {
                                        path.moveTo(point.x, point.y)
                                        fillPath.moveTo(point.x, point.y)
                                    } else {
                                        path.lineTo(point.x, point.y)
                                        fillPath.lineTo(point.x, point.y)
                                    }
                                }
                                
                                fillPath.lineTo(size.width, size.height)
                                fillPath.lineTo(0f, size.height)
                                fillPath.close()
                                
                                val brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFF9800).copy(alpha = 0.5f),
                                        Color(0xFFFF9800).copy(alpha = 0.0f)
                                    )
                                )
                                
                                drawPath(
                                    path = fillPath,
                                    brush = brush
                                )
                                
                                drawPath(
                                    path = path,
                                    color = Color(0xFFFF9800),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                
                                // Draw dots
                                points.forEachIndexed { index, point ->
                                    val isSelected = index == tappedIndex
                                    drawCircle(
                                        color = if (isSelected) Color.White else Color(0xFFFF9800),
                                        radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                                        center = point
                                    )
                                    if (isSelected) {
                                        drawCircle(
                                            color = Color(0xFFFF9800),
                                            radius = 6.dp.toPx(),
                                            center = point,
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                    }
                                }
                            }
                            
                            // Tooltip for the tapped point
                            tappedIndex?.let { index ->
                                val record = weights[index]
                                
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF424242).copy(alpha = 0.9f),
                                        modifier = Modifier.align(Alignment.TopCenter)
                                    ) {
                                        Text(
                                            text = "${record.weight} ${record.unit}  •  ${record.dateStr}",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Place holder para cuando no hay suficientes datos
                        Text(
                            "Agrega más registros de peso para ver tu progreso",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }

    if (showWeightModal) {
        ModalBottomSheet(onDismissRequest = { showWeightModal = false }) {
            WeightEntryForm(
                onDismiss = { showWeightModal = false },
                onSave = { dateStr: String, weight: Float, unit: String ->
                    val record = WeightRecord(
                        id = UUID.randomUUID().toString(),
                        dateStr = dateStr,
                        weight = weight,
                        unit = unit
                    )
                    WeightHistoryStore.saveRecord(record)
                    showWeightModal = false
                }
            )
        }
    }
}

@Composable
fun WeightEntryForm(onDismiss: () -> Unit, onSave: (String, Float, String) -> Unit) {
    var weightInput by remember { mutableStateOf("") }
    var selectedUnit by remember { mutableStateOf(AppSettingsStore.weightUnit) }
    var dateStr by remember { mutableStateOf(LocalDate.now().toString()) }
    
    val context = LocalContext.current
    val calendar = Calendar.getInstance()
    
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            dateStr = String.format(Locale.getDefault(), "%d-%02d-%02d", year, month + 1, dayOfMonth)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Registrar Peso", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            IconButton(onClick = { datePickerDialog.show() }) {
                Icon(Icons.Filled.CalendarToday, contentDescription = "Cambiar fecha")
            }
        }
        
        Text("Fecha: $dateStr", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            OutlinedTextField(
                value = weightInput,
                onValueChange = { weightInput = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(120.dp),
                singleLine = true,
                label = { Text("Peso") }
            )
            Spacer(modifier = Modifier.width(16.dp))
            Row {
                FilterChip(
                    selected = selectedUnit == "kg",
                    onClick = { selectedUnit = "kg" },
                    label = { Text("kg") }
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilterChip(
                    selected = selectedUnit == "lb" || selectedUnit == "lbs",
                    onClick = { selectedUnit = "lb" },
                    label = { Text("lb") }
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = {
                val w = weightInput.trim().replace(',', '.').toFloatOrNull()
                if (w != null) {
                    onSave(dateStr, w, selectedUnit)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar")
        }
    }
}

@Composable
fun BmiCalculatorCard(
    userProfile: UserProfile?,
    onSaveHeightAndWeight: (Float, String, Float, String) -> Unit
) {
    var showEditModal by remember { mutableStateOf(false) }
    
    val latestRecord = WeightHistoryStore.getLatestRecord()
    val currentWeight = latestRecord?.weight ?: 0f
    val currentWeightUnit = latestRecord?.unit ?: AppSettingsStore.weightUnit
    val currentHeight = userProfile?.height ?: 0f
    val currentHeightUnit = userProfile?.heightUnit ?: "cm"

    val bmi = if (currentWeight > 0f && currentHeight > 0f) {
        val weightInKg = if (currentWeightUnit.equals("lbs", ignoreCase = true) || currentWeightUnit.equals("lb", ignoreCase = true)) currentWeight * 0.453592f else currentWeight
        val heightInMeters = if (currentHeightUnit.equals("cm", ignoreCase = true)) currentHeight / 100f else currentHeight * 0.3048f
        if (heightInMeters > 0f) weightInKg / (heightInMeters * heightInMeters) else 0f
    } else {
        0f
    }

    val classification = getBmiClassification(bmi).first
    val color = getBmiClassification(bmi).second

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "IMC".tr("BMI"),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Button(
                onClick = { showEditModal = true },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Editar".tr("Edit"), fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (bmi > 0f) String.format(Locale.getDefault(), "%.1f", bmi) else "--",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (bmi > 0f) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = classification,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF42A5F5))) // Bajo peso (Azul)
                    Box(Modifier.weight(1.2f).fillMaxHeight().background(Color(0xFF4CAF50))) // Peso normal (Verde)
                    Box(Modifier.weight(2f).fillMaxHeight().background(Color(0xFFFFEE58))) // Sobrepeso (Amarillo)
                    Box(Modifier.weight(1.5f).fillMaxHeight().background(Color(0xFFFFA726))) // Obesidad 1
                    Box(Modifier.weight(1.5f).fillMaxHeight().background(Color(0xFFEF5350))) // Obesidad 2
                    Box(Modifier.weight(1.5f).fillMaxHeight().background(Color(0xFFD32F2F))) // Obesidad 3
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("15", "18.5", "25", "30", "35", "40").forEach { mark ->
                        Text(
                            text = mark,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEditModal = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Altura".tr("Height"),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (currentHeight > 0f) "$currentHeight $currentHeightUnit" else "--",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Editar altura",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showEditModal) {
        Dialog(onDismissRequest = { showEditModal = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                var weightInput by remember(currentWeight) { mutableStateOf(if (currentWeight > 0f) currentWeight.toString() else "") }
                var selectedWeightUnit by remember(currentWeightUnit) { mutableStateOf(currentWeightUnit) }

                var heightInput by remember(currentHeight) { mutableStateOf(if (currentHeight > 0f) currentHeight.toString() else "") }
                var selectedHeightUnit by remember(currentHeightUnit) { mutableStateOf(currentHeightUnit) }

                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "IMC",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Peso",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(130.dp),
                            singleLine = true,
                            label = { Text("Peso") }
                        )
                        Row {
                            FilterChip(
                                selected = selectedWeightUnit == "kg",
                                onClick = { selectedWeightUnit = "kg" },
                                label = { Text("kg") }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilterChip(
                                selected = selectedWeightUnit == "lb" || selectedWeightUnit == "lbs",
                                onClick = { selectedWeightUnit = "lb" },
                                label = { Text("lb") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Altura",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = heightInput,
                            onValueChange = { heightInput = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(130.dp),
                            singleLine = true,
                            label = { Text("Altura") }
                        )
                        Row {
                            FilterChip(
                                selected = selectedHeightUnit == "cm",
                                onClick = { selectedHeightUnit = "cm" },
                                label = { Text("cm") }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilterChip(
                                selected = selectedHeightUnit == "ft",
                                onClick = { selectedHeightUnit = "ft" },
                                label = { Text("ft") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = { showEditModal = false },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Cancelar", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val h = heightInput.trim().replace(',', '.').toFloatOrNull() ?: 0f
                                val w = weightInput.trim().replace(',', '.').toFloatOrNull() ?: 0f
                                onSaveHeightAndWeight(h, selectedHeightUnit, w, selectedWeightUnit)
                                showEditModal = false
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = CircleShape
                        ) {
                            Text("Guardar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

fun getBmiClassification(bmi: Float): Pair<String, Color> {
    return when {
        bmi <= 0f -> "N/A" to Color.Gray
        bmi < 18.5f -> "Bajo peso".tr("Underweight") to Color(0xFF42A5F5)
        bmi < 25.0f -> "Peso normal".tr("Normal weight") to Color(0xFF4CAF50)
        bmi < 30.0f -> "Sobrepeso".tr("Overweight") to Color(0xFFFFEE58)
        else -> "Obesidad".tr("Obesity") to Color(0xFFEF5350)
    }
}
