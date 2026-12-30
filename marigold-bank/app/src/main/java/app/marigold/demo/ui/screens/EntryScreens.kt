package app.marigold.demo.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.Dates
import app.marigold.demo.data.Session
import app.marigold.demo.ui.components.Logo
import app.marigold.demo.ui.components.Panel
import app.marigold.demo.ui.components.PillButton
import app.marigold.demo.ui.components.PinSheet
import app.marigold.demo.ui.components.PrimaryButton
import app.marigold.demo.ui.theme.Palette
import app.marigold.demo.ui.theme.Space
import com.composables.icons.lucide.Fingerprint
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ShieldCheck
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val bloom = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        bloom.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        delay(450)
        onDone()
    }
    Column(
        Modifier.fillMaxSize().background(Palette.Page),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        Logo(128.dp, bloom = bloom.value)
        Spacer(Modifier.height(Space.xl))
        Text("Marigold Bank", Modifier.alpha(bloom.value), style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun LoginScreen(repo: BankRepository, session: Session, onBiometric: (() -> Unit)?) {
    val state by repo.state.collectAsStateWithLifecycle()
    var enteringPin by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Palette.Header)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(Space.lg),
            Arrangement.spacedBy(Space.lg),
            Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                Arrangement.spacedBy(Space.sm),
                Alignment.CenterVertically,
            ) {
                Logo(40.dp)
                Text("Marigold Bank", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(Space.xxl))
            Text(
                Dates.greeting(repo.now(), repo.zone),
                color = Palette.InkSoft,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(state.customerName, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(Space.xl))
            Panel {
                Text("Log in", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Space.lg))
                PrimaryButton("Log in with PIN", { enteringPin = true })
                if (onBiometric != null) {
                    Spacer(Modifier.height(Space.md))
                    PillButton("Use fingerprint or face", onBiometric, Modifier.fillMaxWidth(), Lucide.Fingerprint)
                }
            }
            Panel(color = Palette.Sky) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                    Icon(Lucide.ShieldCheck, null, tint = Palette.Navy)
                    Column {
                        Text("Stay safe", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "A real bank will never ask for your PIN or OTP by phone or message.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
        if (enteringPin) {
            PinSheet("Enter login PIN", session, repo::now, { enteringPin = false }, session::login)
        }
    }
}
