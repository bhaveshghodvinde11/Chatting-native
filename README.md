# Chattingo Native Android

Chattingo is a native Android Java/XML application for ABG Studios (`com.abgstudios.chattingo`). It does not use WebView, a PWA, or website embedding.

## Current native foundation

The app includes a polished dark branded shell, adaptive XML layouts, launcher logo vector, welcome/login/signup validation, persistent local demo entry, six-tab native navigation, profile and settings screens, privacy-aware discovery copy, empty/loading-safe states, and explicit offline/backend notices. No screen falsely reports live authentication, messaging, likes, matches, or notifications as complete.

## Backend required before production

Connect Firebase Authentication, Firestore/Storage/FCM, or a secure REST/WebSocket backend. The client must receive real credentials/configuration and server-side security rules before enabling account creation, session validation, message delivery/read receipts, media upload, notifications, likes, matching, or account deletion. Never place private keys in the APK.

## Build

```bash
gradle --no-daemon :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions workflow: `.github/workflows/android-apk.yml`. It uses JDK 17, Gradle 8.9, builds the debug APK, and uploads it as `Chattingo-Native-APK`.
