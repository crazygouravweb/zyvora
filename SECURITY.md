# Security Policy

## Reporting a Vulnerability

If you discover a security issue in **ZYVORA** (website, API, or Android APK), please **do not** disclose it publicly in an issue.

Instead, report it privately to the project owner:
- **Telegram:** [@zeviarosev](https://t.me/zeviarosev)

Please include steps to reproduce, the affected version (Web or APK version), and any helpful screenshots. We will review and respond as quickly as possible.

## Key Security Practices
- Passwords are stored as one-way **PBKDF2 SHA-256** salted hashes (never plaintext).
- Never commit signing keystores (`.jks`, `.keystore`), API keys, or session tokens to this repository.
- Official signed Android APK downloads are distributed exclusively through this repository and `https://zyvora.crazygouravdata.workers.dev/download/ZYVORA.apk`.
