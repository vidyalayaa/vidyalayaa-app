# Testing Report — Vidyalayaa Android

## 1. Automated Verification Summary
Verified against final Kotlin and resource source code via:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease bundleRelease --no-daemon
```

- **Exit Code**: `0` (`BUILD SUCCESSFUL`)
- **Unit Test Suites (`:app:testDebugUnitTest`)**:
  - `com.vidyalayaa.app.AppUnitTest`: **14 tests run, 0 failed, 0 skipped, 0 errors** (`0.874s`)
  - `com.vidyalayaa.app.ParityUnitTest`: **9 tests run, 0 failed, 0 skipped, 0 errors** (`0.6s`)
  - **Total**: **23 / 23 JVM unit tests passing**
- **Compilation & R8 Shrinking**:
  - `:app:compileDebugKotlin` — passed with 0 errors (8 non-blocking deprecation warnings on legacy Compose Material icon variants, `WebSettings.databaseEnabled`, and `Locale` constructor).
  - `:app:compileReleaseKotlin` & `:app:minifyReleaseWithR8` — passed with 0 errors (6 non-blocking deprecation warnings), resource shrinking and R8 full minification verified cleanly.

## 2. Generated Build Artifacts
| Artifact | File Path | Observed Size (Bytes) |
|---|---|---|
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` | `26,395,765` |
| Release APK (unsigned) | `app/build/outputs/apk/release/app-release-unsigned.apk` | `4,303,471` |
| Release AAB | `app/build/outputs/bundle/release/app-release.aab` | `9,264,271` |

## 3. Unit Test Coverage Details
- [`AppUnitTest.kt`](../app/src/test/java/com/vidyalayaa/app/AppUnitTest.kt): Name initials, role display labels, ISO date formatting, currency formatting, `RESOURCE_SPECS` metadata integrity, `Me.from(...)` JSON deserialization, `NfcBus` tap event lifecycle, and multi-school workspace resolution (`decideWorkspace`).
- [`ParityUnitTest.kt`](../app/src/test/java/com/vidyalayaa/app/ParityUnitTest.kt): Web CSS design tokens (`Cream`, `Lime`, `LimeDark`, `Ink`), native Google Sign-In client configuration, `AuthFactor` / `Me` parsing, capability & feature flag checks across `SUPER_ADMIN`, `school_admin`, `principal`, `teacher`, `finance_staff`, `parent`, and `student`, RFC-4180 CSV spreadsheet formula-injection neutralization (`FileStore.toCsv`), 20-entity `RESOURCE_ORDER` + retirable/immutable flags, notification/deep-link route normalization (`normalizeRoute`), SHA-256 hex Google nonce contract verification, and API pagination contract bound check (`SchoolRepository.MAX_PAGE_SIZE <= 100`).

## 4. Remaining Manual / Device-Only Verification Items
1. **End-to-end live backend QA across all user accounts & themes**: Automated checks verified compilation, R8 packaging, and JVM unit tests; interactive UI flows (login via Credential Manager + Turnstile, camera/gallery upload, PDF/CSV opens, light/dark visual rendering, phone/tablet layouts) were not executed on a live physical Android device in this headless build environment.
2. **Release Keystore Signing**: No signing keystore exists in the repository, so `assembleRelease` produced `app-release-unsigned.apk`. Add `keystore.properties` at the repository root (see [`BUILD_AND_CONFIGURATION.md`](BUILD_AND_CONFIGURATION.md)) to emit a signed Play-ready APK/AAB.
3. **Firebase Cloud Messaging (`:android:` App ID)**: `D:\AI\vidyalayaa\apps\web\.env` provides only the `:web:` Firebase App ID. Populate `VIDYALAYAA_FIREBASE_APP_ID`, `VIDYALAYAA_FIREBASE_API_KEY`, `VIDYALAYAA_FIREBASE_PROJECT_ID`, and `VIDYALAYAA_FIREBASE_SENDER_ID` in Gradle properties to register Android push tokens via `PushRegistrar`.
4. **Hardware NFC & Desktop USB Reader Flashing**: Physical smart card scanning (`NfcBus`) requires an Android device with NFC hardware; Web Serial ESP32 USB firmware flashing remains desktop-browser-only on [`D:\AI\vidyalayaa\apps\web`](../../../vidyalayaa/apps/web).
