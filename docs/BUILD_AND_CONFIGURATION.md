# Build and Configuration Guide — Vidyalayaa Android

## 1. Prerequisites
- **Android Studio**: Ladybug / Meerkat or newer with Android SDK Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`).
- **JDK**: Java 17 (`JavaVersion.VERSION_17`, `jvmTarget = "17"`).
- **Gradle / AGP**: Gradle Wrapper (`./gradlew` / `.\gradlew.bat`), Android Gradle Plugin `8.13.2`, Kotlin `2.2.21`.

## 2. Repository & Environment Configuration
Public client build configuration is read from [`gradle.properties`](../gradle.properties) (and can be overridden in an untracked `local.properties` or via `-P` Gradle properties) inside [`app/build.gradle.kts`](../app/build.gradle.kts):

| Gradle Property | BuildConfig Constant | Purpose |
|---|---|---|
| `VIDYALAYAA_SUPABASE_URL` | `BuildConfig.SUPABASE_URL` | Supabase project base URL |
| `VIDYALAYAA_SUPABASE_ANON_KEY` | `BuildConfig.SUPABASE_ANON_KEY` | Public Supabase client anon key (never place `service_role` keys in Android) |
| `VIDYALAYAA_API_URL` | `BuildConfig.API_BASE_URL` | Vidyalayaa backend API origin (`https://vidyalayaa.onrender.com`) |
| `VIDYALAYAA_OAUTH_REDIRECT` | `BuildConfig.OAUTH_REDIRECT` | Custom app redirect scheme (`vidyalayaa://auth/callback`) |
| `VIDYALAYAA_TURNSTILE_SITE_KEY` | `BuildConfig.TURNSTILE_SITE_KEY` | Cloudflare Turnstile public site key |
| `VIDYALAYAA_WEB_URL` | `BuildConfig.WEB_URL` | Public web origin (`https://vidyalayaa-tech.web.app`) used for hosted Turnstile verification & links |
| `VIDYALAYAA_GOOGLE_WEB_CLIENT_ID` | `BuildConfig.GOOGLE_WEB_CLIENT_ID` | Google OAuth Web Client ID for Credential Manager native ID token sign-in |
| `VIDYALAYAA_FIREBASE_APP_ID` | `BuildConfig.FIREBASE_APPLICATION_ID` | Optional Android `:android:` Firebase App ID for FCM push notifications |
| `VIDYALAYAA_FIREBASE_API_KEY` | `BuildConfig.FIREBASE_API_KEY` | Optional Firebase Web/Android API key for programmatic initialization |
| `VIDYALAYAA_FIREBASE_PROJECT_ID` | `BuildConfig.FIREBASE_PROJECT_ID` | Optional Firebase project ID |
| `VIDYALAYAA_FIREBASE_SENDER_ID` | `BuildConfig.FIREBASE_SENDER_ID` | Optional Firebase Cloud Messaging sender ID |

> **Security Note**: Do **not** embed any Supabase `service_role` key, API admin secret, or signing keystore passphrase in source control or `gradle.properties`. All four Firebase client properties must be populated with your `:android:` Firebase app credentials to activate FCM device push registration on Android (`PushRegistrar`).

## 2.1 Google Sign-In Configuration (Native & Fallback PKCE)
For one-tap native Android Google Sign-In (`CredentialManager` / `GetSignInWithGoogleOption`) to return ID tokens directly without falling back to browser PKCE OAuth:
1. In **Google Cloud Console -> APIs & Services -> Credentials** (the same Google Cloud project owning `VIDYALAYAA_GOOGLE_WEB_CLIENT_ID`), create **Android OAuth 2.0 Client ID(s)** for:
   - Debug build package name `com.vidyalayaa.app.debug` with your local `debug.keystore` SHA-1 (`keytool -list -v -keystore ~/.android/debug.keystore`)
   - Release build package name `com.vidyalayaa.app` with your Play App Signing / release keystore SHA-1
2. In **Supabase Dashboard -> Authentication -> URL Configuration -> Redirect URLs**, add `vidyalayaa://auth/callback` so Custom Tab PKCE OAuth fallback returns directly into the Android app instead of opening the website.

## 3. Release Signing (`keystore.properties`)
[`app/build.gradle.kts`](../app/build.gradle.kts) reads release signing credentials from an untracked root [`keystore.properties`](../keystore.properties) file if present:

```properties
storeFile=path/to/vidyalayaa-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```

- When `keystore.properties` is present, `./gradlew assembleRelease` and `./gradlew bundleRelease` sign `app-release.apk` and `app-release.aab` using the configured key.
- When `keystore.properties` is absent, Gradle builds `app-release-unsigned.apk` and `app-release.aab` without failing so CI/CD or external Play App Signing can sign downstream.

## 4. Build, Test & Packaging Commands

```powershell
# Run JVM unit tests (debug variant)
.\gradlew.bat testDebugUnitTest --no-daemon

# Build debug APK (package suffix .debug)
.\gradlew.bat assembleDebug --no-daemon

# Build release APK (R8 minification + resource shrinking enabled)
.\gradlew.bat assembleRelease --no-daemon

# Build release Android App Bundle (AAB) for Google Play
.\gradlew.bat bundleRelease --no-daemon
```

## 5. Build Artifacts Output Paths
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk` (or `app-release-unsigned.apk` when `keystore.properties` is omitted)
- Release AAB: `app/build/outputs/bundle/release/app-release.aab`
