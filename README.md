<p align="center">
  <img src="docs/banner.svg" alt="An open book with a page turning over the fold in the middle" width="100%">
</p>

<p align="center">
  <a href="https://github.com/halilozel1903/compose-page-flip/actions/workflows/ci.yml"><img src="https://github.com/halilozel1903/compose-page-flip/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://jitpack.io/#halilozel1903/compose-page-flip"><img src="https://jitpack.io/v/halilozel1903/compose-page-flip.svg" alt="JitPack"></a>
  <img src="https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.5">
  <img src="https://img.shields.io/badge/minSdk-24-3DDC84?logo=android&logoColor=white" alt="minSdk 24">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.12-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT License"></a>
</p>

**compose-page-flip** turns pages the way a book does. A phone shows one page at a time. An unfolded foldable or a tablet shows two, and the page turns over the fold, with its next side already printed on the back. Pages are ordinary composables. Drag, fling, tap an edge or call the state.

```kotlin
val state = rememberPageFlipState { book.pages.size }

PageFlip(state, Modifier.fillMaxSize()) { page ->
    BookPage(book.pages[page])
}
```

## Screenshots

CI captures these from the sample app on a Pixel Fold and a phone emulator. The book, "A Small Atlas of Weather", was written and drawn for the sample. The turning pages are held still for the capture.

| Two pages on an unfolded screen | A page turning over the fold |
| :---: | :---: |
| <img src="docs/screenshots/fold-spread.png" alt="Two pages of the weather book side by side" width="400"> | <img src="docs/screenshots/fold-turning.png" alt="A page lifted off the right side and turning over the middle" width="400"> |

| One page on a phone | Turning |
| :---: | :---: |
| <img src="docs/screenshots/phone-page.png" alt="A single page of the weather book on a phone" width="220"> | <img src="docs/screenshots/phone-turning.png" alt="The page turning around its left edge, with the next page under it" width="220"> |

## Features

- **One or two pages.** `PageFlipLayout.Auto` shows two pages on an unfolded foldable and on wide windows, and one everywhere else. Unfolding keeps the reader's place.
- **The fold is the spine.** The gutter lands on the fold when the device has one.
- **Real two-sided pages.** The back of the turning page shows the page that comes next, with shading that follows the turn.
- **Drag, fling and tap.** Let go halfway and the page falls to the nearer side. Taps on the outer edges turn a page and can be switched off.
- **Right to left.** Books turn the other way in right-to-left languages.
- **Accessible.** Screen readers get page forward and page back actions.

## Installation

Add JitPack to `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Then add the dependency:

```kotlin
dependencies {
    implementation("com.github.halilozel1903.compose-page-flip:compose-page-flip:1.0.0")
}
```

It needs `compileSdk` 37.2 or newer, like the Compose version it is built with.

## Usage

**Buttons and a page number**

```kotlin
val scope = rememberCoroutineScope()

Row {
    Button(onClick = { scope.launch { state.turnBack() } }, enabled = state.canTurnBack) { Text("Back") }
    Text("${state.visiblePages.joinToString(" and ") { "${it + 1}" }} of ${state.pageCount}")
    Button(onClick = { scope.launch { state.turnForward() } }, enabled = state.canTurnForward) { Text("Next") }
}
```

**Start without a cover**

By default the first page stands alone on the right, like the cover of a book. For a magazine or a photo album that starts with a full spread:

```kotlin
PageFlip(state, coverAlone = false, gutter = 8.dp) { page -> Photo(photos[page]) }
```

**Jump to a chapter**

```kotlin
scope.launch { state.animateToPage(chapter.firstPage) }   // one turn, however far it is
```

## API

| API | What it does |
| --- | --- |
| `PageFlip(state, modifier, layout, coverAlone, gutter, turnOnTap, animationSpec) { page -> }` | The book |
| `rememberPageFlipState(initialPage) { pageCount }` | Remembers the page across rotation and process death |
| `PageFlipState` | `currentPage`, `visiblePages`, `pageCount`, `isSpread`, `isTurning`, `canTurnForward`, `canTurnBack` |
| `turnForward()`, `turnBack()`, `animateToPage(page)`, `snapToPage(page)` | Suspend until the page has landed |
| `PageFlipLayout` | `Auto`, `SinglePage` or `TwoPages` |

## Sample app

`./gradlew :sample:installDebug` installs the weather book. Rotate the device, or unfold it, to go from one page to two.

## License

MIT, see [LICENSE](LICENSE).
