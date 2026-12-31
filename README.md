<p align="center">
  <img src="docs/assets/header.jpg" alt="HyperNotch — All-in-One, Offline, Privacy-First" width="100%" />
</p>

<h1 align="center">HyperNotch</h1>

<p align="center">
  <strong>A clean, all-in-one Dynamic Island experience for Android with a camera-only charging energy ring, lens glow ray, Face ID unlock animation, encrypted inbox, and 28 tools — 100% offline, zero ads, and zero add-on modules.</strong>
</p>

<p align="center">
  <a href="https://github.com/sahidur2007/HyperNotch/releases/latest">
    <img src="https://img.shields.io/github/v/release/sahidur2007/HyperNotch?style=for-the-badge&color=30D158&label=Release" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/Version-1.0%20Begining-0A84FF?style=for-the-badge" alt="Version 1.0 Begining" />
  <img src="https://img.shields.io/badge/Android-12%2B%20(API%2031)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 12+" />
  <img src="https://img.shields.io/badge/Internet-None%20(Offline)-111111?style=for-the-badge" alt="Offline" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-5856D6?style=for-the-badge" alt="MIT License" />
  </a>
</p>

<p align="center">
  <a href="#download--install">Download</a> •
  <a href="#features">Features</a> •
  <a href="#gestures">Gestures</a> •
  <a href="#privacy--permissions">Privacy & Permissions</a> •
  <a href="#building-from-source">Build</a>
</p>

---

## Download & Install

