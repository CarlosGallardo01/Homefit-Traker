package com.carlos.homefittraker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlos.homefittraker.data.WorkoutHistoryStore
import java.time.LocalDate

@Composable
fun StreakScreen(
    onBack: () -> Unit,
    onStartWorkout: () -> Unit,
    onViewReward: () -> Unit
) {
    val today = remember { LocalDate.now() }
    
    // Calcular días únicos de entrenamiento en los últimos 7 días
    val workedOutDates = remember(WorkoutHistoryStore.history) {
        WorkoutHistoryStore.history.map { it.date }.distinct()
    }
    
    // Calcular racha actual (simplificado)
    val streakDays = remember(workedOutDates) {
        var count = 0
        var d = today
        // Contamos desde hoy hacia atrás sin romper
        while (workedOutDates.contains(d)) {
            count++
            d = d.minusDays(1)
        }
        // Si no hizo hoy, probar desde ayer
        if (count == 0) {
            d = today.minusDays(1)
            while (workedOutDates.contains(d)) {
                count++
                d = d.minusDays(1)
            }
        }
        count
    }
    
    val bestStreak = maxOf(streakDays, 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Cabecera
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Icono de Llama (animable luego) y número
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(140.dp)
        ) {
            // Icono temporal de llama usando shape custom o icono grande
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = "Racha",
                tint = Color(0xFFFF5252),
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = streakDays.toString(),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 50.sp,
                color = Color.White,
                modifier = Modifier.padding(top = 20.dp) // Ajuste visual sobre el fuego
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Días de racha",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Mejor: $bestStreak día(s)",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Calendario de la semana
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val startOfWeek = today.minusDays((today.dayOfWeek.value - 1).toLong())
                val weekDays = (0..6).map { startOfWeek.plusDays(it.toLong()) }
                val dayNames = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekDays.forEachIndexed { index, date ->
                        val hasWorkout = workedOutDates.contains(date)
                        val isToday = date == today
                        
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = dayNames[index],
                                fontSize = 12.sp,
                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hasWorkout) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (hasWorkout) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Completado",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "¡Vas en racha! Completa un entrenamiento para extender tu racha de $streakDays días.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Botones
        OutlinedButton(
            onClick = onStartWorkout,
            shape = RoundedCornerShape(25.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("Empezar entrenamiento", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onViewReward,
            shape = RoundedCornerShape(25.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text("Ver recompensa", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
    }
}