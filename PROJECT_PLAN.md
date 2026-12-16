# CITG Guest Welcome TV Platform — Project Plan

Single source of truth for building the guest welcome TV app. Written from the planning session
(proposal deck review, hardware testing, app spec, approved UI design). Online copy of the spec:
https://claude.ai/artifact/S9WENC2wWGzhpgAMxmSjqf

---

## 1. What we are building

A small Android box behind each room TV (plugged into HDMI) runs a native app that:

- shows a **personalised welcome** while the room is occupied,
- opens the **YouTube** and **Netflix** apps already installed on the box,
- shows **Hotel Info** (dining, pool & gym, spa, check-out, room service, front desk),
- shows a **Dining** QR code on Welcome, opposite the message, with the restaurant hours: guests scan it to order
  from the branch's online ordering site on the guest's phone,
- returns to a **standard Vacant screen** at checkout, clearing all guest data and streaming sign-ins.

The hotel TVs are **non-smart**; they only display the box's HDMI picture.

**Not in version 1:** the guest's bill (folio) on the TV (removed Dec 2026: no longer needed), other streaming apps, room service ordering,
live TV channels, any direct box → Hotelogix connection.

---

## 2. Architecture

```
Hotelogix PMS API ──► CITG server (dining system's server, hotel_system DB)
                         │  /api/tv/*  (HTTPS, JSON, device token)
                         ▼
               Android box (Kotlin app) ──HDMI──► room TV
```

- **Hotelogix API** is called by the **server only**. Hotelogix credentials never go on a box.
  - Hotelogix gives only: hotel ID, hotel name, guest name, room number and check-in/check-out
    (date and time) (confirmed 2026-12-07). So:
    - the hotel name on the TV is typed by staff on Hotel Content (the front desk API sends no hotel name; the
      read-only Hotelogix name and its column were removed 2026-12-16);
    - date of birth: **updated 2026-12-09**, Hotelogix's guest record has `dob` (and mobile and
      email, which we never store). The birthday greeting starts by itself on the guest's birthday
      (only the month and day are kept, `T_GuestStay.BirthMonthDay`, `tv/sql/010`); staff can still
      switch it on for any day, or off, on Rooms. See `server-api/hotelogix-guest.md`;
    - rooms arrive only with guest stays (no full room list): there is no room table, a room is
      the room number on a box or a stay; staff type a new one while putting a box in it.
  - The logo and welcome message are built into the app (one logo for every branch). The hotel
    photo is uploaded per branch on Hotel Content (added 2026-12-07); a branch with none shows the
    app's built-in photo, picked by the hotel ID (Makati has its own, the rest show the Cebu
    tower); the guest's
    check-out shows on Hotel Info as their own Check-out tile.
  - Use webhooks if Hotelogix offers them; otherwise poll.
  - If the dining system already connects to Hotelogix, reuse that connection.
  - **Stay watch** (built 2026-12-11, asked by the head dev): the API's program saves the stays in
    `T_GuestStay`; the service `tv-stay-watch` (`python manage.py tv_watch_stays`,
    `tv/deploy/tv-stay-watch.service`) looks at that table every minute and tells each TV when its
    guest arrived (Welcome), left (Vacant, YouTube and Netflix wiped) or changed (name, dates,
    birthday). It remembers what each TV was told in `M_TVBox.StayKey` (`tv/sql/012`), so a restart
    misses nothing. The API's rows need the room number exactly as on TV Boxes ("011", not "11"),
    `PMBranchID`, a check-out, and status Checked In (SSI) while the guest is in; any other status,
    a deleted row or an inactive row means the guest has gone.
- **Server and DB:** same cloud server and database as the CITG dining system.
  - Since 2026-12-09 the Dining system uses `hotel_system` (the head dev copied the Dining tables
    into it; the old `dining` DB is still on production). The Guest TV code has its own connection
    `guest_tv`, also `hotel_system`. TV data is
    in her `M_TVBox`, `T_GuestStay`, `M_WelcomeMessage` and our `M_TVHotelContent`,
    `M_TVInfoTile`, `T_TVEventLog` (`tv/sql/008_hotel_system_guest_tv.sql`).
  - The TV API uses its own DB user limited to those tables.
  - Boxes never touch the DB.
  - State checks: one per room every 10 s (500 rooms ≈ 50 req/s), so answer from a cache.
