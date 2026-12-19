package tech.messagelab.agent.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import tech.messagelab.agent.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MeshBackground() {
    // Exactly matching the reference blue palette
    val baseColor = ReferenceBlue
    val highlightColor = ReferenceBlueLighter

    val infiniteTransition = rememberInfiniteTransition(label = "mesh")
    
    // Very slow, subtle motion to simulate the soft highlight in the reference
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(25000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "phase1",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Base Background
        drawRect(color = baseColor)

        // Large, soft radial highlight matching the reference image's composition
        val centerX = size.width * (0.5f + (0.1f * sin(phase1 * 2 * Math.PI.toFloat()).toFloat()))
        val centerY = size.height * (0.45f + (0.05f * cos(phase1 * 2 * Math.PI.toFloat()).toFloat()))
        
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(highlightColor.copy(alpha = 0.4f), Color.Transparent),
                center = Offset(centerX, centerY),
                radius = size.width * 1.5f,
            ),
            center = Offset(centerX, centerY),
            radius = size.width * 1.5f,
        )
        
        // Another subtle overlay for depth
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(highlightColor.copy(alpha = 0.2f), Color.Transparent),
                center = Offset(size.width * 0.2f, size.height * 0.8f),
                radius = size.width * 1.2f,
            ),
            center = Offset(size.width * 0.2f, size.height * 0.8f),
            radius = size.width * 1.2f,
        )
    }
}
