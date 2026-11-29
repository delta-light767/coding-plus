# CODING PLUS - Phase 2

## Security Center (initial implementation)

Phase 2 adds a Security Center reachable from the Python IDE. The Security Center uses Android's system authentication prompt (strong biometric or device credential) before showing the local vault interface.

### Included
- Biometric/device-credential availability checks through AndroidX Biometric.
- Android system authentication prompt; Android controls retries and lockout behavior.
- Local encrypted file vault using AES-256-GCM with a non-exportable Android Keystore key.
- Import through Android's document picker.
- Export through Android's document picker.
- Explicit deletion confirmation.
- Encrypted metadata for display names.

### Important security boundaries
- The authentication check currently gates the Security Center UI. The AES key is **not yet configured for per-use biometric authorization**, so this is not a cryptographic authentication boundary against hostile code running inside the app process.
- No recovery code, cloud backup, or key migration is implemented. If app data or the Keystore key is lost or invalidated, vault files may be unrecoverable.
- Keep independent copies of important originals before testing.
- The app's ordinary Python runtime is not a security sandbox. Do not run untrusted code.
- Android may offer device credential instead of a biometric. The app cannot silently capture fingerprint or face data, and cannot force a fingerprint-then-face sequence.

### Validation status
This branch is an implementation candidate and must pass the Android CI build and device testing before it is considered release-ready. No production security audit is claimed.
