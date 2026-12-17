
package com.example.kalorie

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onGuest: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        focusedLabelColor = Color.Black,
        unfocusedLabelColor = Color.DarkGray,
        cursorColor = Color.Black
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(50.dp))

        Text(
            text = "Kalorie",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Text("Zaloguj się lub utwórz nowe konto")

        OutlinedTextField(
            value = email,
            colors = fieldColors,
            onValueChange = { email = it },
            label = { Text("Adres e-mail", Modifier.background(Color.White)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = password,
            colors = fieldColors,
            onValueChange = { password = it },
            label = { Text("Hasło", Modifier.background(Color.White)) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                viewModel.login(email.trim(), password)
            },
            enabled = !viewModel.loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Zaloguj się")
        }

        OutlinedButton(
            onClick = {
                viewModel.register(email.trim(), password)
            },
            enabled = !viewModel.loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Utwórz konto")
        }

        TextButton(
            onClick = onGuest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Kontynuuj bez logowania")
        }

        if (viewModel.loading) {
            CircularProgressIndicator()
        }

        viewModel.error?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
