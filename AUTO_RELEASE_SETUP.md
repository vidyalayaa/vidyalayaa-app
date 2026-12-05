# Automatic APK Release Setup Guide

This document explains how to configure automatic APK releases for the Vidyalayaa app using GitHub Actions.

## Prerequisites

1. A GitHub repository with Actions enabled
2. A keystore file for signing the release APK
3. All environment variables/secrets configured in GitHub

## Step 1: Generate a Keystore (if you don't have one)

```bash
keytool -genkeypair -v -keystore vidyalayaa-release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias vidyalayaa-key
```

- Save the keystore file securely
- Note down:
  - Keystore password
  - Key alias (e.g., `vidyalayaa-key`)
  - Key password

## Step 2: Convert Keystore to Base64

```bash
# On Linux/macOS
base64 -i vidyalayaa-release-key.jks -o keystore.base64

# On Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("vidyalayaa-release-key.jks")) > keystore.base64
```

Copy the content of `keystore.base64` - you'll need this for the GitHub secret.

## Step 3: Configure GitHub Secrets

Go to your GitHub repository → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**

Add the following secrets:

### Required for Signing
| Secret Name | Description | Example |
|-------------|-------------|---------|
| `KEYSTORE_BASE64` | Base64 encoded keystore file | (paste content of keystore.base64) |
| `KEYSTORE_PASSWORD` | Keystore password | `your-keystore-password` |
| `KEY_ALIAS` | Key alias from keystore generation | `vidyalayaa-key` |
| `KEY_PASSWORD` | Key password | `your-key-password` |

### Required for Build (from gradle.properties)
| Secret Name | Description |
|-------------|-------------|
| `VIDYALAYAA_SUPABASE_URL` | Supabase project URL |
| `VIDYALAYAA_SUPABASE_ANON_KEY` | Supabase anonymous key |
| `VIDYALAYAA_API_URL` | Backend API URL |
| `VIDYALAYAA_OAUTH_REDIRECT` | OAuth redirect URI |
| `VIDYALAYAA_TURNSTILE_SITE_KEY` | Cloudflare Turnstile site key |
| `VIDYALAYAA_WEB_URL` | Web app URL |
| `VIDYALAYAA_GOOGLE_WEB_CLIENT_ID` | Google OAuth client ID |
| `VIDYALAYAA_FIREBASE_APP_ID` | Firebase app ID |
| `VIDYALAYAA_FIREBASE_API_KEY` | Firebase API key |
| `VIDYALAYAA_FIREBASE_PROJECT_ID` | Firebase project ID |
| `VIDYALAYAA_FIREBASE_SENDER_ID` | Firebase sender ID |

## Step 4: Update Version in build.gradle.kts

Before each release, update the version in `app/build.gradle.kts`:

```kotlin
defaultConfig {
    versionCode = 2  // Increment this for each release
    versionName = "1.1.0"  // Semantic versioning
}
```

## Step 5: Trigger a Release

### Option A: Push a Tag (Recommended)
```bash
git tag v1.1.0
git push origin v1.1.0
```

This will:
1. Build the release APK
2. Create a GitHub Release with the APK attached
3. Auto-generate release notes

### Option B: Manual Trigger
Go to **Actions** → **Build and Release APK** → **Run workflow**

### Option C: Push to Main
Any push to `main` branch will build the APK and upload it as an artifact (but won't create a GitHub Release).

## Step 6: Download the APK

After a successful run:
- **From Release**: Go to **Releases** on GitHub and download `app-release.apk`
- **From Artifact**: Go to **Actions** → workflow run → **Artifacts** → `release-apk`

## Workflow File Location

The workflow is at: `.github/workflows/release-apk.yml`

## Troubleshooting

### Build Fails with "Keystore not found"
- Ensure `KEYSTORE_BASE64` secret is set correctly
- Check the base64 encoding didn't get corrupted

### Build Fails with "Keystore tampered"
- Verify `KEYSTORE_PASSWORD` and `KEY_PASSWORD` are correct
- Ensure the keystore file wasn't modified

### Missing Environment Variables
- All `VIDYALAYAA_*` secrets must be set in GitHub
- Check the workflow logs for which variable is missing

### Version Code Conflict
- `versionCode` must be incremented for each release
- Google Play requires unique version codes

## Security Notes

- Never commit the keystore file or `keystore.properties` to the repository
- Rotate keystore periodically (but keep the old one for app updates)
- Use GitHub Environments for additional protection on production releases
- Consider using GitHub's OIDC for additional security

## Customization

To customize the workflow:
- Edit `.github/workflows/release-apk.yml`
- Adjust build timeout (currently 30 minutes)
- Add test steps before building
- Configure different flavors/build types
- Add Play Store deployment step