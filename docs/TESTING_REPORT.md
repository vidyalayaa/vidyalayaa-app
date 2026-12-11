# Testing Report — Vidyalayaa Android

## 1. Automated Verification Summary
Verified against the final Kotlin, test, and XML resource source code (`versionCode = 6`, `versionName = "1.1.4"`) via:

```powershell
.\gradlew.bat testDebugUnitTest bundleRelease --no-daemon --max-workers=2
jarsigner -verify app\build\outputs\bundle\release\app-release.aab
```

- **Exit Code**: `0` (`BUILD SUCCESSFUL`)
- **Unit Test Suites (`:app:testDebugUnitTest`)**:
  - `com.vidyalayaa.app.AppLockTest`: **7 tests, 0 failures, 0 errors, 0 skipped**
  - `com.vidyalayaa.app.AppUnitTest`: **14 tests, 0 failures, 0 errors, 0 skipped**
  - `com.vidyalayaa.app.ParityUnitTest`: **21 tests, 0 failures, 0 errors, 0 skipped**
  - `com.vidyalayaa.app.SessionManagementTest`: **6 tests, 0 failures, 0 errors, 0 skipped**
  - **Total**: **48 / 48 JVM unit tests passing**
- **Android Lint (`:app:lintDebug`, [`lint-results-debug.html`](../app/build/reports/lint-results-debug.html))**:
  - **0 errors**, **73 non-blocking warnings**.
- **Compilation, R8 Shrinking & Signing**:
  - `:app:compileDebugKotlin` & `:app:compileReleaseKotlin` — passed with 0 errors.
  - `:app:minifyReleaseWithR8` & `:app:signReleaseBundle` — passed cleanly (`jarsigner -verify` → `jar verified.`).

## 2. Generated Build Artifacts
| Artifact | File Path | Observed Size (Bytes) |
|---|---|---|
| Debug APK | [`app/build/outputs/apk/debug/app-debug.apk`](../app/build/outputs/apk/debug/app-debug.apk) | `26,805,361` |
| Release AAB (signed) | [`app/build/outputs/bundle/release/app-release.aab`](../app/build/outputs/bundle/release/app-release.aab) | `9,859,265` |

## 3. Unit Test Coverage Details
- [`AppUnitTest.kt`](../app/src/test/java/com/vidyalayaa/app/AppUnitTest.kt): Name initials, role display labels, ISO date formatting, currency formatting, `RESOURCE_SPECS` metadata integrity, `Me.from(...)` JSON deserialization, `NfcBus` tap event lifecycle, and multi-school workspace resolution (`decideWorkspace`).
- [`ParityUnitTest.kt`](../app/src/test/java/com/vidyalayaa/app/ParityUnitTest.kt): Web CSS design tokens (`Cream`, `Lime`, `LimeDark`, `Ink`), native Google Sign-In client configuration, `AuthFactor` / `Me` parsing, capability & feature flag checks across `SUPER_ADMIN`, `school_admin`, `principal`, `teacher`, `finance_staff`, `parent`, and `student`, RBAC drawer/bottom-tab routing (`buildBottomTabs` / `buildDrawerEntries`), Zod-aligned resource payload builder (`buildResourceBody` for `attendance_rule_versions`, `assignments`, `timetable_entries`), RFC-4180 CSV formula-injection neutralization (`FileStore.toCsv`), 20-entity `RESOURCE_ORDER` + retirable/immutable flags, notification/deep-link route normalization (`normalizeRoute`), SHA-256 hex Google nonce contract verification, and API pagination limit (`SchoolRepository.MAX_PAGE_SIZE <= 100`).

## 4. Physical Device Install & Launch Check
- **Device**: `ZA222JZ6NT` (`moto g34 5G`, Android 15) via ADB.
- **Verified**: `adb -s ZA222JZ6NT install -r app\build\outputs\apk\debug\app-debug.apk` succeeded (`Performing Streamed Install` / `Success`), and `am start -n com.vidyalayaa.app.debug/com.vidyalayaa.app.MainActivity` resumed `com.vidyalayaa.app.debug/com.vidyalayaa.app.MainActivity` with 0 `AndroidRuntime:E`, `FATAL:E`, or `System.err:W` logcat entries.
- **Device UI Constraint**: UI hierarchy capture hit the device lock screen (`keyguard_root_view`), so post-launch interactive screens were not navigated via ADB.

## 5. Remaining Manual / Live-Backend Verification Items
1. **End-to-end live backend QA across all 6 roles (+ Finance Staff) & themes**: Interactive authenticated workflows (Turnstile + Google Credential Manager / MFA login, camera/gallery uploads, PDF/CSV downloads, light/dark themes, and end-to-end CRUD across `SUPER_ADMIN`, `school_admin`, `principal`, `teacher`, `finance_staff`, `parent`, and `student`) were audited against backend Zod/Express contracts statically and verified at compile/unit-test level, but were not executed live against production accounts in this session.
2. **Release Keystore Signing**: No signing keystore exists in the repository, so `assembleRelease` produced `app-release-unsigned.apk`. Add `keystore.properties` at the repository root (see [`BUILD_AND_CONFIGURATION.md`](BUILD_AND_CONFIGURATION.md)) to emit a signed Play-ready APK/AAB.
3. **Firebase Cloud Messaging (`:android:` App ID)**: `D:\AI\vidyalayaa\apps\web\.env` provides only the `:web:` Firebase App ID. Populate `VIDYALAYAA_FIREBASE_APP_ID`, `VIDYALAYAA_FIREBASE_API_KEY`, `VIDYALAYAA_FIREBASE_PROJECT_ID`, and `VIDYALAYAA_FIREBASE_SENDER_ID` in Gradle properties to register Android push tokens via `PushRegistrar`.
4. **Hardware NFC & Desktop USB Reader Flashing**: Physical smart card scanning (`NfcBus`) requires an unlocked NFC-capable Android device with test cards; Web Serial ESP32 USB firmware flashing remains desktop-browser-only on [`D:\AI\vidyalayaa\apps\web`](../../../vidyalayaa/apps/web).
