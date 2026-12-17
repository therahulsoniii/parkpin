# ParkPin

ParkPin helps you find your vehicle again on a campus. Save the lot and pole label when you park, attach a photo for context, then open **Find** to see the saved spot. End the parking session when you leave.

## Inside the Android app

- **Kotlin and Jetpack Compose** power the parking, map and account screens.
- **Room** stores parking data locally. The repository handles changes to the active spot.
- **Firebase** supports sign-in and cloud account data. The project includes [Firestore rules](firestore.rules) and [rules tests](firestore.test.js).

## Build a debug APK

Use JDK 17, Gradle 9.3.1 and Android SDK 36.1. Register the application ID from [the app module](app/build.gradle.kts) in your Firebase project and place its configuration in `app/google-services.json`. Configure the sign-in providers you plan to test.

From the repository root, run these commands with Gradle installed on your path.

```sh
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

The debug APK is written under `app/build/outputs/apk/debug/`. [ParkingTest](app/src/test/java/com/example/ParkingTest.kt) covers pole labels, parking sessions and verification code state.

For GitHub Actions, set the `GOOGLE_SERVICES_JSON` repository secret and manually run [Build Android APK](.github/workflows/android-apk.yml).
