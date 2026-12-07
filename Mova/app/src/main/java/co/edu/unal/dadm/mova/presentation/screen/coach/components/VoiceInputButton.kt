package co.edu.unal.dadm.mova.presentation.screen.coach.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import co.edu.unal.dadm.mova.presentation.components.MovaIcons
import co.edu.unal.dadm.mova.presentation.theme.MovaMuted
import co.edu.unal.dadm.mova.presentation.theme.MovaOrange

/**
 * El coach habla español: se dicta en español aunque el teléfono esté en otro idioma,
 * porque con el idioma del sistema (p. ej. inglés) el reconocedor transcribe mal.
 */
private const val DICTATION_LANGUAGE = "es-CO"

/**
 * Dictado con SpeechRecognizer (§7.2). No se muestra si el dispositivo no tiene reconocedor.
 * El texto reconocido se entrega con [onResult]; no se envía solo.
 */
@Composable
fun VoiceInputButton(
    isListening: Boolean,
    onListeningChange: (Boolean) -> Unit,
    onResult: (String) -> Unit,
    onPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val available = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    if (!available) return

    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnListening by rememberUpdatedState(onListeningChange)
    val recognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }

    DisposableEffect(recognizer) {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let(currentOnResult)
                currentOnListening(false)
            }
            override fun onError(error: Int) = currentOnListening(false)
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        onDispose { recognizer.destroy() }
    }

    fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, DICTATION_LANGUAGE)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, DICTATION_LANGUAGE)
        recognizer.startListening(intent)
        onListeningChange(true)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startListening() else onPermissionDenied()
    }

    IconButton(
        modifier = modifier,
        onClick = {
            when {
                isListening -> { recognizer.stopListening(); onListeningChange(false) }
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED -> startListening()
                else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    ) {
        Icon(
            MovaIcons.Mic,
            contentDescription = if (isListening) "Stop dictation" else "Dictate message",
            tint = if (isListening) MovaOrange else MovaMuted
        )
    }
}
