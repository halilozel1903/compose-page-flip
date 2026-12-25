package io.github.halilozel1903.pageflip.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.halilozel1903.pageflip.PageFlip
import io.github.halilozel1903.pageflip.PageFlipState
import kotlinx.coroutines.launch

private val Paper = Color(0xFFFBF7EE)
private val Ink = Color(0xFF2B2925)
private val Desk = Color(0xFF23302F)

@Composable
fun SampleApp(state: PageFlipState) {
    val scope = rememberCoroutineScope()
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFFF7D9A8))) {
        Column(Modifier.fillMaxSize().background(Desk).safeDrawingPadding()) {
            PageFlip(state, Modifier.fillMaxWidth().weight(1f)) { page ->
                when (val content = WeatherBook.pages[page]) {
                    BookPage.Cover -> Cover()
                    BookPage.End -> End()
                    is BookPage.Picture -> WeatherPicture(content.weather, Modifier.fillMaxSize())
                    is BookPage.Text -> Article(content.weather, page)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { scope.launch { state.animateToPage(0) } }) { Text("Cover") }
                Text(
                    state.visiblePages.joinToString("\u2013") { "${it + 1}" } + " of ${state.pageCount}",
                    color = Paper.copy(alpha = 0.8f),
                )
                TextButton(onClick = { scope.launch { state.animateToPage(state.pageCount - 1) } }) { Text("End") }
            }
        }
    }
}

@Composable
private fun Cover() {
    Box(Modifier.fillMaxSize()) {
        WeatherPicture(Weather.Clear, Modifier.fillMaxSize())
        Text(
            WeatherBook.TITLE,
            Modifier.align(Alignment.TopStart).padding(horizontal = 32.dp, vertical = 48.dp),
            color = Paper,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 44.sp,
            lineHeight = 50.sp,
        )
    }
}

@Composable
private fun Article(weather: Weather, page: Int) {
    Column(Modifier.fillMaxSize().background(Paper)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 36.dp, end = 32.dp, top = 48.dp),
        ) {
            Text(
                weather.title,
                color = Ink,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                lineHeight = 40.sp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                weather.lead,
                color = weather.top,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 20.sp,
                lineHeight = 28.sp,
            )
            Spacer(Modifier.height(24.dp))
            Text(weather.body, color = Ink, fontFamily = FontFamily.Serif, fontSize = 18.sp, lineHeight = 30.sp)
        }
        Text(
            "${page + 1}",
            Modifier.align(Alignment.CenterHorizontally).padding(20.dp),
            color = Ink.copy(alpha = 0.6f),
            fontFamily = FontFamily.Serif,
        )
    }
}

@Composable
private fun End() {
    Box(Modifier.fillMaxSize().background(Paper), contentAlignment = Alignment.Center) {
        Text("The end", color = Ink, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 28.sp)
    }
}
