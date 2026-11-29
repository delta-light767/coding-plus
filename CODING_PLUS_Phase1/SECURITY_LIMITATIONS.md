# Security limitations — Phase 1

1. Python code executes in the CODING PLUS process. It is not isolated like a container, VM, or Android Work Profile.
2. No execution watchdog, CPU quota, memory quota, syscall filter, or safe thread termination is provided.
3. The editor does not currently provide a security boundary around imported scripts.
4. The Phase 1 screen stores its current text only in Compose state; durable project storage is not yet implemented.
5. No encrypted vault is included in this phase.
6. Android BiometricPrompt, Keystore-backed key handling, PackageInstaller, and Work Profile APIs are not yet integrated.
7. Never treat successful compilation as evidence of security validation. Security testing is pending.
