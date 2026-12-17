<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/nous_launcher.png" width="112" alt="Folio app icon">
</p>

<h1 align="center">Folio by NOUS</h1>

<p align="center"><strong>Save what matters. Read on your own terms.</strong></p>

<p align="center">
  <img alt="Android 12+" src="https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-native-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack-Compose-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="Local-first" src="https://img.shields.io/badge/Architecture-local--first-555555">
</p>

<p align="center">
  <a href="https://github.com/felipeolimadev/Folio-by-NOUS/releases">Download APK</a> ·
  <a href="https://github.com/felipeolimadev/Folio-by-NOUS/actions/workflows/android-apk.yml">Builds</a> ·
  <a href="https://github.com/felipeolimadev/Design-System-NOUS">NOUS Design System</a>
</p>

---

Folio is a native Android read-it-later application and a personal library for the web. Inspired by Pocket, it turns web pages into readable, locally stored articles, with an editorial reading experience, flexible typography and optional synchronization through Google Drive.

Rather than keeping only bookmarks, Folio preserves extracted content so that your reading library remains useful even when you are offline or the original website changes. It is part of the NOUS ecosystem, sharing its visual language while keeping reading-specific behavior in the app itself.

## Features

| | |
| --- | --- |
| **Capture from anywhere** | Save URLs or plain text through Android's share sheet, or add a link manually. |
| **Clean article extraction** | Klead extracts web content into Markdown; existing articles remain readable. |
| **Local-first reading** | Read successfully captured text without a connection; original HTML snapshots support reprocessing on the device. |
| **Personal library** | Search, sort, filter by reading status, archive, restore and delete saved articles. |
| **Continue reading** | Resume unfinished articles and retain reading progress. |
| **Editorial reader** | Adjust font size, serif typography and line spacing; Compose MP renders articles with a virtualized layout. |
| **Adaptive interface** | Floating navigation, contextual reading controls, light and dark themes, and adjustable glass transparency and readability. |
| **Optional Drive sync** | Synchronize saved content, reading state, archive state and deletions across configured installations. |

Offline availability of images depends on whether they have been cached or restored locally. Some websites may not be extractable with the current HTTP-based capture pipeline.

## Getting started

