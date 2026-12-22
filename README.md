# Pycore

Practice Python with one daily puzzle on Android 8 or newer.

[Download the latest signed APK](https://github.com/xlrrr8/pycore/releases/latest) · [Version history](https://github.com/xlrrr8/pycore/releases)

Predict the output, reveal a hint if needed, and check your answer for an explanation. Each local date selects a challenge at your current level. The offline schedule contains 8,192 days at each of four levels. Concepts recur with different inputs. Practice includes 21 topics with 200 questions each plus the original ten classics. Each topic draws on four to six code patterns with different values and answer choices. Tap a topic to resume at its first unsolved question. Practice and daily sets have distinct snippets. Progress stays on the device.

## Rating

Start at 1000. Your first daily submission changes your rating using an Elo-style formula with K = 40. Puzzle ratings are estimates based on topic complexity with a small daily variation. A correct answer against an equally rated puzzle earns 20 points. A miss costs 20. You can still retry to earn your streak. Hints are free.

Tomorrow's puzzle uses your updated rating. Intermediate starts at 1100, Advanced at 1300, and Expert at 1500. A daily already solved on version 0.1.0 stays solved and unrated.

## Updates

Open Progress → Check for updates and install the newer APK over the existing app. Android requires the same signing certificate. Uninstalling clears progress.

## Build

Use Python 3.11 or later, Windows, PowerShell 7, Android Studio with its bundled JBR, SDK platform 35 and Build Tools 35.0.0 in the default locations. Run from the repository root.

```powershell
python test_puzzles.py
# With JDK 17+ on PATH
javac -d build/tests src/Rating.java RatingTest.java
java -ea -cp build/tests com.xlrrr8.pycore.RatingTest
pwsh -File build.ps1
python test_apk.py
```

The output is build/Pycore.apk. The first build generates a signing key in the current user's .android/pycore directory. Its password is protected by Windows DPAPI for that account. Keep a secure independent backup of the key and password. Never commit either. Locally generated keys cannot update an official build.

For a release, increment versionCode and versionName in AndroidManifest.xml, rebuild with the original key, test on Android, and tag the commit with the matching v-prefixed version.
