package co.edu.unal.dadm.mova.presentation.screen.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.unal.dadm.mova.core.di.CoachContainer
import co.edu.unal.dadm.mova.presentation.components.MovaPrimaryButton
import co.edu.unal.dadm.mova.presentation.components.TopBarBack
import co.edu.unal.dadm.mova.presentation.theme.MovaTheme
import co.edu.unal.dadm.mova.presentation.viewmodel.coach.CoachIntroEvent
import co.edu.unal.dadm.mova.presentation.viewmodel.coach.CoachIntroViewModel

@Composable
fun CoachIntroRoute(onStart: () -> Unit, onBack: () -> Unit) {
    val viewModel: CoachIntroViewModel = viewModel(
        factory = viewModelFactory { initializer { CoachIntroViewModel(CoachContainer.preferences) } }
    )
    CoachIntroScreen { event ->
        when (event) {
            CoachIntroEvent.Start -> viewModel.start(onStart)
            CoachIntroEvent.Back -> onBack()
        }
    }
}

@Composable
fun CoachIntroScreen(onEvent: (CoachIntroEvent) -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopBarBack(onBack = { onEvent(CoachIntroEvent.Back) })
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(140.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Text("🤖", fontSize = 64.sp)
        }
        Column(
            Modifier.padding(top = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Talk to your Personal AI Fitness Coach",
                fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center
            )
            Text(
                "Uplift knows your meals and activity, and gives you tips for your day.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
            )
            Text("Uplift no reemplaza el consejo médico", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.weight(1f))
        MovaPrimaryButton(text = "Empezar", onClick = { onEvent(CoachIntroEvent.Start) }, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun CoachIntroLightPreview() = MovaTheme(darkTheme = false) { CoachIntroScreen {} }

@Preview(name = "Dark", showBackground = true)
@Composable
private fun CoachIntroDarkPreview() = MovaTheme(darkTheme = true) { CoachIntroScreen {} }
