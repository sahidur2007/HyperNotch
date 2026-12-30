# Privacy Policy

_Last updated: 30 December 2026_

**Dynamic Island SR** (`com.sr.dynamicisland`) is an open-source, all-in-one Dynamic Island app for Android with **zero external add-on modules**.

**The app collects no data.** It does not request the `INTERNET` permission, so it cannot send anything off your device. There are no ads, analytics, crash reporters, telemetry, or user accounts. Cloud backups are disabled (`android:allowBackup="false"`).

## What the app processes (strictly on your device)
- **Battery & charging metrics** (via Android `BatteryManager` broadcasts): battery percentage, temperature, voltage, current, plug type, and estimated time remaining, used solely to render the live Charging Information pill and expanded card.
- **Notifications and media sessions** (via Notification Access): used to display live activities in the island, send quick replies you type, and control media playback. When the **Notification Inbox** is enabled, notifications are saved locally in private app storage and **encrypted with AES-256-GCM** using a key stored in the **Android Keystore**. Uninstalling the app destroys the key.
- **Foreground app name** (via the Accessibility Service, window-state events only): used only to hide an app's own activity while you are viewing that app. The service **cannot read screen content** (`canRetrieveWindowContent=false`).
- **System state & connectivity** (`VIBRATE`, `BLUETOOTH_CONNECT`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, optional `ACCESS_NOTIFICATION_POLICY`): used for haptic feedback, Bluetooth device name/battery glimpses, offline/back-online and hotspot alerts, and the optional Do Not Disturb tool.
- **Preferences & pinned notes**: stored locally in private app storage and never leave your device. Uninstalling the app removes them.

## Contact
Questions or issues? [Open an issue on GitHub](https://github.com/sahidur2007/my-dynamic-island/issues).
