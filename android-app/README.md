# EazyLife Android App

Native Android application for EazyLife Robotics & Electronics Solutions.

## Guest-first product principle

The app is browse-first. Customers do not need to sign in to explore the public catalogue, view projects, use public STEM resources, build a cart, place a guest order or track an order by its tracking code. Customer sign-in is optional and will only be introduced for features that genuinely need a persistent customer identity. Admin access remains separate and protected.

## Current native functionality

- Native Jetpack Compose interface and bottom navigation.
- Native Shop catalogue reads public product documents from the existing `eazylife-ng` Firestore project.
- Product search, category filters, product details and variant display.
- Guest cart persists locally across tab changes and app restarts; it clears after successful order submission.
- Existing website remains the source of truth for products, pricing, orders and inventory.
- Debug builds use the Firebase App Check debug provider.
- Release builds use Firebase App Check Play Integrity.
- GitHub Actions debug APK build and artifact publishing.

## Build locally

Requirements: JDK 17, Android SDK 35, Gradle 8.9.

```bash
cd android-app
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Firebase and App Check

- Firebase project: `eazylife-ng`
- Android application ID: `com.eazylifeng.eazylife`
- `google-services.json` belongs in `app/`.
- Register the debug App Check token emitted by the debug build in Firebase Console > App Check > Apps > this Android app.
- Configure Play Integrity for the Android app and register the SHA-256 signing certificate fingerprints before production distribution.
- Do not weaken existing Firestore rules or disable App Check enforcement.

Never commit service-account credentials or signing keys.

## Integration roadmap

1. Native guest shop, cart, checkout and tracking.
2. Optional customer account and sign-in.
3. Native project gallery, reviews and public STEM pages/tools.
4. Production Play Integrity validation and signed release.

The existing website and its Firestore schema remain the source of truth. Inventory is not deducted by the public app at checkout; the existing admin order-confirmation workflow controls inventory changes.
