package co.edu.unal.dadm.mova.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import co.edu.unal.dadm.mova.presentation.theme.MovaField
import co.edu.unal.dadm.mova.presentation.theme.MovaInk
import co.edu.unal.dadm.mova.presentation.theme.MovaOrange
import co.edu.unal.dadm.mova.presentation.theme.MovaTheme

/** Burbuja de chat: usuario a la derecha (naranja), coach a la izquierda (gris). */
@Composable
fun ChatBubble(text: String, isUser: Boolean, modifier: Modifier = Modifier, isPending: Boolean = false) {
    Box(modifier.fillMaxWidth(), contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Text(
            text = text,
            color = if (isUser) Color.White else MovaInk,
            fontStyle = if (isPending) FontStyle.Italic else FontStyle.Normal,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp, topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .background(if (isUser) MovaOrange else MovaField)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun ChatBubbleLightPreview() = MovaTheme(darkTheme = false) {
    Column { ChatBubble("¿Qué ceno hoy?", isUser = true); ChatBubble("Prueba un bowl de quinoa con garbanzos.", isUser = false) }
}

@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF111214)
@Composable
private fun ChatBubbleDarkPreview() = MovaTheme(darkTheme = true) {
    Column { ChatBubble("¿Qué ceno hoy?", isUser = true); ChatBubble("escribiendo…", isUser = false, isPending = true) }
}
