package com.carlos.homefittraker

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class HomeFitWidget : GlanceAppWidget() {
    // 1. Habilitamos el modo de tamaño exacto para detectar cuando el usuario lo estira
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            WidgetUI()
        }
    }
}

@Composable
fun WidgetUI() {
    // 2. Obtenemos el tamaño actual del widget en tiempo real
    val size = LocalSize.current


    val isExpanded = size.height >= 150.dp // Si el usuario lo hace muy alto
    val isCompact = size.height < 100.dp || size.width < 150.dp // Si lo hace pequeñito

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(0xFF1E293B)) // Color de superficie de tu app
            .padding(16.dp)
            .cornerRadius(16.dp),
        verticalAlignment = if (isCompact) Alignment.CenterVertically else Alignment.Top
    ) {

        Text(
            text = "HomeFit Tracker",
            style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = if (isCompact) 14.sp else 16.sp,
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(modifier = GlanceModifier.height(12.dp))

        // INFORMACIÓN PRINCIPAL (No se muestra si es muy pequeño)
        if (!isCompact) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🔥 Racha:",
                    style = TextStyle(color = ColorProvider(Color.LightGray), fontSize = 14.sp)
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = "5 Días",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF38BDF8)), // Azul claro
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = GlanceModifier.height(12.dp))
        }

        if (isExpanded) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A)) // Fondo un poco más oscuro para resaltar
                    .padding(12.dp)
                    .cornerRadius(8.dp)
            ) {
                Text(
                    text = "Último entrenamiento:",
                    style = TextStyle(color = ColorProvider(Color.Gray), fontSize = 12.sp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "Pecho y Tríceps (45 min)",
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                )

                Spacer(modifier = GlanceModifier.height(8.dp))

                // Meta semanal añadida para aprovechar el espacio ampliado
                Text(
                    text = "Meta semanal: 3/5 días",
                    style = TextStyle(color = ColorProvider(Color(0xFF38BDF8)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }
            Spacer(modifier = GlanceModifier.height(16.dp))
        }

        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(44.dp) // Altura explícita para evitar que el texto desaparezca
                .background(Color(0xFF0284C7))
                .cornerRadius(12.dp)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isCompact) "▶ ENTRENAR" else "▶ INICIAR ENTRENAMIENTO",
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

class HomeFitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HomeFitWidget()
}