# Material Expressive

Independent edition of [Folio by NOUS](https://github.com/felipeolimadev/Folio-by-NOUS), based on `b222a49`.
Uses Google's Jetpack Compose Material 3 Expressive with system dynamic colors, stock components, official motion and an app-owned Compose Markdown renderer over JetBrains Markdown AST. The upstream app and its data are not modified.

Android package: `com.felipeolimadev.folio.materialexpressive`. Installs alongside Folio.
Article capture, library, archives, notes, highlights, offline content, speech and backup/sync are retained in the source; validation status is reported by Actions.
The new package/signing identity needs its own Google OAuth registration to enable sign-in; configure the `MATERIAL_GOOGLE_WEB_CLIENT_ID` repository variable if Drive sign-in is required.
The NOUS Design System, Artefact, Haze, Backdrop and third-party Markdown UI renderer are not runtime dependencies; all UI surfaces are composed from official Material 3 Expressive primitives and app-owned Compose layouts.
Historical attribution: see THIRD_PARTY.md. Non-UI dependencies include Klead (extraction), JetBrains Markdown (syntax), Coil (image loading), AndroidSVG (decode), Room and network/sync libraries.


## Build and distribution

Run the `Material Expressive Android` workflow with `workflow_dispatch`. CI validates OAuth configuration and offline license credits, runs JVM/Robolectric tests and previews plus an Android ICU regression on an API 35 emulator in parallel, lints the release variant, builds a signed release APK, verifies its signature and applicationId, and publishes after core validation; the additional emulator regression runs in parallel and does not block a verified release APK. The release includes the APK, signing fingerprints, an HTML preview-gallery ZIP, and SHA-256 manifest. The `material-validation` Actions artifact also includes the gallery and test reports. Configure `MATERIAL_SIGNING_B64` and `MATERIAL_SIGNING_PASSWORD` repository secrets; Drive sign-in additionally needs the `MATERIAL_GOOGLE_WEB_CLIENT_ID` repository variable. See [MATERIAL-SIGNING.md](docs/MATERIAL-SIGNING.md) and [DRIVE-SYNC.md](docs/DRIVE-SYNC.md).
