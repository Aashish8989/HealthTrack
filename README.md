# HealthTrack

**HealthTrack** (`com.aashish.healthtrack`) is an offline-first Android Kotlin + Jetpack Compose personal wellness app.

## Features
- **Home Dashboard**: Live daily summary of medicines taken, latest Blood Sugar, Blood Pressure, Weight & BMI, Calories vs. goal, Health Connect daily steps, and **Saved History** viewer.
- **Medicines**: Add daily medicines with local alarm notifications, mark doses Taken/Skipped, and inspect saved history.
- **Vitals**: Log Blood Sugar and Blood Pressure readings, plus configure a weekly BP check-in reminder notification.
- **Fitness & Nutrition**: Set height, calorie goal, and step goal; log Weight (auto BMI) and daily Calories with quick-pick Indian food presets.
- **Live GPS Track**: Foreground GPS Walk/Run tracking with live route polyline, distance, duration, pace, and workout history.

## Internal Section Databases (Room)
Each section persists data locally in its own dedicated SQLite/Room database:
- `healthtrack_profile.db` (`ProfileDatabase`) — User goals & weekly BP reminder preferences
- `healthtrack_meds.db` (`MedsDatabase`) — Active medicines & dose logs
- `healthtrack_vitals.db` (`VitalsDatabase`) — Blood sugar & blood pressure logs
- `healthtrack_fitness.db` (`FitnessDatabase`) — Weight/BMI & calorie logs
- `healthtrack_track.db` (`TrackDatabase`) — GPS workout sessions

## Distributing Without Google Play (GitHub Releases + Google Search)
1. Generate a signed release APK in Android Studio (`Build → Generate Signed App Bundle / APK → APK`).
2. Create a public GitHub repository, push this project, and upload the signed APK under **Releases** (e.g. `v1.0`).
3. Update `YOUR_GITHUB_USERNAME` in `docs/index.html` and enable **Settings → Pages → Deploy from branch (`main` / `docs`)** so Google Search indexes your live app page and users can sideload the APK directly.
