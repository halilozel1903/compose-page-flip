package io.github.halilozel1903.pageflip.sample

import androidx.compose.ui.graphics.Color

/** A tiny picture book, written and drawn for this sample. */
object WeatherBook {
    const val TITLE = "A Small Atlas of Weather"

    val pages: List<BookPage> = buildList {
        add(BookPage.Cover)
        Weather.entries.forEach { weather ->
            add(BookPage.Picture(weather))
            add(BookPage.Text(weather))
        }
        add(BookPage.End)
    }
}

sealed interface BookPage {
    data object Cover : BookPage
    data class Picture(val weather: Weather) : BookPage
    data class Text(val weather: Weather) : BookPage
    data object End : BookPage
}

enum class Weather(val title: String, val top: Color, val bottom: Color, val lead: String, val body: String) {
    Clear(
        "Clear sky",
        Color(0xFF2F6FB3),
        Color(0xFFF7D9A8),
        "Air with nothing to hide.",
        "Sunlight carries every color, but small molecules of air scatter blue far more than red. Look away from " +
            "the sun and the light that reaches you has been bounced around the whole sky, so the sky is blue. " +
            "In the evening the light crosses much more air, the blue is gone before it arrives, and what is " +
            "left is orange.",
    ),
    Rain(
        "Rain",
        Color(0xFF33475B),
        Color(0xFF8FA9B8),
        "A cloud that got too heavy.",
        "A cloud droplet is so small that it hangs in the air. It takes about a million of them, bumping into " +
            "each other and joining, to make one raindrop. Falling drops are not shaped like tears. Small ones " +
            "are round, and big ones are flat at the bottom, like a bun.",
    ),
    Storm(
        "Thunderstorm",
        Color(0xFF1B1730),
        Color(0xFF6B4E8A),
        "The loudest way to even things out.",
        "Inside a tall cloud, ice and hail rub against each other until one part of the cloud is charged " +
            "against another, or against the ground. Lightning closes the gap. It heats the air so fast that " +
            "the air bursts outward, and that is thunder. Count three seconds for each kilometer.",
    ),
    Snow(
        "Snow",
        Color(0xFF6D8CAB),
        Color(0xFFE9F0F5),
        "Water, taking its time.",
        "When vapor freezes onto a speck of dust, the molecules lock together in a six-sided pattern. The arms " +
            "of a snowflake grow at the same pace because they meet the same air on the way down. Fresh snow is " +
            "mostly air, which is why a snowy street sounds so quiet.",
    ),
    Fog(
        "Fog",
        Color(0xFF7C8A8C),
        Color(0xFFDAD9CF),
        "A cloud you can walk through.",
        "On a clear, still night the ground cools quickly and chills the air above it. If that air is damp, the " +
            "water in it condenses into droplets right where you stand. The morning sun warms the ground again, " +
            "and the fog seems to rise. It is really disappearing from the bottom up.",
    ),
}
