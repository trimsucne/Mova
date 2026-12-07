package co.edu.unal.dadm.mova.presentation.screen.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.unal.dadm.mova.domain.repository.AuthRepository
import co.edu.unal.dadm.mova.presentation.components.CurvedHeader
import co.edu.unal.dadm.mova.presentation.components.MovaPrimaryButton
import co.edu.unal.dadm.mova.presentation.components.MovaTextField
import kotlinx.coroutines.launch

@Composable
fun MainSecurityScreen(
    repository: AuthRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUser by repository.currentUser.collectAsStateWithLifecycle()
    var email by remember(currentUser) { mutableStateOf(currentUser?.email ?: "elementary221b@gmail.com") }
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CurvedHeader(title = "Main Security", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Change Password & Security", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)

            MovaTextField(value = email, onValueChange = { email = it }, label = "Email Address", placeholder = "elementary221b@gmail.com", leadingIconText = "✉")
            MovaTextField(value = oldPassword, onValueChange = { oldPassword = it }, label = "Current Password", placeholder = "••••••••••••", leadingIconText = "🔒")
            MovaTextField(value = newPassword, onValueChange = { newPassword = it }, label = "New Password", placeholder = "••••••••••••", leadingIconText = "🔒")
            MovaTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = "Confirm New Password", placeholder = "••••••••••••", leadingIconText = "🔒")

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    color = if (isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            MovaPrimaryButton(
                text = "Update Security",
                enabled = !isLoading,
                onClick = {
                    if (email.isBlank()) {
                        statusMessage = "Please enter email"
                        isSuccess = false
                        return@MovaPrimaryButton
                    }
                    if (newPassword.isNotEmpty() && newPassword != confirmPassword) {
                        statusMessage = "Passwords do not match"
                        isSuccess = false
                        return@MovaPrimaryButton
                    }

                    scope.launch {
                        isLoading = true
                        val result = repository.sendPasswordReset(email)
                        isLoading = false
                        if (result is co.edu.unal.dadm.mova.core.common.Result.Success) {
                            statusMessage = "Password reset email sent to $email"
                            isSuccess = true
                        } else if (result is co.edu.unal.dadm.mova.core.common.Result.Error) {
                            statusMessage = result.message
                            isSuccess = false
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )

            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}
