# EazyLife Android App

A native Android application foundation for EazyLife Robotics & Electronics Solutions.

## Current pilot scope

- Native Jetpack Compose interface and bottom navigation.
- EazyLife-branded home screen.
- Shop, STEM Lab and Projects entry points.
- External hand-off to existing EazyLife web services while native service integrations are developed.
- GitHub Actions debug APK build and artifact publishing.

## Build locally

Requirements: JDK 17, Android SDK 35, Gradle 8.9.

```bash
cd android-app
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Important integration status

This first foundation does not yet implement Firebase Authentication, Firestore access, Firebase App Check, cart/order submission, push notifications or offline product caching. Those integrations must be implemented and tested before replacing the website workflows. Do not add Firebase service-account credentials or signing keys to the repository.

The current EazyLife website remains the source of truth for products, orders, projects and STEM content.
