package co.edu.unal.dadm.mova.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.unal.dadm.mova.presentation.theme.MovaInk
import co.edu.unal.dadm.mova.presentation.theme.MovaMuted
import co.edu.unal.dadm.mova.presentation.theme.MovaTheme

/** Estado vacío genérico: título y mensaje opcional, centrados. */
@Composable
fun EmptyState(title: String, modifier: Modifier = Modifier, message: String? = null) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MovaInk, textAlign = TextAlign.Center)
        if (message != null) Text(message, color = MovaMuted, textAlign = TextAlign.Center)
    }
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun EmptyStateLightPreview() = MovaTheme(darkTheme = false) { EmptyState("No chats yet", message = "Start a conversation with Uplift.") }

@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF111214)
@Composable
private fun EmptyStateDarkPreview() = MovaTheme(darkTheme = true) { EmptyState("No chats yet") }
