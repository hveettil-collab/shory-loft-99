package app.marigold.demo

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import app.marigold.demo.ui.MarigoldApp

/** A FragmentActivity because the system biometric prompt needs one. */
class MainActivity : FragmentActivity() {
    private val app get() = application as DemoApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val canUseBiometrics =
            BiometricManager.from(this).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
        setContent {
            MarigoldApp(app.repository, app.session, onBiometric = if (canUseBiometrics) ::askBiometric else null)
        }
    }

    override fun onStart() {
        super.onStart()
        app.session.onForeground()
        app.repository.runDueTransfers()
    }

    override fun onStop() {
        super.onStop()
        app.session.onBackground()
    }

    private fun askBiometric() {
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) =
                    app.session.login()
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Log in to Marigold Demo")
                .setSubtitle("Demo app, not a real bank")
                .setNegativeButtonText("Use PIN")
                .setAllowedAuthenticators(BIOMETRIC_WEAK)
                .build(),
        )
    }
}
