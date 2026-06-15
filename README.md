# Recallify

Recallify is a simple Android missed-call reminder app.

It helps you remember to call people back by creating reminders for missed calls and repeatedly notifying you until you mark them as completed.

The app is designed to stay simple, private, and easy to use.

## Features

* Detect missed calls from the Android call log
* Create reminders for missed calls
* Repeated notifications until a reminder is completed
* Manual “Scan missed calls now” button
* Active reminders screen
* Completed and dismissed reminder history
* Reminder detail screen
* Call back action
* Snooze action
* Mark done action
* Dismiss action
* Quiet hours
* Max repeat count
* Notification sound and vibration settings
* Permission recovery screen
* First-run onboarding
* Debug/status section
* Local-only data storage
* Light and dark mode support

## Screens

Recallify includes:

* **Reminders** — shows active missed-call reminders
* **History** — shows completed and dismissed reminders
* **Settings** — controls reminder behavior, permissions, status, and privacy
* **Reminder Detail** — shows full information about one reminder
* **Privacy/About** — explains how Recallify handles call data

## How it works

Recallify scans your Android call log for missed calls.

When it finds a new missed call, it creates a local reminder. The reminder stays active until you mark it as done, dismiss it, or it reaches your configured max repeat count.

Reminder flow:

```text
Missed call
↓
Recallify detects it
↓
Reminder is created
↓
Repeated notifications are sent
↓
User marks it done or dismisses it
↓
Reminder moves to history
```

## Tech stack

Recallify is built with:

* Kotlin
* Jetpack Compose
* Material 3
* Room
* WorkManager
* DataStore
* Android Notifications
* Navigation Compose

## Permissions

Recallify requires these permissions:

### Call Log Permission

Used to detect missed calls.

```xml
READ_CALL_LOG
```

### Notification Permission

Used to remind you about missed calls.

```xml
POST_NOTIFICATIONS
```

Recallify does not require an account, internet access, cloud sync, analytics, or tracking.

## Privacy

Recallify is local-first.

Your call data stays on your phone.

Recallify does not:

* Upload your call data
* Require an account
* Use cloud sync
* Track users
* Use analytics
* Sell or share data

The app reads missed calls only to create reminders.

## Background reminders

Recallify uses Android WorkManager for background reminder checks.

Because Android controls background scheduling, reminder timing may not always be exact. Some Android devices may delay background work because of battery optimization.

If reminders are delayed, disable battery optimization for Recallify in Android settings.

## Main settings

Recallify supports:

* Reminder interval
* Quiet hours
* Max repeat count
* Sound on/off
* Vibration on/off
* History cleanup
* Permission recovery
* Battery optimization guidance

## Beta status

Recallify is currently in beta.

The app is usable, but still needs real-device testing across different Android versions and phone manufacturers.

## Known limitations

* Android only
* Call log permission is required
* Background reminder timing may vary by device
* Some manufacturers may delay background work
* Google Play release may require additional policy review because the app uses call log access

## Testing checklist

Before release, test:

* Fresh install
* Permission granted
* Permission denied
* Automatic scan on app resume
* Active reminder creation
* Duplicate prevention
* Reminder notification
* Snooze action
* Call back action
* Mark done action
* Dismiss action
* Completed history
* Dismissed history
* Quiet hours
* Max repeat count
* Notification permission disabled
* Battery optimization enabled
* Battery optimization disabled
* Phone restart
* Dark mode
* Release APK install

## Project goal

Recallify is built to solve one simple problem:

> Help users remember to return missed calls without adding unnecessary complexity.

The app focuses on reliability, privacy, and simplicity.
