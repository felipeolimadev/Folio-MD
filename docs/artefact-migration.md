# Folio — Artefact component migration

Only `experiment/artefact-foundation` consumes `com.nous:designsystem:0.1.0-artefact.4`.

- Top action capsule: native glassBar and BarGlyphButton, no legacy toolbar rendering.
- Navigation: native GlassTabs including draggable liquid selection, original Folio selection colors and accessible labels; standalone GlassCircle search, expandable glassBar using GlassMotion.shape/shapeBack, GlassTextField and BarGlyphButton.
- Filter/sort: GlassPill and GlassMenu. Reader actions: GlassCircle; reader typography: GlassSheet, GlassSlider, BarGlyphButton, GlassChip and GlassTextAction.
- Link entry: GlassSheet and GlassTextField with disabled/dismissal guard while saving.
- Delete/message/sync confirmation: GlassDialog in GlassStage portal.
- Article and continue-reading cards: GlassCard and GlassPanel; product-specific content, swipe actions, metadata, thumbnail, reading progress preserved.
- Onboarding, settings and capture actions: GlassPill, GlassLoader and GlassTextAction; settings keep GlassToggle/GlassSlider/GlassCard.
- Undo/snackbar: native glass surface and shared buttons, retaining explicit dismiss action and existing state machine.
- Static decorative badges/illustration, article Markdown, scrolling, progress indicators, Android IME, accessibility semantics and swipe-to-dismiss are platform/product composition, not legacy NOUS controls. Cross-activity share overlay uses the opaque fallback because its host cannot sample an external activity.
- The search is a horizontal in-place morph, not MorphButton's menu portal, which would cover the results and capture dismissal gestures.

Validation: compile/sign APK, then review light/dark, compact dock, drag selection, search/IME/clear/close, swipe undo, sheet dismissal, capture and sync on device.

Upper chrome, filter and sort pills use FolioCardShape (18.dp circular corner radius), the same shape as article cards. GlassPill receives shape directly; the engine, not an outer clip, renders the contour. Bottom navigation and standalone search keep their native capsule/circle.

OverlayMaterial profile, light and dark, menu/sheet/dialog wash at 82%, 24 dp blur, 18 dp radius, subtle rim, semantic selected row colors. Requires immutable experimental NOUS package 0.1.0-artefact.4. Pinned publication run 49372882914; CI verifies publication before compiling.

Transparent GlassTextField containers inside both search bars. Starter downloads now run regardless of OAuth configuration, persist successful URLs, retry failures on future entries and preserve user deletions. Existing capture/deduplication/sync pipeline retained; instrumentation regression test added but not run.

Folio shape update: article cards, continue-reading card, settings cards, upper toolbar and filter/sort buttons now share 16% short-side corner size rather than a fixed 18 dp. Menus/sheets retain their 18 dp token. Native selection lens at rest 0.40, translucent wash 35%, extra frost 20 dp. Product glass defaults: refraction 100%, readability 12%, directional highlight 25%, adaptive outline disabled, reduce-transparency fallback retained. Navigation glass tuning UI removed. Library pin 0.1.0-artefact.5.

Contour picker: native directional, ambient, plain and no-highlight profiles; saved in nous_preferences/glass_contour and propagated to GlassStyle, native preview, cards, bars and overlay materials. Fixed refraction and readability remain unchanged.

Corner scale supersedes proportional 16%: filter/sort 12 dp, grouped toolbar 16 dp, article/continue/settings cards 20 dp, menu 20 dp, sheets/dialogs 24 dp, dock capsule, search circle. Continuous Squircle enabled for stable dialog layers only; scrollable and resizing surfaces use native circular GPU shapes per library guidance. Pin 0.1.0-artefact.7. Device validation pending.

Adaptive render budget: NOUS .8, GlassPerformanceHost scoped to the main window, motion signals from library/archive/search/settings and article reader scroll, scene position throttle, idle shader warmup, persisted three-profile picker. Adaptive is default; material palette, contours, and reduced transparency retained. Frame timing is a heuristic, not measured GPU load; physical benchmark pending.

Typography .10: Outfit institutional UI; FrauncesDisplay for Folio wordmark (500), cards (600), article title (700); FrauncesText (400) editorial reading; Outfit (400) modern reading. Both Markdown renderers use the reader styles. Code remains monospace, unsupported glyphs use platform fallback. Existing fonts are reused without new assets. Physical typography/renderer validation pending.
