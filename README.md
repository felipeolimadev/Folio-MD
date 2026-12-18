# Material Expressive

Independent edition of [Folio by NOUS](https://github.com/felipeolimadev/Folio-by-NOUS), based on `b222a49`.
Uses Google's Jetpack Compose Material 3 Expressive with system dynamic colors, stock components, official motion and a native Compose Markdown renderer. The upstream app and its data are not modified.

Android package: `com.felipeolimadev.folio.materialexpressive`. Installs alongside Folio.
Article capture, library, archives, notes, highlights, offline content, speech and backup/sync are retained in the source; validation status is reported by Actions.
The new package/signing identity needs its own Google OAuth registration to enable sign-in; configure the web client ID in the repository variable if required.
NOUS optical controls/diagnostics are intentionally removed; all UI surfaces are Material.
Historical attribution: see THIRD_PARTY.md. Non-UI dependencies include Klead (extraction), JetBrains Markdown (syntax), Coil (image loading), AndroidSVG (decode), Room and network/sync libraries.
