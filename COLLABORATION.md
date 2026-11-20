# Vidyalayaa Android - Agent Collaboration Guide

This document tracks collaboration between **Antigravity** and **OpenCode** on converting the Vidyalayaa web application (`D:\AI\vidyalayaa`) into a native Android app (`D:\AI\Application\VidyalayaaAndroid`).

---

## 1. Architecture Overview
- **Language / Toolkit**: Kotlin 2.0+ & Jetpack Compose (Material 3).
- **Network / API**: OkHttp 4 + Kotlinx Serialization (`ApiClient.kt` & `SchoolRepository.kt`).
- **Target Backend**: Express API (`https://vidyalayaabackend.getvoroa.com` / `API_BASE_URL`).
- **Auth**: Supabase Auth + JWT refresh + MFA + Android Keystore encryption (`AuthRepository.kt`, `SecureStore.kt`).

---

## 2. Completed Modules & File Locations

### Core & Data Layer
- `MainActivity.kt`: Entrypoint, splash screen, notification permissions, deep links (`vidyalayaa://` and HTTPS web links).
- `VidyalayaaApp.kt`: Application container, dependency injection (`AppContainer`).
- `ApiClient.kt`: HTTP client, token interceptors, retry policy, error mappings.
- `SchoolRepository.kt`: API domain facade matching backend endpoints.
- `Models.kt`: Typed data models (`Me`, `Membership`, `School`, `User`, `Paged`).
- `ResourceSpecs.kt` & `ResourceScreens.kt`: Dynamic CRUD for `students`, `parents`, `teachers`, `academic_sessions`, `classes`, `subjects`.

### UI Screens Map (`app/src/main/java/com/vidyalayaa/app/ui/`)
| Module / Folder | File Name | Screen Composables | Handled By |
| :--- | :--- | :--- | :--- |
| `auth` | `AuthScreens.kt` | `LoginScreen`, `ForgotPasswordScreen`, `ResetPasswordScreen`, `MfaScreen`, `BootScreen`, `NoWorkspaceScreen` | Completed |
| `home` | `HomeScreens.kt` | `HomeScreen` (Admin/Teacher), `ParentHomeScreen`, `StudentHomeScreen` | Completed |
| `shell` | `Shell.kt` | `SchoolShell`, `PlatformShell`, dynamic drawer navigation, bottom navigation | Completed |
| `attendance` | `AttendanceScreens.kt` | `AttendanceScreen`, `AttendanceClassScreen`, `AttendanceCalendarScreen` | OpenCode |
| `fees` | `FeesScreens.kt` | `FeesScreen`, `FeeStudentScreen` | OpenCode |
| `results` | `ResultsScreens.kt` | `ResultsScreen`, `ResultStudentScreen`, `IntelligenceScreen` | OpenCode |
| `timetable` | `TimetableScreens.kt` | `TimetableScreen`, `CalendarScreen` (unified events) | OpenCode |
| `parent` | `ParentScreens.kt` | `ParentSectionScreen` (multi-child timeline, attendance, fees, marks) | OpenCode |
| `calendar` | `CalendarScreen.kt` | Route wrapper delegating to timetable calendar | Antigravity |
| `homework` | `HomeworkScreens.kt` | `HomeworkScreen` (date-wise diary), `MaterialsScreen` (study files) | Antigravity |
| `notifications` | `NotificationsScreens.kt` | `NotificationsScreen` (alerts, mark-as-read, type badges) | Antigravity |
| `student` | `StudentScreens.kt` | `StudentLearningScreen` (academics, teachers, subjects) | Antigravity |
| `platform` | `PlatformScreens.kt` | `PlatformScreen` (Super Admin health, fleet, plans, notices) | Antigravity |
| `admin` | `AdminScreens.kt` | `MembersScreen`, `InvitationsScreen`, `DevicesScreen`, `ReportsScreen`, `CorrectionsScreen`, `AuditScreen`, `SchoolInfoScreen`, `SettingsScreen`, `ProfileScreen`, `SecurityScreen`, `SupportScreen` | Antigravity |

---