Grab the latest signed APK directly from **[GitHub Releases](https://github.com/sahidur2007/HyperNotch/releases/latest)**.

- **Package ID:** `com.sr.dynamicisland` (Android 12+ / API 31+)
- **Current Version:** `1.0 Begining`
- **All-in-One APK:** Everything is built right in — no separate module APKs required.
- **Persistent Signing:** Every release is signed with the same key and auto-increments `versionCode`, so updates install cleanly over older builds (including previous *Dynamic Island SR* builds) without losing your settings or Inbox.
- **Test-First Draft Releases:** Every push to `main` creates/updates a **Draft** release with a signed test APK — live public releases are never overwritten until tested and published manually from GitHub Releases (or via `workflow_dispatch`).

---

## Features

### Built-in Charging Energy Ring (Camera-Only)
- When plugged in, briefly previews the charging card, then shrinks cleanly into a **sleek circling green energy ring right around your camera cutout** — zero wide bar, zero status bar clutter.
- **Live battery-% arc + orbiting energy comet** updated every 2 seconds directly from Android's `BatteryManager`.
- **Dynamic thermal & status colors:**
  - **Green** — Normal / Fast charging (`< 38°C`)
  - **Amber** — Warm (`≥ 38°C`)
  - **Red** — Hot (`≥ 42°C`)
  - **Blue** — Battery full
- **Tap the camera ring** anytime to expand the full Charging Information card (*Charging* / *Fast charging* ≥ 18W / *Full*, progress bar, watts, temperature, voltage, current, plug type, and ETA to full).
- Toggle independently anytime from the **What shows** middle tab.

---

### Live Activities & Notifications
Every category can be switched on or off independently under **What shows**:
- **Messages & Quick Reply** — Supports `MessagingStyle` conversations, group chats, contact avatars, inline direct replies, and a one-tap **Dismiss / Hide (`✕`)** button on every notification card and stacked mini-card. **Anti-spam burst protection:** when one app sends multiple messages in a row, only the first pops open automatically — rapid follow-ups stay compact inside the pill.
- **Now Playing Media** — Monitors any active `MediaSession` (Spotify, YouTube Music, JioSaavn, podcasts, video apps) with album art, adaptive vivid accent color, and playback controls. Paused media lingers for 60 seconds.
- **Incoming & Ongoing Calls** — Works with Phone, WhatsApp, Telegram, and other calling apps. Includes caller avatar, live duration timer, and **Answer / Decline / End** buttons. Always bypasses anti-spam.
- **Timers & Stopwatches** — Shows live countdowns and stopwatches from your clock app or the built-in island timers (with vibration alert, **+1 min**, **Repeat**, and **Dismiss**).
- **Turn-by-Turn Navigation** — Ongoing navigation alerts stay accessible right at the top of the screen.
- **Downloads, Deliveries & Uploads** — Displays determinate and indeterminate progress bars live.
- **Live Scores, Rides & Live Updates** — Supports Android 16 promoted ongoing Live Updates plus popular apps including Cricbuzz, ESPNcricinfo, ESPN, OneFootball, Google Sports, Uber, Ola, Zomato, Swiggy, Blinkit, Zepto, and Rapido.
- **Payment Confirmations** — Compact tap-to-pay and UPI confirmation pills showing the extracted amount (Google Wallet, Google Pay, PhonePe, Paytm, BHIM, CRED, Mi Pay).
- **Screen & Voice Recording** — Red **`REC`** pill with a live timer that counts strictly while actively recording.
- **All Other Notifications** — Optional toggle to route every other standard notification through the island.

---

### Two Side Bubbles & Stacked Cards
- Keep multiple live activities visible at once without losing track of any of them.
- **Middle pill:** primary activity. **Right bubble:** 2nd activity. **Left bubble:** 3rd activity (with a **`+N` badge** on the right bubble when 4+ activities run simultaneously).
- **Tap either bubble** to swap it straight into the middle pill; **swipe left/right** on the pill to cycle through every active item; **long-press either bubble** for the full activity list.
- **Stacked cards:** when an expanded card is open and other activities are running, compact mini-cards appear neatly below it for one-tap switching.
- Urgent new events (such as incoming calls) automatically take priority.

---

### System & Connectivity Glimpses
- **Camera Lens Glow Ray** — A sleek one-shot ray of light sweeps around the front camera lens whenever an app opens the camera.
- **Volume Change Pill** — Compact live volume bar around the camera cutout for Media, Ring, Alarm, and Call volume changes.
- **Battery** — Low-battery warnings (`≤ 20%`).
- **Audio & Focus** — Ringer mode switches (*Silent*, *Vibrate*, *Ring*) and *Do Not Disturb* status.
- **Bluetooth & Headphones** — Device connection alerts with battery percentage readout (including delayed earbud battery updates) and wired headphone detection.
- **Connectivity** — *No internet* / *Back online* alerts, Airplane mode status, NFC on/off glimpses, and a Realme/ColorOS-inspired **Personal Hotspot** pill (expands with a big popup on enable, then shrinks around the camera as an animated **router antenna** with live connected-device count; tap to view connected devices and open Hotspot Settings).
- **Flashlight** — Live active pill with a one-tap **Turn off** control.
- **Face ID Unlock Animation** — Apple Face ID-style rounded brackets and smiling face glyph that smoothly morphs into an emerald-green circle and animated checkmark inside a softly glowing pill (toggleable).
- **Privacy Indicators** — Colored in-use dots inside the island whenever the **camera** (green) or **microphone** (amber) is active.

---

### Idle Info Pill
Choose how the island behaves when nothing is running (**Settings → Look and fit → When idle**):
- **Info Pill** — Display two glanceable items on either side of the camera cutout:
  - **Time** (12h / 24h)
  - **Battery** (with green bolt when charging, red warning at `≤ 15%`)
  - **Date** (weekday + day)
  - **Next Alarm**
  - **Unread Notifications** count (capped at `99+`)
  - **Network** status (Wi-Fi / Mobile data / Offline)
  - **Nothing**
- **Camera Only** — Shrinks cleanly to your front camera hole (invisible at rest).
- **Hidden** — Completely hides the overlay when idle.

---

### Encrypted On-Device Notification Inbox
- Keeps a local history of received notifications (up to 2,000 entries, configurable retention from 1–30 days).
- **AES-256-GCM encryption** with a hardware-backed key stored in the **Android Keystore** — keys never leave your device, and uninstalling destroys them.
- **Instant search** across all saved notifications.
- **Smart filter chips:** `All` · `Unread` · `Messages` · `Payments` · `OTPs`.
- **Automatic OTP detection** (4–8 digit verification codes) with quick copy.
- **Day-grouped timeline** (*Today*, *Yesterday*, date headers) with unread indicator dots.
- Swipe left or right to delete individual items, tap to jump straight to the original notification/app, long-press to copy (or copy OTP), **Mark all read**, and **Clear all**.
- Open from the **Island** tab, by swiping down on the empty island, via the Inbox tool, or using the app icon launcher shortcut.

---

### Customisable Paged Island Tools (28 Built-in + Any App)
Long-press the empty island to launch your personal quick-action dock (3–8 tools per page, swipe sideways for more pages):

| Category | Built-in Tools |
|---|---|
| **Everyday** | Flashlight · Screenshot · Pin note · Inbox · Copy OTP · Catch me up |
| **Timers** | Timer 1m · Timer 3m · Timer 5m · Timer 10m · Focus 25m · Timer… (custom) · Stopwatch |
| **Media** | Play / pause · Next track · Previous |
| **Sound** | Volume · Ring / vibrate · Do Not Disturb *(optional DND access)* |
| **Connectivity** | Internet · Bluetooth · NFC |
| **System** | Lock screen · Power menu · Recent apps · Split screen · Notifications shade · Quick settings |

- **Add any installed app** as a launcher tile inside your island tools.
- **Pinned Notes:** Pin quick text reminders (e.g., gate numbers, tasks) directly to the island with **Copy**, **Edit**, and **Unpin** actions.
- Reorder, add, remove, or reset tools anytime from **Settings → Island tools**.

---

### Themes, Appearance & Camera Calibration
- **7 Built-in Themes:** *iPhone Black*, *iPhone Glass*, *Light*, *Rose*, *Ocean*, *Lavender*, and *Graphite*.
- **Full Geometry Controls:**
  - Width (`60%–180%`)
  - Height (`40%–150%`)
  - Corner roundness (`0%–100%`)
  - Background opacity (`20%–100%`)
  - Animation speed (`50%–200%`)
  - Glow outline matching the active app's accent color
- **Pop-up Sizing:** Choose *Narrow*, *Standard*, or *Wide* expanded cards, plus a **Larger text in pop-ups** accessibility toggle.
- **Camera Hole Calibration:** Turn on **Calibrate** (highlights resting pill in red) and dial in **Camera hole size** (`-20` to `+30 px`), **Move sideways** (`-60` to `+60 dp`), and **Move down** (`-20` to `+40 dp`). Reset anytime in one tap.

---

### Behaviour, Privacy & Duplicate Pop-Up Controls
- **Tap & Expand:** Toggle *Tap to preview* vs. opening the app directly, toggle *Pop open for new messages and calls*, customize **Preview time** (`2–10 s`), and enable/disable **Haptic feedback**.
- **Smart Hiding:** Hide message text on the lock screen, hide an app's activity while that app is open in the foreground, hide in landscape, or hide in full-screen apps *(experimental)*.
- **Per-App Control:** Allow or block individual apps from appearing in the island (apps still notify normally).
- **Duplicate Pop-Up Controls:**
  - Quick shortcut to turn off system *Pop-up / Floating notifications* per app.
  - One-tap copy of the global ADB command (`adb shell settings put global heads_up_notifications_enabled 0`).
  - Opt-in **Move notifications into the island** mode to remove selected apps' banners from the shade while keeping them in the island and Inbox (calls and ongoing notifications are never moved).

---

### Clean 3-Tab App, Tile & Diagnostics
- **3-Tab Navigation:** `Island` · `What shows` · `Settings`, featuring a live island preview and unread Inbox badge.
- **Quick Settings Tile:** Add the **Dynamic Island** tile to Android's Quick Settings shade to toggle the island on/off from anywhere.
- **Built-in "Try it" Playground:** Test *Message*, *Incoming call*, *Download*, *10 s timer*, *Stopwatch*, *Charging*, *Payment*, *Earbuds*, *Live score*, *Screen recording*, *Unlock*, *Three at once*, and *Clear* instantly.
- **Guided Setup & Keep Running:** Onboarding checklist for permissions and battery-optimization guidance.
- **Diagnostics Page:** Inspect Accessibility status, Notification Listener status, overlay attachment, active mode, geometry, running activities, and copy a full report in one tap.

---

## Gestures

| Where | Gesture | Action |
|---|---|---|
| **Active activity** | Tap | Preview card (or open app directly) |
| **Active activity** | Long-press or swipe down | Expand full card / media controls |
| **Active activity** | Swipe up or sideways | Shrink back to compact pill |
| **Side bubble** | Tap | Switch between running activities |
| **Side bubble** | Long-press | View all active items |
| **Empty island** | Long-press | Open paged Island tools (swipe sideways for more pages) |
| **Empty island** | Swipe down | Open encrypted Notification Inbox |
| **Empty island** | Tap | Restore shrunk activities |

---

## Privacy & Permissions

HyperNotch is designed to stay completely private and offline:
- **No `INTERNET` permission** — the app physically cannot connect to the internet.
- **No ads, analytics, crash trackers, or telemetry.**
- **Cloud backups disabled** (`android:allowBackup="false"`).
- **Local-only AES-256-GCM encryption** for the Notification Inbox via Android Keystore.

| Permission / Access | Purpose |
|---|---|
| Accessibility Service | Draws the overlay around the camera cutout and hides an app's own activity while it's open (does not read screen content). |
| Notification Access | Reads notifications, active media sessions, and ongoing activities to display them in the island and Inbox. |
| `VIBRATE` | Haptic feedback and timer completion alerts. |
| `BLUETOOTH_CONNECT` | Shows Bluetooth device names and battery levels on connection. |
| `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE` | Powers offline / back-online and hotspot glimpses. |
| `ACCESS_NOTIFICATION_POLICY` *(optional)* | Used only if you enable the Do Not Disturb tool. |

See [PRIVACY.md](PRIVACY.md) for the full privacy policy.

---

## Building from Source

Requires **JDK 17** and the Android SDK (API 35).

```bash
./gradlew :app:assembleRelease
```

The compiled APK will be generated at `app/build/outputs/apk/release/`.

---

## License

Released under the [MIT License](LICENSE).
