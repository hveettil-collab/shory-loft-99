package app.marigold.demo.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import app.marigold.demo.ui.components.Logo
import app.marigold.demo.ui.theme.Palette
import app.marigold.demo.ui.theme.Space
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