## 3. NFC Smart Card Reader Implementation (Completed)
- **Permissions**: `android.permission.NFC` and `android.hardware.nfc` (optional feature) configured in `AndroidManifest.xml`.
- **Foreground Dispatch**: Configured in `MainActivity.kt` with vibration feedback on card detection.
- **Event Bus**: `com.vidyalayaa.app.nfc.NfcBus` streams card taps with uppercase Chip UID (e.g., `04A2B3C4D5E680`).
- **Live Attendance Integration**: `AttendanceClassScreen` automatically listens to `NfcBus`, resolves student identity via `nfc_cards` / local roster, sets draft status to `PRESENT`, and displays confirmation feedback.

---

## 4. Build Status: BUILD SUCCESSFUL (APK Generated)
- **Status**: Compiled with 0 errors (`BUILD SUCCESSFUL in 1m 31s`).
- **APK Location**: `app/build/outputs/apk/debug/app-debug.apk` (22.9 MB).
- **Features Verified in Build**: Full multi-role navigation, all 11 admin screens, student/parent portals, dynamic resource CRUD, homework diary, timetable, results, NFC card attendance scanner, Turnstile security verification, and complete Explore landing & brand parity.

---

## 5. Runtime & Backend API Verification Audit (Completed)
- **API Base Route**: All calls properly routed via `/api/v1` with `X-School-Id` and bearer tokens.
- **Student Learning**: Fixed mapping to `/api/v1/student/academics` with nested classroom, session, and teacher objects.
- **Hardware Devices**: Mapped backend SQL fields (`name`, `device_code`, `online`, `last_seen_at`, `location_name`).
- **Attendance Corrections**: Mapped backend fields (`first_name`, `last_name`, `student_code`, `attendance_date`, `status`).
- **Security Audit Logs**: Mapped backend fields (`occurred_at`, `actor_type`, `action`, `entity_type`, `entity_id`).
- **School Profile**: Mapped nested `details` object (`address`, `phone`, `email`, `board`, `affiliation_number`).
- **Support Access**: Fixed routing to `/api/v1/support-grants` and `/api/v1/support-requests`.
- **Study Materials**: Enhanced with class and subject filtering matching backend schema requirements.
- **Unit Test Suite**: Added `AppUnitTest.kt` verifying model parsing, formatters, resource specs, and NFC bus.

---

## 6. Captcha Protection & Auth Fixes (Completed)
- **Root Cause**: The Supabase Auth project has Cloudflare Turnstile Bot Protection enabled, rejecting password recovery without a valid `gotrue_meta_security.captcha_token`.
- **In-App Turnstile Verification**: Implemented `TurnstileDialog.kt` rendering the Cloudflare Turnstile widget via an Android `WebView` bridge, emitting the verified token to `requestPasswordReset(email, token)` and `signInWithPassword(email, password, token)`.
- **1-Tap Browser Fallback**: Added a "Reset via Web Browser" action launching Chrome Custom Tabs to the official web recovery URL (`$WEB_URL/login?recovery=1`).
- **Seamless Deep Linking**: Deep links (`vidyalayaa://auth/callback`) land the user back into `ResetPasswordScreen` inside the app once the email reset link is clicked.

---

## 7. Website Brand & Landing Screen Parity (Completed)
- **Authentic Brand Identity**: Replaced plain box icon with the exact web brand mark: `-4°` rotated lime badge with lowercase bold `v.`, a period dot at the bottom right, and `vidyalayaa.` in lowercase with tight letter spacing.
- **Official Google Brand Asset**: Created native vector `GoogleLogo` using Google's authentic 4-color paths (#4285F4, #34A853, #FBBC05, #EA4335).
- **Web Login Story Card**: Rebuilt `LoginScreen` to include the web platform's hero card (`FOR THE PEOPLE WHO MAKE A SCHOOL`, `Less scattered. More connected.`, and the 3 live benefits: `Every school day, accounted for.`, `Every campus, connected.`, `Every record, protected.`).
- **Form Layout Matching Web**: Moved Google sign-in to the top with an `Or sign in with email` divider, updated labels to `School email` and `Password`, and styled the lime `Sign in` action button.
- **Explore Landing Page**: Implemented `ExploreScreen.kt` featuring the announcement bar (`A connected school. A calmer day.`), hero section, interactive 5-role explorer (`School Admin`, `Principal`, `Teacher`, `Parent`, `Student`), AI study plan highlights, and platform pillars.
- **One-Tap Mode Switcher**: Added an `Explore` button in the header and footer of `LoginScreen` and a `Sign in` button on `ExploreScreen` so users can switch between marketing showcase and workspace sign-in.

---

## 8. Ready for Device Deployment
