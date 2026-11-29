# CODING PLUS — Phase 1 reconstruction

This repository is a reconstructed Android Studio starter project for the Phase 1 Python IDE. It is not the missing original ZIP, and the five earlier Kotlin files were not available for direct inspection.

## Current scope
- Kotlin + Jetpack Compose dark IDE entry screen
- Embedded Python 3.12 runtime via Chaquopy
- Basic Python source execution with stdout/stderr capture
- Internal project workspace with project creation, file listing, open/save, path traversal protection\n- AES-256-GCM vault encryption foundation backed by Android Keystore\n- Pure Kotlin language detection, lexical tokenization, editor operations, formatting helpers, search/replace, and undo/redo history
- Unit tests for core editor logic
- GitHub Actions debug build workflow

## Build
Requirements: Android Studio with Android SDK 35, JDK 17, Gradle 8.13, and Python 3.12 available to Chaquopy during build.

Open this folder in Android Studio and sync Gradle, or run:
```bash
gradle testDebugUnitTest
gradle assembleDebug
```
Expected APK: `app/build/outputs/apk/debug/app-debug.apk`

## Important limitations
- This is still an incremental development build, not the completed application. It does not yet implement project/file explorer persistence, multi-file tabs, document import/export, vault, biometric authentication, APK installation, or Android Work Profile provisioning.
- Python `exec` runs inside the app process. It is **not** an operating-system sandbox. Untrusted code can access capabilities exposed to the process; do not run code you do not trust.
- No hard execution timeout or safe force-cancellation is implemented. Interrupting a coroutine does not safely terminate arbitrary Python execution in-process.
- The Python editor currently uses a plain Compose text field; token ranges are provided by the logic layer but are not yet rendered as colored spans or line-number gutter.
- The formatter is deliberately conservative and is not a replacement for Black or a complete Python parser.
- Chaquopy's embedded interpreter and Android dependencies require network access on the first Gradle build unless already cached.

## Security roadmap
Vault encryption must be a separate feature using authenticated encryption and Android Keystore; Work Profile storage is managed by Android and is not the same thing as the app vault. Profile provisioning requires device/management support and user-visible Android flows.

## Newly added foundations
- `ProjectRepository` stores projects under app-private internal storage, validates names and prevents relative-path traversal. This is not yet a full external import/export workflow.
- `VaultCrypto` encrypts/decrypts streams with AES-256-GCM and a non-exportable Android Keystore AES-256 key. The UI, biometric gate, encrypted metadata index, restore, and end-to-end corruption/recovery tests are not yet complete. Do not treat the vault as ready for sensitive use.

- Android system-authentication helper using AndroidX BiometricPrompt with strong biometric or device-credential policy (requires a FragmentActivity caller; not yet wired into the UI).
- Work Profile status diagnostics that report actual managed-profile/profile-owner state and explicitly refuse to simulate provisioning.
- APK metadata and signing-certificate SHA-256 inspection from a local APK file (installation flow not yet wired).

## Verified build-tool compatibility choice
The project pins Android Gradle Plugin 8.11.1 with Kotlin Gradle Plugin 2.2.21 and Gradle 8.13. Kotlin's compatibility table lists AGP 8.11.1 as the maximum fully supported AGP for Kotlin 2.2.21; Chaquopy 17.2 supports AGP 7.3–9.5 and Python 3.12. See the cited upstream references in the project change notes. The workflow installs Python 3.12 and Gradle 8.13 explicitly.