1. Open [Releases](https://github.com/felipeolimadev/Folio-by-NOUS/releases) and choose an available build.
2. Download `Folio.apk` from its assets (older releases may use `app-debug.apk`).
3. Install on a device running Android 12 or later. Android may ask you to allow installation from the source you used to open the APK.
4. Share an article from your browser to Folio, or add its URL inside the app.
5. Open the saved article from your library and customize the reader to your preference.

The Folio repository and Hub Issues are public by project decision; the NOUS Project #1 planning board is private to maintainers. Do not put secrets, tokens, personal data or user content in public Issues. CI APKs are development builds, not stable releases; GitHub Releases are the distribution source. Updates must use a compatible signing certificate. Do not uninstall an existing installation merely to bypass a signature mismatch, as doing so may remove local data.

## Architecture

Folio runs article extraction and reading locally, with Room as its persistent data layer. Google Drive synchronization is optional; the current Android implementation does not require a dedicated Folio backend.

```mermaid
flowchart TD
    A[Android share sheet or manual URL] --> B[Article repository]
    B --> C[HTTP fetch and HTML snapshot]
    C --> D[Klead]
    D --> F[Markdown and metadata]
    A -->|Plain text| F
    F --> G[(Room / SQLite)]
    G --> H[Compose library and reader]
    G --> I[Persistent sync outbox]
    I <--> J[Drive sync engine / WorkManager]
    J <--> K[Google Drive app data]
```

Klead produces the primary Markdown result, which is stored and synchronized. Compose MP renders the document with a lazy layout and reusable syntax-tree caches. Previously captured Markdown remains readable.

### Technology stack

| Area | Technology |
| --- | --- |
| Android UI | Kotlin, Jetpack Compose, Material 3, NOUS Design System |
| Article extraction | Klead |
| Markdown rendering | MikePenz Multiplatform Markdown Renderer |
| Persistence | Room / SQLite and app-local files |
| Images | Coil 3 |
| Async and background work | Kotlin Coroutines, Flow, WorkManager |
| Authentication and sync | Google Identity, Google Drive API v3 |
| Build and delivery | Gradle, KSP, GitHub Actions, GitHub Packages |

### Source layout

```text
app/src/main/java/com/felipeserver/nous_readitlater/
├── MainActivity.kt          # Library, reader, navigation and settings
├── ReaderApplication.kt     # Repository and background coordination
├── ShareOverlayActivity.kt  # Android sharing entry point
├── ManualLinkSheet.kt       # Manual URL capture
├── MarkdownArticle.kt       # Markdown rendering and reader typography
├── data/                    # Room, repository, capture models, conflict policy
├── processing/              # Article extraction processors
├── sync/                    # Drive authorization, transport, worker and media
└── ui/components/           # Product-specific reader navigation and toolbar

docs/                        # Implementation notes
Reference/                   # Original product and architecture planning
tools/                       # Design System synchronization and CI tooling
gradle/                      # Dependency catalog and verified Design System pin
.github/workflows/           # Automated APK build and delivery
```

## Google Drive synchronization

Folio uses the Google Drive API's `drive.appdata` scope. Synchronization is account-scoped and event-based, with a durable local outbox, logical revisions, SHA-256 verification of transferred content, per-field conflict resolution and deletion tombstones.

The local library remains usable when synchronization is unavailable. Drive sync includes images already available locally; it does not guarantee a complete offline copy of every remote image.

To enable sync in a custom build, configure the Google Cloud OAuth consent screen and Drive API, register the Android application ID `com.felipeserver.nous_readitlater` and the signing certificate's SHA-1, and provide the OAuth web client ID through `NOUS_GOOGLE_WEB_CLIENT_ID` as an environment variable or Gradle property. No OAuth client secret belongs in the APK.

See [Drive sync configuration and validation](docs/DRIVE-SYNC.md) for details.

## Development

### Requirements

- Git and authorized access to both private repositories and the Design System Maven package.
- JDK 17 as used by CI, with the Gradle toolchain requirements satisfied.
- Android SDK API 37 and platform tools.
- Python 3.
- Android 12 (API 31) or later for running the app; target SDK 36.

### Build on the authorized build host

```bash
git clone https://github.com/felipeolimadev/Folio-by-NOUS.git
cd Folio-by-NOUS
```

Configure `NOUS_PACKAGES_USER` and `NOUS_PACKAGES_TOKEN` securely in the build environment, or use the authorized host's global Gradle properties `gpr.user` and `gpr.key`. The token must allow access to the private upstream repository, its publication workflows and Maven packages. Never commit credentials.

The [NOUS Design System](https://github.com/felipeolimadev/Design-System-NOUS) is the canonical source for shared UI. Folio consumes the exact published artifact `com.nous:designsystem`, pinned in [nous-design-system.lock.json](gradle/nous-design-system.lock.json).

Before every APK build:

```bash
python3 tools/verify_artefact_package.py --verify-pinned
```

Review and commit any lock-file update before the build. On the designated build host, run:

```bash
bash ./gradlew --no-daemon --build-cache --no-configuration-cache \
  :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

The project intentionally rejects stale dependency pins, missing authorization and local substitutes for the shared Design System. Follow [AGENTS.md](AGENTS.md) for the repository's authorized build-host, signing and contribution policies.

### Continuous integration

All Folio development is on main. Pushes and internal PRs run [Fast feedback](.github/workflows/fast-feedback.yml). The [Android APK workflow](.github/workflows/android-apk.yml) is manually dispatched and chains JVM validation, full tests when necessary, lint, signed APK and publication to the official [main release](https://github.com/felipeolimadev/Folio-by-NOUS/releases/tag/main), including Folio.apk and update.json. Use gh workflow run android-apk.yml --ref main -f profile=validated -f scope=full. Private package and signing credentials are provided by the approved Bitwarden CI configuration; never commit secrets. The Design System pin changes only in an explicitly authorized task. Historical Artefact releases remain available.

See the [Folio product backlog](https://github.com/users/felipeolimadev/projects/1/views/7) (maintainers), the [implementation and validation evidence](TODO.md), and the [visual roadmap](https://chatgpt.com/space/page_9191a950ffc08191bb9367b1445b3f25).

## Project direction

Folio is under active development. The authoritative product priorities and accepted proposals are tracked in the private NOUS Project #1 Folio view; this README describes current capabilities and does not create a separate roadmap.

## Documentation

- [Agent and development guidelines](AGENTS.md)
- [Drive synchronization](docs/DRIVE-SYNC.md)
- [Glass UI migration notes](docs/HAZE-MIGRATION.md)
- [Original product planning and architecture](Reference/)
- [Implementation and validation evidence](TODO.md)
- [Folio product backlog — NOUS Project #1, view 7](https://github.com/users/felipeolimadev/projects/1/views/7) (maintainers)

Historical planning documents in `Reference/` describe earlier proposals and may differ from the implementation. The source code, current build configuration and published artifacts take precedence.

## License and access

No new license is granted for Folio by the third-party notices below.

### Open-source credits / Licenças e créditos

| Componente | Autores / créditos | Licença |
|---|---|---|
| [NOUS Design System / Backdrop](https://github.com/felipeolimadev/Design-System-NOUS) | NOUS; upstream credits below | Ver licenças dos componentes |
| [Klead 1.0.2](https://github.com/prof18/klead) | Marco Gomiero (prof18) e colaboradores; inspiração Defuddle (kepano) | Apache-2.0 |
| [Compose MP Markdown 0.45.0](https://github.com/mikepenz/multiplatform-markdown-renderer) | Mike Penz e colaboradores; partes de Erik Hellman (MarkdownComposer) | Apache-2.0; MIT (partes) |
| [JetBrains Markdown 0.7.9](https://github.com/JetBrains/markdown) | JetBrains e colaboradores | Apache-2.0 |
| [Ksoup 0.2.6](https://github.com/fleeksoft/ksoup) | FLEEK SOFT; baseado no jsoup de Jonathan Hedley | MIT |
| [Fleeksoft IO / Charset](https://github.com/fleeksoft) | FLEEK SOFT e colaboradores (dependências de Ksoup) | Apache-2.0 |
| [Stately concurrency](https://github.com/touchlab/Stately) | Touchlab e colaboradores (dependência de Ksoup) | Apache-2.0 |
| [Coil 3.6.0](https://github.com/coil-kt/coil) | Coil contributors | Apache-2.0 |
| [OkHttp 4.12.0](https://github.com/square/okhttp) | Square / OkHttp contributors | Apache-2.0 |
| [Okio](https://github.com/square/okio) | Square / Okio contributors (transitiva de OkHttp e Coil) | Apache-2.0 |
| [Room 2.8.5](https://developer.android.com/jetpack/androidx/releases/room) | Android Open Source Project | Apache-2.0 |
| [WorkManager 2.11.1](https://developer.android.com/jetpack/androidx/releases/work) | Android Open Source Project | Apache-2.0 |
| [AndroidX Lifecycle / Credentials](https://github.com/androidx/androidx) | Android Open Source Project; integração Credentials Play Services | Apache-2.0 |
| [kotlinx.collections.immutable](https://github.com/Kotlin/kotlinx.collections.immutable) | JetBrains e colaboradores | Apache-2.0 |
| [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | JetBrains e colaboradores | Apache-2.0 |
| [kotlinx.atomicfu](https://github.com/Kotlin/kotlinx-atomicfu) | JetBrains e colaboradores | Apache-2.0 |
| [Google Identity (googleid 1.1.1)](https://developer.android.com/studio/terms) | Google LLC | Android SDK License (não OSS) |
| [Google Play services Auth 21.5.1](https://developer.android.com/studio/terms) | Google LLC | Android SDK License (não OSS) |
| [Google Drive API](https://developers.google.com/workspace/drive/api/terms) | Google LLC; serviço remoto | Termos do serviço, não biblioteca OSS |

The [NOUS attribution section and full notices](THIRD_PARTY.md) include the shared UI, AndroidLiquidGlass, icons, fonts, SDK-specific notices and development tools. In the app: **Ajustes → Sobre → Licenças e créditos**. License texts are accessible offline.

---

<p align="center"><strong>Folio · Part of the NOUS ecosystem</strong><br>Designed around the content, built around the reader.</p>
