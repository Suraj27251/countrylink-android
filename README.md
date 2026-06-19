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
