# Health Measure (Lab 04)

Wear OS app using Health Services `ExerciseClient` to track heart rate, calories, and active duration for a running session. Session summary is saved to SQLite when the workout ends.

## Features
- Real-time heart rate, calories, and active duration
- Start/End workout flow using `ExerciseClient`
- SQLite persistence for session summary

## Quick Start
1. Open the project in Android Studio or JetBrains IDE with Android support.
2. Deploy to a Wear OS 3+ device with Health Services installed.
3. Grant requested permissions and start a workout from the main screen.

## Tests
Run unit tests:
```
./gradlew test
```

