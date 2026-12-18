package com.catatin.app.util

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Apakah HP punya sidik jari (atau biometrik lain) yang sudah didaftarkan. */
fun biometricAvailable(context: Context): Boolean =
    BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

/** Tampilkan dialog sidik jari sistem. [onSuccess] dipanggil kalau berhasil; batal atau gagal diabaikan (PIN tetap bisa). */
fun showBiometricPrompt(activity: FragmentActivity, title: String, onSuccess: () -> Unit) {
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle("Buka buku kasbon")
        .setNegativeButtonText("Pakai PIN")
        .setAllowedAuthenticators(BIOMETRIC_WEAK)
        .build()
    runCatching { prompt.authenticate(info) }
}
