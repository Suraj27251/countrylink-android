# CountryLink Android

Production-grade Android client foundation for the existing CountryLink Management System backend.

## Phase 12 Scope

This repository contains only the Android application foundation. The deployed backend remains the source of truth for authentication, messaging, sync, media, realtime, and notification behavior.

## Stack

- Kotlin
- Jetpack Compose
- MVVM + Clean Architecture folders
- Hilt dependency injection
- Retrofit + OkHttp + Kotlinx Serialization
- Room
- DataStore
- WorkManager
- Socket.IO client
- Firebase Cloud Messaging
- Coil
- Timber
- JUnit + MockK

## Build Variants

The app defines an `environment` flavor dimension with `development` and `production` flavors, plus `debug` and `release` build types. API and Socket.IO base URLs are provided through `BuildConfig` fields and should be replaced with the production backend host values before release.


## APK build

Build the production-connected debug APK (debug-signed and installable for internal testing):

```bash
chmod +x gradlew
./gradlew testProductionDebugUnitTest
./gradlew assembleProductionDebug
```

The APK is written to `app/build/outputs/apk/production/debug/`.

A signed release APK requires a persistent keystore. Supply these values through Gradle properties or environment variables; never commit the keystore or passwords:

- `COUNTRYLINK_RELEASE_STORE_FILE`
- `COUNTRYLINK_RELEASE_STORE_PASSWORD`
- `COUNTRYLINK_RELEASE_KEY_ALIAS`
- `COUNTRYLINK_RELEASE_KEY_PASSWORD`

Firebase push delivery requires the Firebase project configuration file `app/google-services.json`. It is intentionally not committed because it must belong to the CountryLink Firebase project. Without it, the app can still build for internal testing, but FCM registration and push delivery are not configured.

The Android app currently does not call the backend notifications placeholder endpoints. Do not treat those endpoints as a working in-app notification centre. Core chat, realtime and media testing can proceed independently.
