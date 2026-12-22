# Pycore

Practice Python with one daily puzzle on Android 8 or newer.

[Download the latest signed APK](https://github.com/xlrrr8/pycore/releases/latest) · [Version history](https://github.com/xlrrr8/pycore/releases)

Predict the output, reveal a hint if needed, and check your answer for an explanation. The first collection contains ten puzzles that repeat every ten days. Practice any puzzle without affecting the daily streak. Progress stays on the device.

## Updates

Open Progress → Check for updates and install the newer APK over the existing app. Android requires the same signing certificate. Uninstalling clears progress.

## Build

Use Windows, PowerShell 7, Android Studio with its bundled JBR, SDK platform 35 and Build Tools 35.0.0 in the default locations. Run from the repository root.

```powershell
python test_puzzles.py
pwsh -File build.ps1
```

The output is build/Pycore.apk. The first build generates a signing key in the current user's .android/pycore directory. Its password is protected by Windows DPAPI for that account. Keep a secure independent backup of the key and password. Never commit either. Locally generated keys cannot update an official build.

For a release, increment versionCode and versionName in AndroidManifest.xml, rebuild with the original key, test on Android, and tag the commit with the matching v-prefixed version.
