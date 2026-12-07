# Chattingo Native Code Audit

Audit baseline: commit `9d5115d` plus username-only/local-first changes, version `1.6.0`.

## Verified

- Native Android Java/XML project; no WebView, PWA, website URL loading, or embedded web UI.
- Package/application ID: `com.abgstudios.chattingo`.
- Minimum SDK 23, target/compile SDK 35, Java 8 source compatibility, Gradle 8.9 CI build with JDK 17.
- XML resources parse successfully.
- GitHub Actions completed successfully: assembleDebug, APK existence check, and artifact upload.
- Manifest has an exported launcher activity, INTERNET permission documented for future encrypted P2P transport only, launcher icon, and `adjustResize` keyboard behavior. No cloud database permission or cloud data store is configured.
- Mobile sizing helpers convert Java dimensions to density-independent pixels.
- Person/chat rows have explicit responsive height and weighted text layout.
- Profile and Settings screens clear bottom-tab selection; returning to the app resets Home as the active tab.
- Bottom navigation and profile action have accessibility content descriptions.
- Buttons provide touch-scale feedback and haptic feedback; tab/content changes use short fade/slide transitions.
- Gender signup advances to the match step with an explicit final-step back path; login shows the saved avatar and a new-account CTA. Signup drafts persist consistently in the app preferences, photo picker failures are guarded, edit-profile photo labels update immediately, and gender drafts survive recreation, and avatar rendering handles character, URI, and empty values safely.
- Five-step local profile setup covers username, age, visible vector avatar, gender, and match preferences; Profile Edit also stores local bio and interests; all are editable from Profile. Username-only local account creation/login is explicit; the app does not falsely report active peer discovery or cross-device messaging.
- `PeerIdentityManager` creates an ECDSA P-256 identity in Android Keystore, derives a stable public-key-hash peer ID, and exposes signing for future handshakes without exporting the private key. `LocalDataRepository` stores profile snapshots, friend requests, and messages in app-private JSON-backed preferences with no upload path.
- No hardcoded API keys, passwords, tokens, or private credentials were found.

## Remaining production blockers

- P2P transport, online peer discovery, encrypted pairing, friend-request delivery, chat delivery, conflict handling, migration from JSON snapshots to an encrypted database, and cross-device integration tests are still required for real P2P chat.
- Username-only identity is a local alias and has no password/recovery mechanism by design; it must not be presented as a globally verified identity.
- Refreshed vector icons replace text-symbol navigation icons with selected-state tinting. Runtime theme modes are wired: Light, Dark, System default, and Adaptive. Adaptive follows the device timezone with a 06:00/18:00 day-night boundary and refreshes while open.
- The current screen implementation is intentionally compact but should be split into activities/fragments, adapters, models, repositories, and services before a large production release.
- Automated UI/device tests are not yet included; manual validation on multiple Android devices remains required.

## Release rule

Do not label this debug APK as a production-ready P2P social network until encrypted peer transport, local database/privacy behavior, online/request filtering, safety controls, local data policy, and device/UI tests are supplied and verified.
