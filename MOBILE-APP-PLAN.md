# EazyLife Android App Pilot

## Goal

Build a dedicated native Android experience for EazyLife first. Use the working pilot to establish a repeatable GitHub Actions build and release process before adapting the app foundation for TejuBoss.

## Architecture

- Android client: Kotlin + Jetpack Compose.
- Build automation: GitHub Actions, JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3.
- Existing service layer: current EazyLife website and Firebase project remain unchanged during the pilot.
- Android application ID: `com.eazylifeng.eazylife` (Gradle namespace: `ng.eazylife.app`).
- Recovery branch: `recovery/android-app-foundation`; the original development branch is retained for reference.

## Delivery phases

1. **Foundation:** native navigation, branded home, build workflow and downloadable debug APK.
2. **Service integration:** native Firebase initialization, supported Android App Check provider, authentication and safe session handling.
3. **Commerce:** product catalogue, search, cart, order submission and order status, preserving existing Firestore rules and business logic.
4. **Learning and portfolio:** native STEM Lab/project discovery and deep links to interactive learning content.
5. **Quality:** offline/error states, accessibility, performance, device testing and security review.
6. **Release:** signed APK/AAB using GitHub Actions secrets and a controlled release workflow.

## Security requirements

- Never commit keystores, passwords, service-account JSON or private API credentials.
- Do not weaken Firestore rules or App Check enforcement to make the app work.
- Register the Android app in the existing Firebase project and configure a supported Android App Check attestation provider before direct Firestore access.
- Keep the existing web app operational throughout the pilot.
- Test all order and account flows against the current production rules before release.

## Acceptance criteria for phase 1

- GitHub Actions can compile the Android project from a clean runner.
- A debug APK is uploaded as a workflow artifact.
- The APK installs and launches on a supported Android device.
- Bottom navigation works and the service links open the correct EazyLife destinations.
- No production website or database files are modified by the mobile foundation.
