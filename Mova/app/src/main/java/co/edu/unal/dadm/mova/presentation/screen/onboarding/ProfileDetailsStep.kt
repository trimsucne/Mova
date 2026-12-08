package co.edu.unal.dadm.mova.presentation.screen.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import co.edu.unal.dadm.mova.presentation.components.MovaTextField

@Composable
fun ProfileDetailsStep(
    name: String,
    location: String,
    onNameChanged: (String) -> Unit,
    onLocationChanged: (String) -> Unit,
    onContinue: () -> Unit
) {
    AssessmentStep(
        stepIndex = 1,
        totalSteps = 10,
        title = "Let's get to know you",
        description = "Add your name and location to personalize your fitness experience.",
        canContinue = name.isNotBlank() && location.isNotBlank(),
        onContinue = onContinue
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            MovaTextField(
                value = name,
                onValueChange = onNameChanged,
                label = "Your name",
                placeholder = "Enter your name",
                leadingIconText = "👤",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            MovaTextField(
                value = location,
                onValueChange = onLocationChanged,
                label = "Location",
                placeholder = "City, country",
                leadingIconText = "📍",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            Text(
                text = "Both fields are required.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
