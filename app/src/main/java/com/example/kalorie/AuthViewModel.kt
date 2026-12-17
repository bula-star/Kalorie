
package com.example.kalorie

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth

class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    var userId by mutableStateOf(auth.currentUser?.uid)
        private set

    var loading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    private val listener =
        FirebaseAuth.AuthStateListener { firebaseAuth ->
            userId = firebaseAuth.currentUser?.uid
        }

    init {
        auth.addAuthStateListener(listener)
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            error = "Podaj adres e-mail i hasło."
            return
        }

        loading = true
        error = null

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                loading = false

                if (!task.isSuccessful) {
                    error = "Logowanie nie powiodło się. " +
                            "Sprawdź dane i połączenie internetowe."
                }
            }
    }

    fun register(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            error = "Podaj adres e-mail i hasło " +
                    "zawierające co najmniej 6 znaków."
            return
        }

        loading = true
        error = null

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                loading = false

                if (!task.isSuccessful) {
                    error = "Nie udało się utworzyć konta. " +
                            "Sprawdź dane i połączenie."
                }
            }
    }

    fun logout() {
        auth.signOut()
    }

    override fun onCleared() {
        auth.removeAuthStateListener(listener)
        super.onCleared()
    }
}
