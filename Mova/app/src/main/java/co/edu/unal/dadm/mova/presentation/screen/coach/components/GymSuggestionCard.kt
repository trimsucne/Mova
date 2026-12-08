package co.edu.unal.dadm.mova.presentation.screen.coach.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.unal.dadm.mova.domain.model.Gym
import co.edu.unal.dadm.mova.presentation.theme.MovaInk
import co.edu.unal.dadm.mova.presentation.theme.MovaMuted
import co.edu.unal.dadm.mova.presentation.theme.MovaOrange
import co.edu.unal.dadm.mova.presentation.theme.MovaColor
import co.edu.unal.dadm.mova.presentation.theme.MovaTheme

/** Gimnasios sugeridos por el coach (§2 C6). Tocar uno abre la ruta de direcciones de Fitness. */
@Composable
fun GymSuggestionCard(gyms: List<Gym>, onGymClick: (String) -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MovaColor.PrimaryOrangeLight)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Gyms near you", fontWeight = FontWeight.Bold, color = MovaInk)
            gyms.forEach { gym ->
                Row(
                    Modifier.fillMaxWidth().clickable { onGymClick(gym.id) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = MovaOrange)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(gym.name, fontWeight = FontWeight.SemiBold, color = MovaInk)
                        Text(gym.address, fontSize = 12.sp, color = MovaMuted)
                    }
                    Text("Directions →", fontSize = 12.sp, color = MovaOrange, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private val previewGyms = listOf(Gym("g1", "Bodytech Chapinero", "Cra. 13 #63-39", 0.0, 0.0), Gym("g2", "Smart Fit", "Cl. 45 #13-20", 0.0, 0.0))

@Preview(name = "Light", showBackground = true)
@Composable
private fun GymSuggestionCardLightPreview() = MovaTheme(darkTheme = false) { GymSuggestionCard(previewGyms, {}) }

@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF111214)
@Composable
private fun GymSuggestionCardDarkPreview() = MovaTheme(darkTheme = true) { GymSuggestionCard(previewGyms, {}) }
