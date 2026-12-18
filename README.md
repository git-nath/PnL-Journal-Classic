# My PNL calender

An offline Android trading journal based on the Exness CSV calendar prototype.

## Features

- Imports Exness trade history CSV files and adds only new tickets.
- Calendar, trade list, journal notes, loss tags, and insights.
- SQLite persistence on Android.
- JSON backup restore/export and standalone HTML calendar export.
- Android document picker integration for CSV import and file exports.
- No network permission; the WebView also blocks network loads.

## Install

Download `My PNL calender.apk` from the repository or the GitHub release and install it on Android. If prompted, allow the app used to open the APK to install unknown apps.

## Build (Windows)

Install Android Studio and the Android SDK (platform 36), then from this folder run:

```powershell
.\gradlew.bat assembleDebug
```

The debug APK is written to `app\build\outputs\apk\debug\app-debug.apk`.