- **Boxes** sit on a dedicated TV VLAN per hotel, outbound HTTPS only, no inbound access.

Why the app must not call Hotelogix directly: credentials would be on every box, any box could
read any guest, the privacy fallback is harder, and an API change would mean updating every TV.

---

## 3. Hardware decisions so far

| Box | Status | Notes |
|---|---|---|
| **HK1 X4** (Amlogic S905X4, Android 11, 4 GB/64 GB, gigabit LAN, HDMI 2.1 + CEC, AV out) | **Development and pilot box** | ~₱2,813. Not Google- or Netflix-certified: YouTube usually works, Netflix won't play properly. No firmware updates. |
| **MXQ Pro "5G 4K"** (tested) | **Rejected** | Reports "Android 12.1" but is really **Android 7.1** (security patch April 2017, kernel 3.10.104, build RK18 = old Rockchip). Below the app's Android 9 minimum. Slow (YouTube took minutes to load). Possible malware risk: keep it off the office network. |
| **Xiaomi TV Box S (3rd Gen)** | Option if Netflix is required | ~₱3,599, Google TV, Netflix and YouTube certified, HDMI 2.1. **No LAN port:** Wi-Fi or USB-to-LAN adapter (test first). |
| **Nvidia Shield TV Pro** | Option if Netflix + built-in LAN required | ~₱17,700 imported (US$299 after Oct 2026 price rise), gigabit LAN, Android 11, often out of stock, 2019 hardware. |

Final rollout box: choose after the one-room pilot. If Netflix is offered, it must be Netflix-certified.

---

## 4. Screens and behaviour

### Screen flow
```
Vacant ──guest checks in──► Welcome ──Hotel Info──► Hotel Info
   ▲                           │  ▲                   │
   └─checkout / no server 30s──┘  └────Back or Home───┘
Welcome ──YouTube / Netflix──► installed app ──Home──► Welcome
```
The **server** decides Vacant vs Welcome. The remote only moves between Welcome, Hotel Info,
Language, YouTube and Netflix; Wi-Fi and Language open over Welcome without leaving it. Changing screen is a short fade (0.32 s, with a
slight slide for Hotel Info); check-in, check-out and outages fade more slowly (0.6 s).

