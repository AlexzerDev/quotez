# Quotes (offline)

A small, fully offline quotes app for Android. No accounts, no cloud, no network access.

- Add, edit, delete, and search your own quotes (text, author, source)
- Random quote notifications at 15 min, 30 min, 60 min, 6 h, or 24 h intervals
- Each quote is stored locally in SQLite (Room); a notification picks a random index
  within your collection
- Material 3 Expressive theme with dynamic color on Android 12+

## Build

1. Install Android Studio (Ladybug or newer) and open this folder.
2. Let Gradle sync. Android Studio creates the Gradle wrapper automatically if it is
   missing; otherwise run `gradle wrapper` once.
3. Run on a device or emulator (API 24+), or Build > Build APK(s) for a sideloadable file.

Change `applicationId` in `app/build.gradle.kts` and the package name if you want
a different identity.

## Notes

- WorkManager's periodic minimum is 15 minutes, and Android's battery optimizations can
  delay reminders. Intervals are approximate.
- The app icon is a placeholder; replace it via Android Studio's Image Asset tool.
- Notification permission is requested on Android 13+ when you turn reminders on.

## Build on GitHub

`.github/workflows/build-apk.yml` builds a debug APK on every push and pull request.
After the run finishes, download `quotes-debug-apk` from the run's Artifacts section.
Run it manually from the Actions tab with "Run workflow" if needed.
