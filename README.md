# toketrope

*One toke. One tap.*

A single-button Android app (Java, no frameworks) that adds 1 to the current hour's cell in
the `dab log` Google Sheet. Tap → the tap is saved on the phone → delivered to a small Apps
Script endpoint that finds the month tab / date row / hour column and increments it, exactly
once, even if the phone retries.

## Layout

```
app/                     the Android app (one Activity, one widget, one background worker)
apps-script/             the Google Apps Script endpoint and how to deploy it
build.ps1                loads ..\toolchain\env.ps1 for this window, then runs Gradle
local.properties         (gitignored) SDK path, endpoint URL, token, keystore — see .example
../toolchain/            (not in git) portable JDK + Android SDK + Gradle cache
../keys/                 (not in git) release keystore
```

## Build

```powershell
.\build.ps1 test              # unit tests (rounding, DST, midnight, year boundary, protocol)
.\build.ps1                   # signed release APK → app\build\outputs\apk\release\app-release.apk
.\build.ps1 installRelease    # build + install on the Pixel over USB (USB debugging on)
```

Nothing is installed system-wide; `env.ps1` sets `JAVA_HOME`, `ANDROID_HOME`,
`ANDROID_USER_HOME` and `GRADLE_USER_HOME` for the current terminal only.

## How a tap is kept honest

- Each tap gets a UUID and its local date/hour at the moment of the tap, written to disk
  before anything else. Offline taps wait and are delivered with their original hour.
- Delivery runs under WorkManager with network constraints and exponential backoff.
- The endpoint takes a script lock, increments, and remembers the UUID for 30 days; a retried
  tap is answered `duplicate: true` and never counted twice.
- Rounding is to the nearest hour in America/Denver, done on the instant time-line so DST
  gaps and overlaps resolve to hours that exist (see `HourBucketTest`).
