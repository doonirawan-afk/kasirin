package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

@Composable
fun CosmicBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicBackground)
    ) {
        // Draw the background glowing aurora spots using radial gradients
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Cyan-Teal ambient glow at top right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CosmicCyan.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.width * 0.7f
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.85f, size.height * 0.15f)
            )

            // Purple-Magenta ambient glow in the middle/left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CosmicPurple.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.5f),
                    radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.15f, size.height * 0.5f)
            )

            // Bright pink/magenta neon light at bottom right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CosmicMagenta.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.8f, size.height * 0.85f),
                    radius = size.width * 0.6f
                ),
                radius = size.width * 0.6f,
                center = Offset(size.width * 0.8f, size.height * 0.85f)
            )
        }
        
        content()
    }
}
