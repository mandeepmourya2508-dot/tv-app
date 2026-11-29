package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.theme.VibrantCoralBottom
import com.example.ui.theme.VibrantCoralTop
import com.example.ui.theme.VibrantCyanBottom
import com.example.ui.theme.VibrantCyanTop
import com.example.ui.theme.VibrantPinkBottom
import com.example.ui.theme.VibrantPinkTop
import com.example.ui.theme.VibrantVioletBottom
import com.example.ui.theme.VibrantVioletTop
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSearchSheet(
    tvName: String,
    onSearchQuery: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isListening by remember { mutableStateOf(false) }
    var spokenText by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Tap the glowing mic and say a movie, show, or YouTube search") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val first = matches?.firstOrNull()?.trim().orEmpty()
        if (first.isNotEmpty()) {
            spokenText = first
            statusText = "Recognized: \"$first\""
        }
    }

    fun startSpeechListening() {
        val sr = recognizer
        if (sr == null) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search on $tvName")
            }
            runCatching { systemSpeechLauncher.launch(intent) }
                .onFailure {
                    statusText = "Voice recognizer unavailable on this device — type below to search."
                }
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        statusText = "Listening… speak clearly now"
        isListening = true
        runCatching { sr.startListening(intent) }
            .onFailure {
                isListening = false
                statusText = "Could not start microphone — tap again or use System Voice."
            }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            startSpeechListening()
        } else {
            statusText = "Microphone permission denied. You can still type below or use System Voice."
        }
    }

    DisposableEffect(recognizer) {
        if (recognizer != null) {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    statusText = "Listening… speak now"
                }

                override fun onBeginningOfSpeech() {
                    statusText = "Hearing your voice…"
                }

                override fun onRmsChanged(rmsdB: Float) {
                    rmsLevel = (rmsdB / 10f).coerceIn(0f, 1f)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isListening = false
                    rmsLevel = 0f
                }

                override fun onError(error: Int) {
                    isListening = false
                    rmsLevel = 0f
                    statusText = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — tap the mic to try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard — tap the mic to retry."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio capture error — check microphone."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Voice recognition needs network or offline speech pack — try System Voice."
                        else -> "Tap mic again or use System Voice below."
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    rmsLevel = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    if (best.isNotEmpty()) {
                        spokenText = best
                        statusText = "Ready to search \"$best\" on $tvName"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        spokenText = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        onDispose {
            runCatching { recognizer?.destroy() }
        }
    }

    LaunchedEffect(Unit) {
        if (hasMicPermission) {
            startSpeechListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val pulse = rememberInfiniteTransition(label = "voiceOrbPulse")
    val idlePulse by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "idlePulse"
    )
    val dynamicRingScale by animateFloatAsState(
        targetValue = if (isListening) 1f + (rmsLevel * 0.35f) else 1f,
        label = "voiceRmsScale"
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Speak to Search",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // 3D Glowing Voice Orb
            Box(
                modifier = Modifier.size(132.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isListening) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .scale(idlePulse * dynamicRingScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        VibrantPinkTop.copy(alpha = 0.40f),
                                        VibrantVioletTop.copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                Tactile3DKey(
                    onClick = {
                        if (!hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (isListening) {
                            recognizer?.stopListening()
                            isListening = false
                        } else {
                            startSpeechListening()
                        }
                    },
                    topColor = if (isListening) VibrantCoralTop else VibrantPinkTop,
                    bottomColor = if (isListening) VibrantCoralBottom else VibrantPinkBottom,
                    lipColor = if (isListening) Color(0xFF7F1D1D) else Color(0xFF581C87),
                    shape = CircleShape,
                    depth = 5.dp,
                    testTag = "voice_sheet_mic_orb",
                    modifier = Modifier.size(92.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isListening -> Icons.Rounded.Stop
                            spokenText.isNotBlank() -> Icons.Rounded.GraphicEq
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = if (isListening) "Stop listening" else "Start voice search",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            OutlinedTextField(
                value = spokenText,
                onValueChange = { spokenText = it },
                label = { Text("Recognized search query") },
                placeholder = { Text("e.g. Action movies, Cooking show…") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_search_text_field")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                        }
                        runCatching { systemSpeechLauncher.launch(intent) }
                            .onFailure {
                                statusText = "No system speech prompt available — edit text above."
                            }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("voice_system_fallback_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("System Voice")
                }

                Tactile3DKey(
                    onClick = {
                        if (spokenText.isNotBlank()) {
                            onSearchQuery(spokenText.trim())
                            onDismiss()
                        }
                    },
                    topColor = if (spokenText.isNotBlank()) VibrantCyanTop else VibrantVioletTop.copy(alpha = 0.45f),
                    bottomColor = if (spokenText.isNotBlank()) VibrantCyanBottom else VibrantVioletBottom.copy(alpha = 0.45f),
                    lipColor = Color(0xFF0E7490),
                    shape = RoundedCornerShape(16.dp),
                    depth = 4.dp,
                    testTag = "voice_search_submit_button",
                    modifier = Modifier
                        .weight(1.25f)
                        .height(50.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search on TV",
                            tint = Color(0xFF031F26),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Search TV",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF031F26),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
