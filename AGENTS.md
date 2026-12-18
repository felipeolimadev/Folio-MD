# Material Expressive — independent Folio edition

Upstream: felipeolimadev/Folio-by-NOUS, baseline b222a498c0400b359de5742577b0a4f141d586e8.
Do not modify upstream. Work only on main unless Felipe explicitly authorizes another branch.
UI: Google Jetpack Compose Material 3 Expressive only. No NOUS, Artefact, Haze, backdrop, custom theme library or third-party component renderer.
Keep business/data logic, accessibility, reader anchors and offline storage. Use AndroidX APIs and non-UI libraries for networking, parsing, images and persistence.
Use separate Android package com.felipeolimadev.folio.materialexpressive. Never overwrite the original app, its releases, credentials or its data.
Compile, run unit tests and record/inspect light and dark Material previews; use Android CI for lint and APK. Do not claim unverified results. Publish only after validated build. Never commit secrets.
