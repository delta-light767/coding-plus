# CODING PLUS — Android Python IDE

This public repository contains the Phase 1 development baseline for CODING PLUS.

## Status
This is an in-progress source snapshot, not a production-ready application and not a compiled APK. Android build and device validation are still pending.

## Current foundations
- Kotlin and Jetpack Compose IDE screen
- Embedded Python runtime integration using Chaquopy
- App-private project/file storage foundation
- AES-GCM vault and Android Keystore foundation
- Biometric authentication helper
- APK metadata/signature inspection helper
- Work Profile state diagnostics
- Editor logic: language detection, tokenization, formatting, search/replace, undo/redo
- GitHub Actions Android build workflow

## Build environment
- Android SDK 35
- JDK 17
- Gradle 8.13
- Python 3.12 for Chaquopy

Open the project root in Android Studio and sync Gradle. The CI workflow is included but has not yet been verified by a successful Android build.

## Important security notes
Python code currently executes inside the app process and is not isolated in an OS-level sandbox. Do not run untrusted scripts. The vault and biometric components are foundational modules and are not yet fully integrated into the UI. A genuine Android Work Profile requires Android Enterprise/DPC provisioning and user or administrator consent.

See `SECURITY_LIMITATIONS.md` for additional limitations.