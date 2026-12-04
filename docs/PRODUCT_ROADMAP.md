# FitTrack Pro — product & release roadmap

## Product promise
A clean, reliable Android fitness companion for strength workouts and outdoor activities. Core logging is offline-first and does not require an account.

## Experience principles
1. Fast to start: an activity or workout should be reachable in one or two taps.
2. Honest metrics: clearly label estimates and never present fitness data as a diagnosis.
3. Privacy by default: collect only data required for an explicitly enabled feature.
4. Accessible: readable contrast, scalable text, large touch targets and clear Dutch copy.
5. Resilient: preserve an in-progress session and recover safely after process death.

## Release 1.0 scope
- Home dashboard with weekly activity summary.
- Workout templates, exercise catalogue, sets/reps/load and rest timer.
- Walking, running and cycling activity recording with foreground location service.
- Saved sessions and history using Room.
- Progress charts, personal goals and personal bests.
- CSV/JSON export and local backup/restore.
- Dutch and English UI.
- Privacy policy, permission rationale and Play Store assets.

## Architecture
- Kotlin + Jetpack Compose, single-activity app.
- UI state exposed from ViewModels using StateFlow.
- Room for workouts, exercises, sets and activity sessions.
- DataStore for preferences.
- Location foreground service only during an explicitly started activity.
- Health Connect is optional and deferred until core activity data is stable.

## Milestones
1. Foundation: project, theme, navigation, CI build.
2. Workout logging: exercise catalogue, templates, session editor, persistence.
3. Outdoor activity: permission flow, GPS service, distance/speed, pause/resume, route.
4. Progress: goals, history, charts, records.
5. Quality: export/restore, accessibility, localization, battery and privacy review.
6. Release: device matrix, signed AAB, store listing, staged rollout.

## Definition of done
A feature is done only when it builds, has relevant tests, handles empty/error states, persists data where expected, and has been exercised on a real Android device. A green CI build is not a substitute for GPS/device testing.

## Current status
Phase 1 foundation scaffold committed. CI workflow is configured; first remote build result must be checked before calling the milestone green.
