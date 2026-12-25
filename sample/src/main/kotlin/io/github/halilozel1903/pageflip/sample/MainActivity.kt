package io.github.halilozel1903.pageflip.sample

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.LaunchedEffect
import io.github.halilozel1903.pageflip.rememberPageFlipState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // scripts/screenshots.sh opens a page directly and waits for the log line.
        val scene = intent.getStringExtra("scene")
        val page = intent.getIntExtra("page", 0)
        setContent {
            val state = rememberPageFlipState(page) { WeatherBook.pages.size }
            SampleApp(state)
            if (scene != null) {
                LaunchedEffect(Unit) {
                    delay(1_500)
                    if (scene.startsWith("turning")) {
                        // Holds the leaf in the air, so the screenshot always shows the same moment of the turn.
                        launch {
                            state.turnForward(
                                keyframes {
                                    durationMillis = 120_000
                                    0.3f at 500
                                    0.3f at 119_000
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
