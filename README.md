# Chattingo Native Android

Chattingo is a native Android Java/XML application for ABG Studios (`com.abgstudios.chattingo`). It does not use WebView, a PWA, or website embedding.

## Current native foundation

The app includes a polished dark branded shell, adaptive XML layouts, launcher icon resources, five-step username/age/avatar/gender/match setup with eight character avatars, username-only local account creation/login, six-tab native navigation, profile and settings screens, privacy-aware discovery copy, mobile-safe empty states, four theme modes (Light, Dark, System default, and Adaptive), touch-scale button animations, screen transitions, haptic feedback, and a login avatar preview, and resilient signup/profile draft restoration. Email IDs and passwords are intentionally not used. The local username/profile session is stored on the device and Android backup is disabled.

## Local-first P2P architecture

There is no Firebase, central database, email identity, password, or cloud profile store in this design. A future P2P transport can use Nearby Connections, Wi-Fi Direct, Bluetooth, or an explicitly chosen encrypted peer protocol. Only local device storage should hold the profile and message history. The transport must be added and tested separately; the current APK does not claim that peer discovery or cross-device delivery is active.

Only currently discovered online peers should appear in People/Match. Chats should remain empty unless a local P2P friend-request event has been received; a random online peer must never be shown as a chat.

Because username-only identity has no password or recovery channel, usernames are local aliases, not globally verified identities. If cross-device recovery is later required, the product should choose a privacy-preserving key/device-pairing model rather than silently adding email or passwords.

## Build

```bash
gradle --no-daemon :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions workflow: `.github/workflows/android-apk.yml`. It uses JDK 17, Gradle 8.9, builds the debug APK, and uploads it as `Chattingo-Native-APK`.

## Profile setup

Signup is a five-step local flow: username, age, profile picture, gender, and match gender plus age range. A profile picture can be selected with the Android document picker or replaced by a built-in character icon. Every field can be edited later from the Profile tab.

## Theme modes

Settings provides Light, Dark, System default, and Adaptive. Adaptive uses the device timezone/region and switches to light from 06:00 to 17:59 and dark from 18:00 to 05:59, checking automatically while the app is open.

## Profile personalization

Profile Edit now supports a local bio and comma-separated interests. Signup uses visible vector character avatars instead of font emoji, and the selected avatar is rendered in Login and Profile.
