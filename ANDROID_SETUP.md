# SISO TV Android app

This repository now contains an initial native Kotlin + Jetpack Compose Android application under `android/`.

## Build APK without installing Android Studio locally

1. Open the repository on GitHub.
2. Select **Actions**.
3. Select **Build SISO TV Android APK**.
4. Choose **Run workflow**.
5. When the run finishes, open it and download the `siso-tv-debug-apk` artifact.

The workflow builds a debug APK. It is for testing, not a signed Play Store release.

## Firebase Android setup still required

The Firebase web configuration in the root of this repository is not an Android configuration.

1. Open Firebase Console for project `myotap-34f6e`.
2. Add an Android app with package name `com.sisotv.app`.
3. Download the generated `google-services.json`.
4. Add it to `android/app/google-services.json` in this repository.

Until this file is added and the Android Firebase Gradle plugin is configured, Firebase authentication and Firestore in the Android app are not fully connected. Do not put service-account keys or private credentials in the repository.

## Current status

The native app foundation and automated debug build workflow are in place. Login UI and initial series listing are scaffolding. Google sign-in, episode management, playback, continue-watching, favorites sync, admin controls, subscriptions, and production security remain to be implemented and tested.
