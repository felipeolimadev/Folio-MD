# Folio — Artefact component migration

Only `experiment/artefact-foundation` consumes `com.nous:designsystem:0.1.0-artefact.3`.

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

Pending next build: OverlayMaterial profile, light and dark, menu/sheet/dialog wash at 82%, 24 dp blur, 18 dp radius, subtle rim, semantic selected row colors. Requires immutable experimental NOUS package 0.1.0-artefact.4 (not yet published). Update lock with verified publication run before compiling. Owner requested no compilation until remaining feedback is collected.

Pending: transparent GlassTextField containers inside both search bars. Starter downloads now run regardless of OAuth configuration, persist successful URLs, retry failures on future entries and preserve user deletions. Existing capture/deduplication/sync pipeline retained; instrumentation regression test added but not run.
