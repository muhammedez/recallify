# Release Testing Checklist — CallNudge

## Installation & Permissions
- [ ] Fresh install release APK
- [ ] App launches and shows permission screen
- [ ] Grant call log permission
- [ ] Grant notification permission (API 33+)
- [ ] Deny permissions — verify permission screen shows "Open App Settings"
- [ ] Open app settings and re-enable permissions — verify app proceeds

## Core Functionality
- [ ] Create missed call reminder manually (FAB → Add Reminder)
- [ ] Use manual scan (tap "Scan now" or "Run Scan Now" in debug)
- [ ] Verify snackbar shows "X new missed call(s) found" or "No new missed calls"
- [ ] Mark reminder as Done — verify undo snackbar appears
- [ ] Dismiss reminder — verify confirmation dialog
- [ ] Snooze reminder — verify snooze dialog with presets

## Notifications
- [ ] Close app (swipe away from recents)
- [ ] Lock phone
- [ ] Wait for reminder notification to appear
- [ ] Tap notification body — verify app opens to Reminders tab
- [ ] Tap "Call Back" action — verify dialer opens
- [ ] Tap "Snooze" action — verify notification is cancelled
- [ ] Tap "Mark Done" action — verify notification is cancelled
- [ ] Test notification with sound enabled/disabled
- [ ] Test notification with vibration enabled/disabled
- [ ] Test notification permission disabled — verify no crash, warning shown

## Background Work
- [ ] Restart phone
- [ ] Confirm active reminders still exist in the app
- [ ] Confirm WorkManager worker runs again (check Status section after a few minutes)
- [ ] Verify "Background reminders" shows Active in Status section

## Settings
- [ ] Test quiet hours (set start/end, verify notifications skip during window)
- [ ] Test max repeat count (set to 3, verify auto-dismiss after 3 notifications)
- [ ] Test history cleanup (set to 7 days, verify old history is removed)
- [ ] Test reminder interval change
- [ ] Test battery optimization guidance (opens settings)
- [ ] Toggle sound setting
- [ ] Toggle vibration setting

## Debug Tools
- [ ] Run Scan Now — verify scan completes
- [ ] Test Notification — verify notification appears
- [ ] Run Reminder Check — verify due reminders get notifications
- [ ] Run Worker Now — verify full worker logic runs
- [ ] Reset Onboarding — verify onboarding screen appears on next launch

## UI
- [ ] Test dark mode
- [ ] Test light mode
- [ ] Verify bottom navigation: Reminders, History, Settings
- [ ] Verify detail screen back arrow
- [ ] Verify privacy screen back arrow
- [ ] Verify history filters (All, Completed, Dismissed)
- [ ] Verify clear history with confirmation dialog
- [ ] Verify empty states show appropriate messages

## Edge Cases
- [ ] App closed during reminder check
- [ ] Phone locked during reminder check
- [ ] No active reminders — verify empty state
- [ ] Very old reminders — verify repair logic handles them
- [ ] Negative repeat counts — verify repair resets to 0
- [ ] Invalid interval — verify repair uses default
- [ ] Notification channel exists after app update

## Pre-Release
- [ ] `./gradlew assembleDebug` passes
- [ ] `./gradlew testDebugUnitTest` passes
- [ ] No phone numbers or contact names in logcat (Release build)
- [ ] APK installs on target API levels (23+)