### Screens
| Screen | When | Shows | Buttons |
|---|---|---|---|
| Welcome | Occupied | Logo corner, clock + date, "Good evening" (time-of-day), "Welcome, *[guest name]*", red accent line, "We're delighted to have you with us.", hotel photo, the guest Wi-Fi as a QR code opposite the message (no name or password written out) | Netflix (where Dining was), YouTube, Hotel Info, Language |
| Welcome on a birthday | Occupied, and it is the guest's birthday from Hotelogix's `dob` (unless staff switched it off on Rooms), or staff switched on "Birthday Today" for the room (`birthday: true` on `/guest`, that day only) | As Welcome, but "Welcome" as the small line, the hotel's birthday title and message from Hotel Content in English (M_WelcomeMessage type MTB, `{GuestName}` = the name staff typed, else the guest name, italic in the title), else the built-in "Happy Birthday, *[name]*" and message (always in other languages), and confetti falling behind the text. Never on Vacant or during an outage | As Welcome |
| Welcome with the hotel's messages | Occupied, guest using English, and the hotel switched them on (Hotel Content > Welcome Messages, the head dev's `M_WelcomeMessage`) | The Welcome message's title as the big line ("Welcome, *{GuestName}*") and its text, for its hours after check-in; the Check-out Reminder's title as the small line and its text, for its hours before check-out. Only `{GuestName}` is filled in: never the room number or stay dates. Other languages: the app's own welcome, and its own reminder text | As Welcome |
| Vacant | Vacant or status unknown | Logo corner, clock + date, "Welcome to *Crown Regency*", hotel photo | YouTube, Netflix, Hotel Info, Language (as on Welcome; the language chips were dropped on 2026-12-07) |
| Wi-Fi on Welcome | When the hotel has set a guest Wi-Fi | Since 2026-12-16 (user): a QR code that joins the guest Wi-Fi, opposite the welcome message, lined up with the clock and buttons on the right, its bottom in line with the message's. Under it, centred: a short red line, "WI-FI" (the welcome message's font and colour, Inter SemiBold 13, light grey, capitals) and "Scan to connect", both in the guest's language. The network name and password are not written on the screen. Nothing to press. This spot was Dining's "Order Food" code (2026-12-09 to 2026-12-16), which moved into Hotel Info's Dining tile | — |
| Hotel Info | From Welcome/Vacant | 6 tiles: Dining, Pool & Gym, Spa, Check-out, Room service, Front desk (content per hotel from dashboard; the Check-out tile is the guest's own check-out date and time from Hotelogix, made by the app, only while the room is occupied). The Dining tile also carries the "Order Food" QR code to the branch's ordering site (since 2026-12-16). No Wi-Fi tile: Welcome already shows its QR code | Back |
| Language list | Guest presses Language on Welcome | Opens over Welcome (no new screen), above the Language button: "Choose your language" (shown in the language under focus), each language by its own name plus its name in the current language, the one in use ticked. OK switches the whole app at once and closes the list; Back closes it unchanged. Goes back to English at check-out | — |

**Do not show** the room number, stay dates or "Dial 0" lines on Welcome.

### Remote keys
| Key | Action |
|---|---|
| ◀ ▶ | Move between buttons; on Welcome and Vacant the row goes round (▶ on the last button goes to the first, ◀ on the first to the last) |
| ▲ ▼ | Move between rows |
| OK / Enter | Open focused item |
| Back / Esc | Back one screen (does nothing on Welcome/Vacant) |
| Home | Back to Welcome/Vacant (app is the home screen) |

Focus starts on the first button of each screen and must never be lost.

---

## 5. Visual design (approved)

Reference file: `docs/design/screens.html` (1 Welcome, 2 Vacant, 3 Hotel Info), sample data
only.

| Element | Value |
|---|---|
| Background | Charcoal `#0E0E10`; cards `#1C1C1F` at 80% opacity; borders white 13% |
| Brand red | `#D2232A`: focused button, accent line (Hotel Info tiles take no focus since 2026-12-10), room-free UI accents |
| Soft red (small labels on dark) | `#FF6A6F` |
| Text | `#FFFFFF`; secondary `#C9C9CC`; hints `#8D8D93` |
| Logo corner | White at **90% opacity**, top-left, angled bottom edge (250×184 at 1280×720; 200×148 on sub-screens). Logo = transparent PNG. |
| Hotel photo | Top band on Welcome/Vacant/Hotel Info, darkened and fading into charcoal |
| Headings | **Playfair Display** (guest name and "Crown Regency" in italic) |
| Body | **Inter** |
| Corners | Buttons 16 px (Welcome/Vacant buttons were full capsules until 2026-12-11); cards 18–24 px |
| Buttons (Welcome, Vacant) | Design 5 "Red, refined" (picked 2026-12-10; options in docs/superpowers/button-options): thin outlined buttons with 16 px corners (white 12%), a line icon and the name, no second line; Language shows the current language on the right. Focused: flat brand red, white text; nothing lifts or glows. One red pill slides (0.28 s) from button to button as the focus moves; it fades out when the focus leaves the row |
| Welcome text block | Sits low, just above the button row |
| Hotel Info tiles | Design 15 "Divider" (picked 2026-12-11; options in docs/superpowers/tile-options): dark card, white 8% outline, small red label, the value, then the detail 24 px lower in grey `#A9A9AE` (the design's line between them was taken out the same day: the user didn't like it). At least 150 px tall; a tile grows for a two-line detail and its row stays level. View only. The Dining tile has a 96 px "Order Food" QR code on its right, the label in the tile's red label style under it, within the tile's usual height |
| Wi-Fi | Since 2026-12-16: a 150 px QR code opposite the message on Welcome (and on the standard screen during an outage), with a short red line, "WI-FI" and "Scan to connect" under it. Not focusable, no pop-up. The network name and password are no longer shown (the line under the clock's date and its QR pop-up were removed) |

Layout rules:
- Design at 1920×1080; it must also work at 1280×720.
- Keep 5% safe margin for TV overscan.
- Smallest text is 24 px at 1080p.
- Long names shrink to fit on one line.
- Amounts are formatted like `₱ 4,500.00`.

**Assets the hotel must supply:** official logo as a transparent PNG or SVG, and one photo per
property at least 1920×1080. The current logo and photo were cut from a small 1081×325 banner
and are placeholders only.

---

## 6. Server API (proposal — confirm with backend developer)

All calls over HTTPS with `Authorization: Bearer <device token>`. The server works out hotel and
room from the token; the app never sends a room number.

| Call | Purpose | When |
|---|---|---|
| `POST /api/tv/register` | The box adds itself (`BOX-<Android ID>` and its hotel ID) and gets its device token; that hotel's staff then assign it to a room in the dashboard | First start |
| `GET /api/tv/state` | `occupied`/`vacant` + `version` + `clear_apps` | Every 10 s |
| `GET /api/tv/content` | Hotel name, logo URL, photo URL, colours, messages per language, Hotel Info tiles | Start-up and when `version` changes |
| `GET /api/tv/guest` | Guest name, check-in and check-out (the check-out shows on Hotel Info only); `birthday` and `birthday_name` on the birthday day; `welcome` and `reminder` (the hotel's messages) while they show | When occupied and `version` changes |
| `POST /api/tv/heartbeat` | App version, the box's hotel-network IP (how staff find it in the dashboard), uptime, last error (no guest data) | Every 60 s |
| `POST /api/tv/cleared` | Confirms the checkout wipe finished, so the server can reset `clear_apps` | After a checkout wipe |

- `version` increases whenever anything for that room changes.
- `clear_apps: true` (set at checkout) → app clears guest data and YouTube/Netflix data, then confirms with `POST /api/tv/cleared`.
- Languages in `/content`: `languages` lists the codes the guest can pick, in order (empty = all the
  app has). `welcome_messages` holds the welcome line per language code, and each Hotel Info tile can
  carry `translations: { "<code>": { key, value, detail } }`; anything missing falls back to the
  English text. A tile with `"role": "dining"` also carries the "Order Food" QR code in Hotel Info
  (since 2026-12-16; it was beside the code on Welcome before). `dining_url` is the branch's online ordering site
  (one per branch: CRHT Cebu and CRHT Makati each have their own; the dining system tells them apart with `?hotel=`, e.g. `https://dining.crownregency.online/?hotel=85` for CRHT), shown as a QR code in
  Hotel Info's Dining tile (none without a Dining tile); only `http(s)://` addresses are used. Staff set it on the
  Dining tile in the dashboard's Hotel Info Tiles (it was on Hotel Content until 2026-12-16). See `mock-api/content.json`.
- Guest Wi-Fi in `/content`: `wifi: { ssid, password, security, hidden }`, set per hotel in the
  dashboard. `security` is `WPA` (WPA/WPA2/WPA3), `WEP` or `nopass`. The app builds the standard
  `WIFI:T:WPA;S:…;P:…;;` QR code from it, shown opposite the message on Welcome (and on the
  standard screen during an outage); no `wifi` or a blank `ssid` hides it.

Mock responses for development are in `mock-api/`.

---

## 7. Device behaviour

- **Start-up:** the app is the home app and opens on every power-up. Show Vacant first, switch when the server answers. Target: visible within 90 s of power returning.
  - The app also opens itself at boot and, during the first minute, comes back to the front if the box's own launcher covers it. It stops once the guest presses a key in it.
  - Android 10+ only lets it open itself if it may "display over other apps"; that is granted once at setup (section 11).
- **Polling:** state every 10 s in a foreground service; heartbeat every 60 s.
- **Offline guest (head dev's rule, 2026-12-15):** guest data must not disappear in any downtime. The last guest the server confirmed is kept on the box, encrypted (GuestStore), and shown while the server can't be reached: after 3 failed state checks (~30 s), after a restart with no server, and when only the guest download fails. It is dropped the moment the server says vacant or checked out, at midnight after the check-out date (the check-out time isn't the limit, so a late check-out during an outage keeps the Welcome screen), and after 48 h with no confirmation.
- **Outages (standard screens):** the screens never look broken when the server can't be reached.
  - Hotel content comes in three layers: live from the server; the last good copy saved on the
    box (hotel name, logo, photo, welcome text, Hotel Info, Wi-Fi, languages; never the guest's
    name); and the app's built-in standard content (Crown Regency name, logo and photo,
    the app's own text) for a box that has never reached the server.
  - The logo and photo are downloaded to the box. One is fetched again only when its URL changes,
    so a replaced image must get a new URL. (The logo is always the built-in one. The photo is
    sent as `photo_url` once a hotel uploads one on Hotel Content; every upload gets a new URL.)
  - Server down for ~30 s with a guest saved (see Offline guest): the Welcome screen stays.
  - Server down for ~30 s with no saved guest: the **standard screen** is the Vacant layout with
    the saved content, plus the Wi-Fi QR code opposite the message. No guest name.
    Its buttons are Vacant's: YouTube, Netflix, Hotel Info, Language.
    Back to Welcome within ~10 s of the server answering.
  - No network at all: YouTube and Netflix show "… isn't available right now" instead of opening.
  - Hotel Info is hidden while there are no tiles (a box on the built-in content).
  - The clock and date are hidden while the box's time is before 1 Jan 2026 (a box with no clock
    battery after a power cut with no internet). They appear once the box sets its time.
  - No warning banner for guests; staff see offline boxes in the dashboard (missing heartbeats).
  - Polls are spread by up to ±1 s (and a random 0–2 s start) so 500 rooms don't all ask at once
    when the server comes back.
  - To test: create an empty `mock-api/DOWN` file (every request gets 503); delete it to recover.
- **Checkout:**
  1. Remove the guest's name.
  2. Clear the YouTube and Netflix apps' data (needs device owner).
  3. Confirm to the server.
- **Streaming apps:** open the installed app.
  - YouTube: `com.google.android.youtube.tv`, else `com.google.android.youtube`.
  - Netflix: `com.netflix.ninja`, else `com.netflix.mediaclient`.
  - Hide a button if its app is missing.
  - Home always returns to our app.
- **Kiosk:** Android Enterprise device owner. Only our app, YouTube and Netflix reachable; Settings behind a staff PIN; no screensaver/sleep on Welcome and Vacant.
- **Updates (App Updates page, built 2026-12-11):** staff upload a release APK, try it on one box, then
  send it to all boxes of the hotel. `/state` carries `app_update`; the box downloads it, checks size,
  SHA-256, package, a higher versionCode and the same signing key, and installs it silently (device
  owner) once nobody has pressed a key for 5 minutes, then opens itself again. Problems show on the
  page (sent as the heartbeat's `last_error`, "Update ..."). Test builds can only be tried on one box;
  the demo build is refused. Tables: `M_TVAppRelease`, `AppReleaseID` on `M_TVHotelContent` and
  `M_TVBox` (`tv/sql/013`).
- **Optional:** HDMI-CEC to turn the TV on and switch to the box input.

## 8. Security and privacy
- HTTPS only; reject invalid certificates.
- One token per box; revocable in the dashboard.
- Guest data on the box: name and stay dates, in memory and, for outages, encrypted on the box (Android Keystore) under the Offline guest limits in section 7.
- Turn off ADB on installed boxes.
- Logs contain no guest data.
- Follow the Philippine Data Privacy Act.

---

## 9. Tech stack

| Part | Choice |
|---|---|
| Language | Kotlin |
| IDE / build | Android Studio, Gradle Kotlin DSL, signed release APK |
| UI | Jetpack Compose for TV (`androidx.tv:tv-material`) |
| Structure | Single app module, MVVM (ViewModel + StateFlow) per screen |
| Network | Retrofit + OkHttp + kotlinx.serialization |
| Background | Coroutines in a foreground service |
| Images | Coil (disk cache for logo and photo) |
| Storage | DataStore; device token encrypted with Android Keystore |
| Lock-down | DevicePolicyManager (device owner) |
| Self-update | PackageInstaller (silent as device owner) |
| Min / target | minSdk 28 (Android 9), target Android 11+ |
| Server side | New `/api/tv/*` on the dining server, **same language as the dining backend (TBD)** |

Why native Kotlin: smooth on cheap boxes, proper remote/focus handling, and the only option with
full device-owner control. Flutter or React Native would still need Kotlin for those parts, and a
WebView is slow and can't lock the box.

---

## 10. Project folders

```
welcome_tv_platform/
├── android-app/          Android Studio project (package com.citg.welcome)
│   └── app/src/main/java/com/citg/welcome/
│       ├── data/api        Retrofit interface (/state, /content, /guest, /heartbeat)
│       ├── data/model      TvState, Content, Guest
│       ├── data/repo       TvRepository
│       ├── ui/theme        colours, fonts, shapes (section 5)
│       ├── ui/components   MenuButton, LogoCorner, Clock, InfoTile
│       ├── ui/screens      welcome/, vacant/, info/
│       ├── service         StatePollingService
│       ├── device          AdminReceiver, BootReceiver, StreamingAppCleaner
│       └── MainActivity.kt
├── server-api/           /api/tv/* endpoints for the dining server (stack TBD)
├── mock-api/             fake JSON responses for development
├── assets/logo, assets/photos
└── docs/                 this plan, design PNGs + screens.html
```

### Setup steps
1. Install Android Studio (SDK API 34+, Android TV system image), Git, and scrcpy/ADB.
2. New Project → **Television → Empty Activity**.
   - Name `CITG Welcome`, package `com.citg.welcome`.
   - Location `android-app/`, Kotlin, **minSdk 28**, Kotlin DSL.
3. Add dependencies (accept Android Studio's latest stable versions):
   - `tv-material`
   - `lifecycle-viewmodel-compose`
   - `retrofit`, `okhttp` + `logging-interceptor`
   - `kotlinx-serialization-json` + the Retrofit converter, plus the Kotlin serialization plugin
   - `coil-compose`
   - `datastore-preferences`
4. Fonts: put Playfair Display and Inter `.ttf` files in `res/font/` (lowercase file names with underscores).
5. Manifest:
   - Permissions `INTERNET`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, `SYSTEM_ALERT_WINDOW` (open itself after boot on Android 10+).
   - `MainActivity` with `HOME` + `DEFAULT` intent filter.
   - `AdminReceiver` with `res/xml/device_admin.xml`.
6. Mock API: in `mock-api/` run `node server.js` (port 8080; not `npx serve`, which only answers GET). Point the debug build at `http://<laptop-ip>:8080/`. Allow cleartext in a **debug-only** network security config.
7. Test box: turn on Developer options + USB/ADB debugging, run `adb connect <box-ip>:5555`, then Run from Android Studio.

### Build order
1. Theme (colours, fonts, logo corner)
2. Static screens with fake data (Welcome, Vacant, Hotel Info)
3. Remote navigation and focus on every screen
4. API client + polling against `mock-api` (auto-switch Welcome ↔ Vacant)
5. YouTube / Netflix buttons
6. Boot start, home app, offline → Vacant fallback
7. Device owner: lock-down, clear streaming apps at checkout, silent update (on a factory-reset box)

---

## 11. Installation on a box

**Script:** `tools/setup-box.ps1 -Ip <box-ip>` does the PC part of either setup: finds the adb port
(5555, 3222, or a scan of the box), waits for "Allow debugging", installs, turns off the box's own
launcher, allows opening after boot, and with `-DeviceOwner` sets device owner. `-Demo` installs the demo APK.

**Setup A — pilot only:**
1. Install the APK.
2. Set it as Home app: press Home, pick the app, then **Always**.
3. Let it open itself after boot (needed on Android 10+, harmless on older boxes):
   ```
   adb shell appops set com.citg.welcome SYSTEM_ALERT_WINDOW allow
   ```
   (Or Settings → Apps → Special app access → Display over other apps, where the box has it.)
   - Network adb may not be on port 5555. The pilot MXQ Pro (RK3128) uses **3222**: `adb connect <box-ip>:3222`.
     Accept "Allow debugging" on the TV; if no prompt shows, revoke authorizations and turn Internet Adb off and on.
4. If the box still opens its own launcher after a power cut, turn that launcher off (undo with `pm enable`):
   ```
   adb shell cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.HOME
   adb shell pm disable-user --user 0 <box launcher package>
   ```
   The pilot MXQ Pro needs this: its firmware opens `com.droidlogic.mboxlauncher` at boot and blocks
   other apps' boot start ("process is bad" in the log). With it off, our app is the only home app.
5. Open the app with the box's hotel ID: `adb shell am start -n com.citg.welcome/.MainActivity --ei hotel_id 85`
   (`setup-box.ps1 -HotelId 85` does this). The hotel ID is the branch's ID in the dining system,
   the number in its ordering link (`?hotel=85` = Crown Regency Hotel & Towers). Without it the box
   doesn't register.
6. In that hotel's TV Boxes page in the dashboard, find the box by its IP and pick its room.
7. Turn off sleep.
8. Test a power cut.

This setup can't lock Settings or clear sign-ins.

**Setup B — guest rooms:**
1. Factory reset; skip Google sign-in.
2. Set language, LAN and resolution only.
3. Turn on Developer options + USB debugging.
4. Run:
   ```
   adb connect <box-ip>:5555
   adb install citg-welcome.apk
   adb shell dpm set-device-owner com.citg.welcome/.device.AdminReceiver
   adb shell appops set com.citg.welcome SYSTEM_ALERT_WINDOW allow
   ```
   The `dpm` line must print `Success: Device owner set`.
5. Open the app with its hotel ID (`am start ... --ei hotel_id 85`, as in Setup A), then restart the box.
6. In that hotel's TV Boxes page in the dashboard, find the box by its IP and pick its room.
7. If YouTube or Netflix needs an update, sign in to Play Store with the **hotel** Google account.
8. Turn USB debugging off.
9. Test: power cut, check-in name, checkout clears name + sign-ins, guests can't open Settings.

For many rooms: write an installer script, label each box with its room, and record room / serial / IP / date in the dashboard.

Windows note: if PowerShell blocks `claude`/npm scripts, use `claude.cmd`, or run
`Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`.

---

## 12. Pilot acceptance tests (one room)
- [ ] Check-in in Hotelogix shows Welcome with the right name within 60 s
- [ ] Checkout returns to Vacant within 60 s and removes the name
- [ ] YouTube and Netflix sign-ins cleared after checkout
- [ ] Dining's QR code on Welcome, scanned with a phone from the bed, opens the branch's ordering site; its hours and a change in the dashboard show on the TV
- [ ] Hotel Info shows the guest's own check-out date and time; a late check-out set in Hotelogix shows within 60 s
- [ ] Room move: old room → Vacant, new room → Welcome
- [ ] Server unplugged with a guest in → the Welcome screen stays, also past the check-out time (until midnight)
- [ ] Server unplugged with no guest → standard screen within ~30 s, with the hotel photo, Hotel Info and Wi-Fi, no guest name
- [ ] Server unplugged, then box restarted → standard screen with the saved photo and Hotel Info (not a bare screen)
- [ ] Server back → Welcome with the guest's name within ~10 s
- [ ] Network cable out → YouTube/Netflix show "isn't available right now"; no wrong date on the clock after a power cut
- [ ] Power cut → app back by itself within 90 s, 5/5 times
- [ ] Everything works with the box remote; TV remote works where the TV supports CEC
- [ ] Guests can't reach Settings or other apps (except YouTube/Netflix)
- [ ] Runs 7 days without freezing, crashing or overheating
- [ ] Looks right at 720p and 1080p on the real hotel TV, nothing cut off

---

## 13. Open questions
- Hotelogix API: access and credentials per hotel? Webhooks or polling (how often)?
- Does Hotelogix's check-out carry a time, or only a date? (Date only: the Check-out tile shows the date alone, and the TV clears when that day is over.)
- Dining backend language and framework (decides the `server-api` stack).
- ~~Which languages version 1 needs.~~ The app ships English, Filipino, Chinese (Simplified),
  Japanese, Korean, Hindi, Spanish, French, German and Russian; each hotel picks which to offer.
  Translations are machine-quality: have a native speaker check each before rollout.
  Right-to-left languages (Arabic) need layout work first.
- Shared rooms and group bookings: whose name shows?
- Final rollout box (Netflix-certified if Netflix is offered).
- Do the hotel TVs support HDMI-CEC, and do they power on to the last HDMI input?
- Does Netflix allow use in our rooms under its hotel terms?
- Official logo file and high-resolution hotel photos from marketing.
