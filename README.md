# ShelfBridge

An Android app built with **Kotlin** and **Jetpack Compose** that bridges the gap between *how library patrons naturally remember or describe books* and *how public library catalogs index their shelves*.

## Credits & Origin
* **Concept, Product Design & Architecture:** Created by a retired software engineer to demonstrate to his local public library's IT team how patrons can discover books from broad concepts or half-remembered titles.
* **Implementation:** **100% of the Kotlin and Jetpack Compose source code was written by AI.**
* **Testing & Refinement:** Built and debugged through an iterative, hands-on collaboration between the human creator and AI—solving real-world Android emulator quirks, BiblioCommons referrer rules, and mobile browser UX hurdles together.

---

## The Problem It Solves
Traditional library search engines excel when a patron already knows an **exact title, author, or ISBN**, but struggle with fuzzy, real-world discovery:
1. **Conceptual & Partial-Title Discovery:** If a reader wants a book on *"ancient, forgotten crafts"* or only remembers half a title like *"Huge number"*, standard keyword search often returns unrelated full-text hits.
2. **Non-Destructive Iterative Checking:** When checking whether a local library owns several candidate books, opening results in the same view forces the user to lose their candidate list and start over whenever the first title isn't on the shelf.

---

## How ShelfBridge Works
1. **Enter a Concept or Partial Title:** Type a broad topic or half-remembered title into the search bar.
2. **Consult AI with One Tap:** Tap **Google AI** or **Duck.ai** (or **Copy** for browsers like Firefox or Comet) to launch an AI session pre-loaded with a focused book-discovery prompt—with no API keys required inside the app.
3. **Paste & Parse Candidates:** Copy the AI's book suggestions, tap **`✕`** in the browser overlay to return to ShelfBridge, and tap **Paste**. ShelfBridge automatically extracts book titles and ISBNs into clean, clickable cards.
4. **Check Local Library Availability:**
    * Pick a destination from **Destination Library** (**Redwood City Public Library**, **San Mateo County Libraries**, **San Francisco Public Library**, **Open Library**, **Project Gutenberg**, **Internet Archive**, or add any **Custom Library** via the built-in AI URL finder).
    * Tap any book card to open that library's catalog in a **Chrome Custom Tab** overlay.
    * Checked titles display a checkmark (`✓`). If the library doesn't carry the first book, tap **`✕`** in the top-left corner to return immediately to your list and try the next candidate—or dismiss cards individually (`✕`) or with **Clear All**.

---

## Tech Stack & Project Structure
* **Language & UI:** Kotlin & Jetpack Compose (`Material 3`)
* **Browser Integration:** AndroidX `CustomTabsIntent` (runs in the browser's separate process for stability and instant `✕` return navigation)
* **Modular Architecture:**
    * `Models.kt` — Data structures (`LibraryTarget`, `AiTarget`, `BookItem`) and built-in library targets
    * `LibraryStorage.kt` — `SharedPreferences` persistence for user-added custom libraries
    * `BookSearchRepository.kt` — Open Library JSON search fallback via `HttpURLConnection` and Coroutines
    * `ClipboardHelper.kt` — Clipboard prompt formatting and AI response parser
    * `DiscoveryController.kt` — UI state management and browser/AI intent coordination
    * `DiscoveryScreen.kt` & `MainActivity.kt` — Declarative Material 3 Compose interface

---

## Setup & Build Instructions
1. Open the project in **Android Studio** (Ladybug or newer recommended).
2. Ensure `app/build.gradle.kts` sets `minSdk = 24` (or higher) and includes the AndroidX Browser dependency:
   ```kotlin
   implementation("androidx.browser:browser:1.8.0")
