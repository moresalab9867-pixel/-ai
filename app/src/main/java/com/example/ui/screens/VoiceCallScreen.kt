package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AppLanguages
import com.example.ui.theme.GoldAntique

@Composable
fun VoiceCallScreen(
    languageCode: String,
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    isMuted: Boolean,
    rmsLevel: Float,
    partialTranscript: String,
    lastTranscript: String,
    lastResponse: String,
    voiceStatusNote: String?,
    errorMessage: String?,
    onStartTurn: () -> Unit,
    onStopListeningOrSpeaking: () -> Unit,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
) {
    val context = LocalContext.current
    val strings = AppLanguages.strings(languageCode)
    val lang = AppLanguages.byCode(languageCode)

    BackHandler { onEndCall() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartTurn()
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) onStartTurn() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val activeAmp by animateFloatAsState(
        targetValue = if (isListening) (1f + rmsLevel * 0.45f) else if (isSpeaking) idlePulse * 1.12f else idlePulse,
        animationSpec = tween(120),
        label = "amp",
    )

    val statusText = when {
        isListening -> strings.voiceListening
        isThinking -> strings.voiceThinking
        isSpeaking -> strings.voiceSpeaking
        else -> strings.voiceTapToSpeak
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF071A14),
                        Color(0xFF0B2F23),
                        Color(0xFF06130F),
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.1f),
                ) {
                    Text(
                        text = "${strings.voiceCallTitle}  •  ${lang.nativeName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFECF6F1),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldAntique,
                )
            }

            // Center breathing orb & transcript
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier.size(220.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val baseRadius = size.minDimension * 0.28f * activeAmp
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    GoldAntique.copy(alpha = if (isSpeaking) 0.45f else 0.22f),
                                    Color(0xFF1F7A5B).copy(alpha = 0.12f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = baseRadius * 1.9f,
                            ),
                            radius = baseRadius * 1.9f,
                            center = center,
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    if (isListening) Color(0xFF5EEAD4) else GoldAntique,
                                    Color(0xFF0F5C42),
                                    Color(0xFF082D21),
                                ),
                                center = center,
                                radius = baseRadius,
                            ),
                            radius = baseRadius,
                            center = center,
                        )
                    }
                    Icon(
                        imageVector = when {
                            isListening -> Icons.Rounded.Mic
                            isSpeaking -> Icons.Rounded.VolumeUp
                            else -> Icons.Rounded.MicOff
                        },
                        contentDescription = statusText,
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(36.dp),
                    )
                }

                Spacer(Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val shownUser = partialTranscript.ifBlank { lastTranscript }
                    if (shownUser.isNotBlank()) {
                        Text(
                            text = "“$shownUser”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB7D4C8),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    if (lastResponse.isNotBlank()) {
                        Text(
                            text = lastResponse,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFB4AB),
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (!voiceStatusNote.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = voiceStatusNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAntique.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Bottom call controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledIconButton(
                    onClick = onToggleMute,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.White.copy(alpha = if (isMuted) 0.28f else 0.14f),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("voice_mute_button"),
                ) {
                    Icon(
                        if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = if (isMuted) strings.voiceUnmute else strings.voiceMute,
                    )
                }

                FilledIconButton(
                    onClick = {
                        if (isListening || isSpeaking || isThinking) {
                            onStopListeningOrSpeaking()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartTurn()
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isListening) GoldAntique else Color(0xFF147D5B),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("voice_talk_button"),
                ) {
                    Icon(
                        if (isListening || isSpeaking || isThinking) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = strings.voiceTapToSpeak,
                        modifier = Modifier.size(32.dp),
                    )
                }

                FilledIconButton(
                    onClick = onEndCall,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color(0xFFD13A3A),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("voice_end_call_button"),
                ) {
                    Icon(
                        Icons.Rounded.CallEnd,
                        contentDescription = strings.voiceEndCall,
                    )
                }
            }
        }
    }
}
