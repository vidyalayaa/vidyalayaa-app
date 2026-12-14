<div align="center">

<img src="play-store-assets/1.%20Common%20visual%20assets/app-icon-512x512.png" width="128" alt="Vidyalayaa app icon">

# Vidyalayaa

### A complete school operations platform, built for Android

Vidyalayaa brings attendance, academics, fees, communication, security, and
administration into one focused mobile experience for schools and their communities.

[![Android](https://img.shields.io/badge/Android-26%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![License](https://img.shields.io/badge/License-Proprietary-orange)](#license)

[Explore the App](#features) · [Screenshots](#screenshots) · [Get Started](#getting-started) · [Documentation](#documentation)

</div>

<p align="center">
  <img src="play-store-assets/1.%20Common%20visual%20assets/feature-graphic-1024x500.png" width="100%" alt="Vidyalayaa feature graphic">
</p>

---

## Why Vidyalayaa

Vidyalayaa replaces disconnected school workflows with a secure, role-aware app
designed around real school operations. Administrators, teachers, finance teams,
parents, and students receive the tools relevant to their role—without clutter or
exposure to unrelated workflows.

| | |
|:---:|:---|
| **Role-based workspaces** | Purpose-built experiences for super admins, school admins, principals, teachers, finance staff, parents, and students |
| **Connected operations** | Attendance, exams, homework, timetable, fees, notifications, and reports work together |
| **Native Android UX** | Jetpack Compose, adaptive phone/tablet layouts, NFC support, secure storage, and Firebase push |
| **School-grade security** | MFA, TOTP, app lock, encrypted persistence, session controls, RBAC, and audit trails |

---

## Features

### For School Leadership
- Platform and multi-school administration
- Student and staff directories
- Academic sessions, classes, subjects, and promotions
- Results policy, grade bands, reports, and cohort intelligence
- School security, data exports, audit logs, and offboarding controls

### For Teachers
- Daily attendance registers and corrections
- Homework, learning materials, and study resources
- Roll marks, bulk marks, subject tests, and term exams
- Teacher timetables and assigned class rosters

### For Finance and Operations
- Fee structures and assessments
- Payment collection and receipts
- Discounts, waivers, cancellations, and transport assignments
- Finance dashboards and CSV reports

### For Parents
- Multi-child switching and child-level access
- Attendance, timetable, calendar, homework, and materials
- Results, AI study insights, fees, receipts, and reports
- Notification and SMS preferences

### For Students
- Learning dashboard and student profile
- Digital QR pass
- Results and academic performance analysis
- Personalized study plan progress

### Platform-wide
- Supabase authentication with password, email OTP, magic link, and Google sign-in
- Cloudflare Turnstile verification
- TOTP MFA and authenticator enrollment
- Firebase Cloud Messaging
- NFC attendance and hardware device management
- Light and dark themes

---

## Screenshots

<p align="center">
  <img src="play-store-assets/2.%20Phone%20assets/01-morning-brief-dashboard-1080x1920.png" width="19%" alt="Morning brief dashboard">
  <img src="play-store-assets/2.%20Phone%20assets/02-attendance-nfc-register-1080x1920.png" width="19%" alt="Attendance and NFC register">
  <img src="play-store-assets/2.%20Phone%20assets/03-results-ai-study-plan-1080x1920.png" width="19%" alt="Results and AI study plan">
  <img src="play-store-assets/2.%20Phone%20assets/04-fees-and-receipts-1080x1920.png" width="19%" alt="Fees and receipts">
  <img src="play-store-assets/2.%20Phone%20assets/05-secure-signin-1080x1920.png" width="19%" alt="Secure sign-in">
</p>

---

## Built With

| Area | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM, repositories, coroutines, and Kotlin serialization |
| Navigation | Jetpack Navigation Compose |
| Backend | Supabase and Vidyalayaa API |
| Authentication | Supabase Auth, Google Credential Manager, OTP, PKCE, and Turnstile |
| Push | Firebase Cloud Messaging |
| Security | AndroidX Work/Biometric, encrypted persistence, MFA, TOTP, and session controls |
| Media | Coil |
| Hardware | Android NFC foreground dispatch |
| Build | Gradle Kotlin DSL, AGP 8.13.2, Java 17 |

---

## Project Structure

```text
app/src/main/java/com/vidyalayaa/app/
├── data/          # Authentication, API, models, repositories, and secure storage
├── files/         # File and export handling
├── nfc/           # NFC event bus and reader integration
├── push/          # Firebase messaging
├── security/      # Application lock and security helpers
└── ui/
    ├── academics/ # Academic configuration and teaching tools
    ├── attendance/ # Attendance registers and approval workflows
    ├── auth/      # Sign-in, MFA, verification, and app lock
    ├── fees/      # Fee collection and financial workflows
    ├── platform/  # Super-admin platform console
    ├── results/   # Results, reports, and academic intelligence
    └── shell/     # Role-aware navigation and app shell
```

---

## Getting Started

### Prerequisites

- Android Studio Ladybug or newer
- JDK 17
- Android SDK Platform 36
- A configured Vidyalayaa API and Supabase project

### Clone and Run

**Linux / macOS**

```bash
git clone https://github.com/vidyalayaa/vidyalayaa-app.git
cd vidyalayaa-app
./gradlew assembleDebug
```

**Windows**

```powershell
git clone https://github.com/vidyalayaa/vidyalayaa-app.git
cd vidyalayaa-app
.\gradlew.bat assembleDebug
```

Open the project in Android Studio, select the `app` module, and run the
`debug` variant on an Android 8.0+ device or emulator.

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

> The app uses public client configuration through Gradle properties. Never
> include Supabase service-role keys or private signing credentials in source
> control.

---

## Configuration

Public client settings are read by `app/build.gradle.kts`:

| Property | Purpose |
|---|---|
| `VIDYALAYAA_SUPABASE_URL` | Supabase project URL |
| `VIDYALAYAA_SUPABASE_ANON_KEY` | Public Supabase anon key |
| `VIDYALAYAA_API_URL` | Vidyalayaa API origin |
| `VIDYALAYAA_OAUTH_REDIRECT` | OAuth deep-link redirect |
| `VIDYALAYAA_TURNSTILE_SITE_KEY` | Cloudflare Turnstile site key |
| `VIDYALAYAA_WEB_URL` | Hosted web origin |
| `VIDYALAYAA_GOOGLE_WEB_CLIENT_ID` | Google OAuth web client ID |
| `VIDYALAYAA_FIREBASE_APP_ID` | Android Firebase application ID |
| `VIDYALAYAA_FIREBASE_API_KEY` | Firebase API key |
| `VIDYALAYAA_FIREBASE_PROJECT_ID` | Firebase project ID |
| `VIDYALAYAA_FIREBASE_SENDER_ID` | Firebase messaging sender ID |

Settings can be provided through `gradle.properties`, `local.properties`, or
Gradle `-P` overrides. Release signing can optionally be configured through an
untracked `keystore.properties` file.

See the **[Build and Configuration Guide](docs/BUILD_AND_CONFIGURATION.md)** for
Google Sign-In, Firebase, signing, and output details.

---

## Build Commands

```bash
# JVM unit tests
./gradlew testDebugUnitTest --no-daemon

# Debug APK
./gradlew assembleDebug --no-daemon

# Signed or unsigned release APK
./gradlew assembleRelease --no-daemon

# Google Play Android App Bundle
./gradlew bundleRelease --no-daemon
```

Release signing details are documented in
[Build and Configuration](docs/BUILD_AND_CONFIGURATION.md).

---

## Security

- Role-based navigation and server-side authorization
- App lock and optional biometric protection
- TOTP multi-factor authentication
- Independent Android session revocation
- School-scoped encrypted local persistence
- Idempotency headers for sensitive updates
- No `allowBackup` or cleartext traffic

---

## Documentation

- [Build and Configuration](docs/BUILD_AND_CONFIGURATION.md)
- [Feature Parity Checklist](docs/FEATURE_PARITY_CHECKLIST.md)
- [Testing Report](docs/TESTING_REPORT.md)
- [Collaboration Guide](COLLABORATION.md)
- [Automated Release Setup](AUTO_RELEASE_SETUP.md)

---

## Contributing

Please follow the repository's collaboration workflow and keep changes
consistent with the existing Kotlin, Compose, and repository patterns.

1. Create a feature branch
2. Add focused tests for behavior changes
3. Run `./gradlew testDebugUnitTest`
4. Build a debug APK
5. Open a pull request with screenshots for UI changes

---

## License

This repository is proprietary unless a separate license is explicitly added.
All rights reserved by the Vidyalayaa project.

---

<p align="center">
  <strong>Vidyalayaa</strong> — Better connected schools. Better informed communities.
</p>
