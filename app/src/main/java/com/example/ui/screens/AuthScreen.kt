package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GoogleAuthHelper
import com.example.ui.theme.DevilAmberLight
import com.example.ui.theme.DevilBloodRed
import com.example.ui.theme.DevilCrimsonDark
import com.example.ui.theme.DevilEyesOrange
import com.example.ui.theme.DevilTextPrimary
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(context)
    }

    val pulseTransition = rememberInfiniteTransition(label = "devilPulse")
    val eyeGlow by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eyeGlow",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        DevilBloodRed.copy(alpha = 0.72f),
                        DevilCrimsonDark,
                        DevilCrimsonDark,
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            DevilFaceHeroCanvas(
                glow = eyeGlow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
            )

            Text(
                text = stringResource(R.string.auth_title),
                style = MaterialTheme.typography.displayLarge,
                color = DevilTextPrimary,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.auth_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage ?: "",
                        color = DevilAmberLight,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Button(
                onClick = {
                    if (!isLoading) {
                        errorMessage = null
                        isLoading = true
                        scope.launch {
                            val result = GoogleAuthHelper.signInWithGoogle(context)
                            isLoading = false
                            result.onFailure { err ->
                                errorMessage = err.localizedMessage ?: "Échec de connexion Google"
                            }
                        }
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DevilEyesOrange,
                    contentColor = DevilCrimsonDark,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("google_sign_in_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = DevilCrimsonDark,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.auth_loading),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.auth_google_button),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun DevilFaceHeroCanvas(
    glow: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Dark crimson silhouette banner
        drawRoundRect(
            color = Color(0xFF140402),
            topLeft = Offset(0f, 8f),
            size = Size(w, h - 16f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(28f, 28f),
        )

        // Jagged upper teeth
        val teethCount = 10
        val toothW = (w - 32f) / teethCount
        val topY = 14f
        val topTeethPath = Path().apply {
            moveTo(16f, topY)
            for (i in 0 until teethCount) {
                val x0 = 16f + i * toothW
                lineTo(x0 + toothW * 0.5f, topY + 22f)
                lineTo(x0 + toothW, topY)
            }
            close()
        }
        drawPath(topTeethPath, color = Color(0xFFFFF5E9).copy(alpha = 0.9f))

        // Jagged lower teeth
        val botY = h - 14f
        val botTeethPath = Path().apply {
            moveTo(16f, botY)
            for (i in 0 until teethCount) {
                val x0 = 16f + i * toothW
                lineTo(x0 + toothW * 0.5f, botY - 22f)
                lineTo(x0 + toothW, botY)
            }
            close()
        }
        drawPath(botTeethPath, color = Color(0xFFFFF5E9).copy(alpha = 0.9f))

        // Fierce slanted devil eyes
        val eyeCy = h * 0.45f
        val eyeOffset = w * 0.16f
        val eyeColor = DevilEyesOrange.copy(alpha = glow)

        val leftEye = Path().apply {
            moveTo(w / 2f - eyeOffset - 36f, eyeCy - 18f)
            lineTo(w / 2f - eyeOffset + 22f, eyeCy + 4f)
            lineTo(w / 2f - eyeOffset - 18f, eyeCy + 20f)
            close()
        }
        val rightEye = Path().apply {
            moveTo(w / 2f + eyeOffset + 36f, eyeCy - 18f)
            lineTo(w / 2f + eyeOffset - 22f, eyeCy + 4f)
            lineTo(w / 2f + eyeOffset + 18f, eyeCy + 20f)
            close()
        }
        drawPath(leftEye, color = eyeColor)
        drawPath(rightEye, color = eyeColor)

        // Small black runner silhouette running from spikes at the bottom center
        val rx = w * 0.5f - 10f
        val ry = botY - 52f
        drawRect(
            color = DevilEyesOrange.copy(alpha = 0.35f),
            topLeft = Offset(rx - 4f, ry - 4f),
            size = Size(28f, 34f),
        )
        drawCircle(
            color = DevilTextPrimary,
            radius = 7f,
            center = Offset(rx + 10f, ry + 7f),
        )
        drawRect(
            color = DevilTextPrimary,
            topLeft = Offset(rx + 4f, ry + 14f),
            size = Size(12f, 14f),
        )
    }
}
