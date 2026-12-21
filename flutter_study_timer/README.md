# Study Timer (Flutter)

A small Pomodoro timer for studying. It is a separate Flutter app that lives
next to the Android app (`app/`) in this repo and is **not connected** to it.

## Features

- **3 modes:** Focus (25 min), Short break (5 min), Long break (15 min)
- **Countdown** in big `mm:ss` digits inside a progress ring that shrinks as time passes.
  The time left is worked out from the end time, so it stays right even if the phone
  is locked or the app is in the background
- **Buttons:** Start / Pause (one button), Reset, Skip
- **"What are you studying?"** field for the subject name
- **"Focus sessions: N"** counter that goes up every time a Focus finishes
- **Break rule:** a Short break after every Focus, and a Long break after every 4th Focus
- **SnackBar** when time runs out, e.g. "Focus done! Time for a short break"

All the code is in [`lib/main.dart`](lib/main.dart).

## How to run

You need the [Flutter SDK](https://docs.flutter.dev/get-started/install)
**3.47 or newer** (the app uses the `material_ui` package; check with
`flutter --version`, update with `flutter upgrade`) and an Android emulator
(or a phone with USB debugging on).

```bash
cd flutter_study_timer
flutter pub get
flutter devices        # make sure your emulator shows up
flutter run
```

To run in Chrome instead: `flutter run -d chrome`.

## Tests

```bash
flutter test
```

The tests check Start/Pause, Reset, Skip, that a pause keeps the part of a
second already counted, a full Focus → Short break cycle and the Long break
after 4 Focus sessions.

## Quick manual check

Waiting 25 minutes is slow. To try a full cycle quickly, temporarily change the
minutes in the `TimerMode` enum in `lib/main.dart` (for example `focus('Focus', 1)`),
run the app, then change it back before committing.
