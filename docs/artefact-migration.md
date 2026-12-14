# Folio — Artefact component migration

Only `experiment/artefact-foundation` consumes `com.nous:designsystem:0.1.0-artefact.2`.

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
