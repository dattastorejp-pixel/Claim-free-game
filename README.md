<div align="center">

# Free Games

**Track, sync, and claim every free game drop across PC, Android, and iOS — wrapped in a glowing Neon Pastel interface.**

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024)-C9A0FF?style=for-the-badge&logo=android&logoColor=27233D)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-FF9EEA?style=for-the-badge&logo=kotlin&logoColor=27233D)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-A5F3FF?style=for-the-badge&logo=jetpackcompose&logoColor=27233D)](https://developer.android.com/compose)
[![CI Build](https://img.shields.io/badge/GitHub%20Actions-APK%20Build-B5FFB8?style=for-the-badge&logo=githubactions&logoColor=27233D)](.github/workflows/build-apk.yml)

<br />

`Epic Games` • `Steam` • `GOG` • `itch.io` • `Android` • `iOS` • `Top-Rated Steam Demos`

</div>

---

## Highlights

- **Multi-Source Giveaway Radar** — Aggregates live 100%-off game drops from:
  - **Epic Games Store** official promotions API
  - **GamerPower** across PC, itch.io, Android, and iOS
  - **CheapShark** 100%-off deals enriched with Steam ratings
  - **r/FreeGameFindings** community feed with automatic **Bluesky RSS** mirror fallback
- **Strictly Top-Rated Steam Demos** — Flip to **Interesting Demo** to browse playable Steam demos filtered strictly to **review scores > 80%**.
- **Triple Tactile Slider Controls** — Stacked directly on Discover with smooth neon glow feedback:
  - `Light` | `Neon Pastel` | `Dark`
  - `PC` | `Android` | `iOS`
  - `Giveaway` | `Interesting Demo`
- **Library Auto-Sync** — Automatically flags games you already own without inflating your giveaway savings total:
  - **Steam** — Official Web API (`IPlayerService/GetOwnedGames/v1`) or public community XML fallback (no API key needed)
  - **itch.io** — Paginated owned-keys API with Bearer header protection (`followRedirects(false)`)
  - **Epic Games & GOG** — One-tap read-only **Sync Owned Games** scan directly inside the built-in claim browser
  - **CSV / JSON Import** — Zero-permission system file picker (5 MB cap) for Playnite, GOG Galaxy, or custom lists
- **Smart Ending-Soon Alerts** — High-priority `24h` and `6h` reminders with deep-link tap navigation, plus one-tap Calendar reminder and Share intents.
- **Privacy & Security First** — HTTPS-only networking and WebView, strict SSL error cancellation, local-only Room + DataStore storage, masked API keys, and `allowBackup="false"`.

---

## Neon Pastel ("Neon Night") Palette

Designed for a dreamy cyber-pop glow that stays easy on the eyes:

| Swatch | Name | Hex | Role |
| :---: | :--- | :--- | :--- |
| ![#27233D](https://img.shields.io/badge/-%20-27233D?style=flat-square) | **Midnight Violet** | `#27233D` | App background & canvas |
| ![#F8F4FF](https://img.shields.io/badge/-%20-F8F4FF?style=flat-square) | **Soft White** | `#F8F4FF` | Primary text & high contrast labels |
| ![#E8DFFF](https://img.shields.io/badge/-%20-E8DFFF?style=flat-square) | **Pastel Lilac** | `#E8DFFF` | Secondary text & subtle borders |
| ![#FF9EEA](https://img.shields.io/badge/-%20-FF9EEA?style=flat-square) | **Bubblegum Pink** | `#FF9EEA` | Primary glowing accent |
| ![#C9A0FF](https://img.shields.io/badge/-%20-C9A0FF?style=flat-square) | **Electric Lavender** | `#C9A0FF` | Active pills, highlights & halos |
| ![#A5F3FF](https://img.shields.io/badge/-%20-A5F3FF?style=flat-square) | **Neon Aqua** | `#A5F3FF` | Info chips, links & ambient glow |
| ![#B5FFB8](https://img.shields.io/badge/-%20-B5FFB8?style=flat-square) | **Mint Glow** | `#B5FFB8` | Claimed badges & high review scores |
| ![#FFF29B](https://img.shields.io/badge/-%20-FFF29B?style=flat-square) | **Lemon Pop** | `#FFF29B` | Warnings & fallback feed notices |
| ![#FFBFA3](https://img.shields.io/badge/-%20-FFBFA3?style=flat-square) | **Peach Neon** | `#FFBFA3` | Ending-soon countdown accents |

---

## Project Architecture

```text
app/src/main/java/com/example/
├── background/                 # Periodic sync & ending-soon notifications
├── data/
│   ├── local/                  # Room database (GameDao) & DataStore (SettingsStore)
│   ├── remote/
│   │   ├── EpicGamesParser.kt
│   │   ├── GamerPowerParser.kt
│   │   ├── CheapSharkParser.kt
│   │   ├── FreeGameFindingsParser.kt
│   │   ├── SteamDemosParser.kt # Review score > 80% filter
│   │   ├── LibrarySyncService.kt
│   │   └── StoreApiClient.kt   # HTTPS-only OkHttp client
│   └── repository/
│       └── GamesRepository.kt
├── model/                      # Domain models, enums & filter states
└── ui/
    ├── components/
    │   ├── NeonGlow.kt         # Layered neon halos & ambient radial orbs
    │   ├── ThemeModeSliderPill.kt
    │   ├── PlatformSliderPill.kt
    │   ├── ContentModeSliderPill.kt
    │   ├── LibrarySyncCard.kt
    │   ├── GameCard.kt
    │   ├── SmartFiltersSheet.kt
    │   └── CommonComponents.kt
    ├── screens/                # Discover, Upcoming, History, Settings, Claim Browser
    ├── theme/                  # Material 3 Light, Neon Pastel & Dark themes
    └── viewmodel/              # MainViewModel & reactive StateFlow UI state
```

---

## Get the APK

### Option 1 — Build automatically with GitHub Actions (No computer needed)

This repository includes [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml), which builds a fresh APK on every push to `main`/`master` or whenever you trigger it manually:

1. Open the **Actions** tab in your GitHub repository.
2. Select **Build Debug APK** (tap **Run workflow** if you want to trigger it manually).
3. Once it finishes with a green checkmark, scroll to **Artifacts** and download **`free-games-debug-apk`**.
4. Unzip it on your Android phone and install `app-debug.apk`.

### Option 2 — Build locally with Gradle

**Requirements:** JDK 21, Android SDK Platform 37.0 (`minSdk 24`).

```bash
# Build the debug APK
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Run unit tests (parsers, Steam > 80% demo filter, library sync)
./gradlew :app:testDebugUnitTest --tests "com.example.StoreParsersTest"
```

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language | Kotlin `2.4.21` |
| UI Framework | Jetpack Compose • Material 3 (`2026.06.01` BOM) |
| State & Async | ViewModel • StateFlow • Kotlin Coroutines |
| Local Persistence | Room `2.7.0` • DataStore Preferences `1.1.7` |
| Networking | OkHttp `4.10.0` • Retrofit `2.12.0` • Moshi `1.15.2` |
| Images | Coil Compose `2.7.0` |
| Build | Gradle `9.3.1` • AGP `9.1.1` • KSP `2.3.14` |
| Testing | JUnit 4 • Coroutines Test • Robolectric `4.16.1` |

---

## Privacy Note

All optional API keys (Steam Web API, itch.io), browser login sessions, claim history, and synced game lists remain **strictly on your device**. Requests carrying Bearer tokens never follow HTTP redirects, and `allowBackup="false"` keeps local credentials out of cloud backups.

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose, and a soft neon glow.</sub>
</div>
