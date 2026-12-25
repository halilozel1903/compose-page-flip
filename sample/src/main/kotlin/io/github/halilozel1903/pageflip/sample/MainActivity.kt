package io.github.halilozel1903.pageflip.sample

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.MotionDurationScale
import io.github.halilozel1903.pageflip.rememberPageFlipState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The desk behind the book is dark, so the status bar icons are light.
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        // scripts/screenshots.sh opens a page directly and waits for the log line.
        val scene = intent.getStringExtra("scene")
        val page = intent.getIntExtra("page", 0)
        val held = intent.getFloatExtra("held", 0.3f)
        setContent {
            val state = rememberPageFlipState(page) { WeatherBook.pages.size }
            SampleApp(state)
            if (scene != null) {
                LaunchedEffect(Unit) {
                    delay(1_500)
                    if (scene.startsWith("turning")) {
                        // Holds the leaf in the air, so the screenshot always shows the same moment of the turn.
                        // The emulator runs with animations off, which would finish the turn at once.
                        launch(FullSpeed) {
                            state.turnForward(
                                keyframes {
                                    durationMillis = 120_000
                                    held at 500
                                    held at 119_000
                                },
                            )
                        }
                        delay(1_500)
                    }
                    Log.i("SampleScene", "SCENE_READY $scene")
                }
            }
        }
    }
}

/** Runs animations at normal speed, whatever the system's animator duration scale is. */
private object FullSpeed : MotionDurationScale {
    override val scaleFactor = 1f
}
