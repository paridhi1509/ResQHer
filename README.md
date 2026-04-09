# ResQHer

ResQHer is an Android safety app focused on quick emergency response. It provides SOS activation, emergency contact alerts, location sharing, helplines, and awareness content in one place.

## Features

- Emergency SOS flow with countdown and cancel option
- SMS alerting to primary emergency contacts
- Current location capture and share-ready map link
- Shake-to-SOS support
- Emergency contacts management (add, edit, delete)
- Helpline directory with one-tap call support
- Safety tips and legal rights sections

## Tech Stack

- Language: Java
- Platform: Android
- Build System: Gradle
- Database: Room (SQLite)
- Location: Google Play Services Fused Location
- UI: AndroidX + Material Components

## Requirements

- Android Studio (recommended)
- JDK compatible with Android Gradle Plugin
- Android SDK installed
- A physical Android device or emulator

## Setup

1. Clone the repository.
2. Open the project in Android Studio.
3. Ensure dependencies sync successfully.

## Build and Run

From project root:

```bash
gradlew.bat :app:assembleDebug
```

To install on a connected device:

```bash
gradlew.bat :app:installDebug
```

## Permissions Used

The app uses runtime permissions for:

- Phone calls
- SMS
- Fine and coarse location
- Contacts
- Notifications (Android 13+)

## Project Structure

- [app/src/main/java/com/resqher/safety](app/src/main/java/com/resqher/safety): activities, adapters, models, database, services, utilities
- [app/src/main/res](app/src/main/res): layouts, drawables, values, XML resources
- [app/src/main/AndroidManifest.xml](app/src/main/AndroidManifest.xml): app components and permissions
- [app/build.gradle](app/build.gradle): app module configuration and dependencies

## Notes

- Keep emergency contact data up to date for reliable SOS alerts.
- Verify permissions are granted during first launch for full functionality.
- Review regional emergency numbers if deploying outside the default context.

## License

This repository currently does not define a license file.
If you plan to open-source it publicly, add a LICENSE file to clarify usage rights.
