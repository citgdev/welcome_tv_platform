# Guest TV — going live

How to put the Guest TV on the live system: the database, the API server, the back office, each
hotel's content, the TV app, and the boxes. Written 2026-12-11. Do the parts in order: each one
needs the one before.

Just the commands for later changes: [deploy-commands.md](deploy-commands.md).

| Part | What | Who | Status (2026-12-11, evening) |
|---|---|---|---|
| 0 | Merge the last code changes | You | Done (incl. App Updates: PRs #147, #124, #1) |
| 1 | Live database scripts | You (SQLyog) | Done, 008–013 |
| 2 | API server: pull, config, restart, stay watch | You (own account + sudo) | Done (at `f969380`; undo point `824e1d8`) |
| 3 | Back office pages and User Access | You | Pages live; tick **App Updates** for Technical + Dining Admin |
| 4 | Each hotel's content | Staff / you | Per hotel; fix Makati's street |
| 5 | TV app release build | You | 1.0.0 built and signed; **back up the key** |
| 6 | Install the boxes | You | Needs a box with Android 9+ (the MXQ Pro can't run the app) |
| 7 | Pilot tests | You | Not started |
| 8 | Guest stays from the front desk API | Whoever writes the API sync | Waiting for the API |

Addresses:
- API: `https://api-dining.clubultima.com` (server `167.71.206.101`, SSH port `49222`, code in
  `/var/www/one-system-project`, Python at `/home/citg/one_system_3_10/venv/bin/python`).
- Back office: `https://app-dining.crownregency.online` (auto-deployed from kwatro `main-crown`).
- Hotel IDs (branch IDs): 85 = Crown Regency Hotel & Towers (CRHT), 86 = CRSM, 87 = Makati (CRHM) on
  dev and live (Makati added on live 2026-12-11).

---

## Part 0 — Merge the last code changes

1. **Back office:** open the pull request `tv-wording-fixes` → **`main-crown`** in
   `428AM-Solution/kwatro-web-project` (GitHub suggests `development`; change it). Merge it.
2. **Server:** commit the stay watch (`tv/sql/012_stay_watch.sql`, `tv/deploy/tv-stay-watch.service`,
   `tv/management/commands/tv_watch_stays.py`, `tv/services.py`, `tv/models.py`) on a branch from
   `origin/main` of `crown-regency/one-system-project`, open a pull request into `main`, and merge it.
3. **TV app:** already pushed (`main` of `welcome_tv_platform`).

Part 2 pulls `main`, so the server gets the stay watch only after step 2 is merged.

---

## Part 1 — Live database (SQLyog, connection "Dining Prod DB")

Already done on 2026-12-10: 008, 010, 011 on `hotel_system`; 002, 006, 009 on `profile_management`.

**To do: `012_stay_watch.sql`** (adds `M_TVBox.StayKey`, which the stay watch needs).

1. Back up `hotel_system.M_TVBox` (right-click the table → Backup/Export → SQL dump), or the whole
   database as before.
2. Open `one-system-project/tv/sql/012_stay_watch.sql`, select the `hotel_system` database, run all
   of it (F9 / "Execute All"). It is safe to run twice.
3. The last query must show one row: `StayKey  varchar(80)  YES  NULL`.

Run 012 **before** the server pulls the new code (Part 2): the new code reads that column, and
the TVs would get errors without it.

**To do: `013_app_updates.sql`** (App Updates: adds the table `M_TVAppRelease`, the column
`AppReleaseID` on `M_TVHotelContent` and `M_TVBox`, and the page in `profile_management`).

1. Back up `hotel_system` and `profile_management.M_UserModule` as above.
2. Run all of `one-system-project/tv/sql/013_app_updates.sql` (it switches databases itself). Safe to
   run twice.
3. The last queries show the new table's columns, the two `AppReleaseID` columns and the
   **App Updates** row in `M_UserModule`.

Like 012, run it **before** the server pulls the App Updates code.

---

## Part 2 — API server (head dev, as root)

Your account `junior-dev-citg` can log in but **cannot write** to `/var/www/one-system-project`
and has no `sudo` (checked 2026-12-11). So either the head dev runs this part as root, or gives your
account write access first. Check with:

```bash
cd /var/www/one-system-project
for f in . .git config.json system_settings/wsgi.py; do if [ -w "$f" ]; then echo "CAN write:    $f"; else echo "CANNOT write: $f"; fi; done
```

### 2.1 Back up and pull

```bash
cd /var/www/one-system-project
cp config.json /root/config.json.bak-$(date +%Y%m%d)
git status -sb                       # expect: ## main...origin/main, nothing changed
git fetch origin main
git log --oneline HEAD..origin/main  # the Guest TV commits (#145 and the stay watch)
git diff --stat HEAD origin/main -- requirements.txt   # expect nothing: no pip install needed
git pull --ff-only origin main
```

If `git status` says "dubious ownership":
`git config --global --add safe.directory /var/www/one-system-project`.

### 2.2 Edit config.json

```bash
nano config.json
```

1. `INSTALLED_APPS`: add `"tv"`, e.g. `["pos", "dining", "msbc", "tv"]`.
2. `DATABASES`: add a `"guest_tv"` entry — an exact copy of the `"dining"` entry with
   `"NAME": "hotel_system"`.
3. Optional, for translating Hotel Info tiles into the guest's language: `"AZURE_TRANSLATOR_KEY"` and
   `"AZURE_TRANSLATOR_REGION"` (top level). Without them the tiles show in English. The Azure
   subscription must be upgraded to pay-as-you-go **by 2027-01-06** or the key stops working.

Check it and the app:

```bash
/home/citg/one_system_3_10/venv/bin/python -m json.tool config.json > /dev/null && echo "JSON OK"
/home/citg/one_system_3_10/venv/bin/python manage.py check     # "System check identified no issues"
```

### 2.3 Restart the API and check it

```bash
touch system_settings/wsgi.py        # Apache mod_wsgi reloads the app
curl -s https://api-dining.clubultima.com/api/tv/state; echo
```

Expected: `{"error":"unknown device token"}` (a JSON error, **not** a 404 page).

Photos uploaded on Hotel Content are saved under `assets/tv/photos` (owned by `www-data`) and
served at `https://api-dining.clubultima.com/assets/...`. After the first upload (Part 4), open
the photo's address in a browser to check Apache serves it over **https** (the TV app refuses http).

### 2.4 Install the stay watch service

```bash
cp /var/www/one-system-project/tv/deploy/tv-stay-watch.service /etc/systemd/system/
systemctl daemon-reload
systemctl enable --now tv-stay-watch
systemctl status tv-stay-watch       # "active (running)"
journalctl -u tv-stay-watch -n 20    # "Stay watch started: looking at the guest stays every 60 s."
```

It runs as `www-data` (the API's user). If it can't read `config.json` or the venv, change
`User=` in the file to the user that can, then `daemon-reload` and `restart`.

After any later `git pull`: `touch system_settings/wsgi.py` **and** `systemctl restart tv-stay-watch`.

App Updates saves the uploaded APKs under `assets/tv/apps` (next to `assets/tv/photos`, same owner)
and serves them at `https://api-dining.clubultima.com/assets/tv/apps/...`. An APK is about 5 MB; if
Apache or a proxy limits upload size, allow at least 50 MB for App Updates uploads
(the address ends in `/tv/branch/<branch>/app-updates/upload`).

### 2.5 Undo (if something goes wrong)

```bash
cd /var/www/one-system-project
systemctl disable --now tv-stay-watch
git reset --hard f667b0e             # where live was before the Guest TV pull
cp /root/config.json.bak-<date> config.json
touch system_settings/wsgi.py
```

---

## Part 3 — Back office

1. The pages deploy by themselves when `main-crown` changes (PR #122 is already there; merge
   `tv-wording-fixes` from Part 0). Open `https://app-dining.crownregency.online` and sign in.
2. **User Access → Assign Modules** (as an admin):
   - **Dining Guest TV Technical** and **Dining Admin**: module **Guest TV** with all 6 pages
     (Dashboard, Rooms, TV Boxes, Hotel Content, Hotel Info Tiles, Guest Stays) and, after 013,
     **App Updates** (technical staff only: it installs software on every TV).
   - **Dining Guest TV Staff**: Guest TV with the pages front desk staff need (e.g. Dashboard,
     Rooms, Guest Stays).
3. Sign out and in again: the Guest TV menu appears.
4. Open **TV Dashboard**: it should load (no error). Before Part 2 it can't: the API answers 404.

---

## Part 4 — Each hotel's content (back office, per branch)

Switch to the branch (branch switcher), then:

1. **Hotel Content**
   - **Hotel**: Hotel Name (read-only once the front desk system sends it), Brand Line (optional),
     and **Online Ordering Link**: the branch's ordering site, e.g.
     `https://dining.crownregency.online/?hotel=85` (the QR code on Welcome; empty = no QR code).
   - **Guest Wi-Fi**: network name and password (shown under the clock; OK shows a QR code).
   - **Guest Languages**: the languages the TV offers.
   - **Background Photo**: a wide (landscape) photo at least 1280 pixels wide.
   - **Welcome Messages** (Welcome and Check-out Reminder) and **Birthday Message**: only
     `{GuestName}` is allowed; never the room number or dates.
2. **Hotel Info Tiles**: Dining, Pool & Gym, Spa, Room service, Front desk… (the guest's Check-out
   tile is added by the TV itself). On the dining tile tick **"This is the Dining tile"**, so its
   hours show under the QR code on Welcome.
3. Check on a TV (Part 6) that everything shows, in English and one other language.

---

## Part 5 — TV app release build

The boxes in guest rooms must run a **release** build: it talks to the live API over HTTPS only.
The builds so far are debug/test builds.

### 5.1 Signing key (one time)

Android only installs an update signed with the **same key** as the installed app. Lose the key and
no box can be updated again without a factory reset; anyone with the key and its passwords could
make an "update" the boxes accept. So:

1. Make the key once. It asks for a password (type it twice) and a few name questions (anything,
   e.g. your company name); you type everything yourself:
   ```powershell
   New-Item -ItemType Directory -Force D:\keys
   ```
   ```powershell
   & "C:\Users\Junior Dev\.jdks\jbr-21.0.11\bin\keytool.exe" -genkeypair -v -keystore D:\keys\citg-welcome-release.jks -alias citg-welcome -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Copy `android-app\keystore.properties.example` to `android-app\keystore.properties` and fill in
   the two passwords (the same one twice, unless you chose two). Forward slashes in `storeFile`.
   This file is ignored by Git: never commit it, never paste it in chat.
3. Keep a copy of `citg-welcome-release.jks` and its password somewhere safe (the company's
   password manager), not only on your PC.

The release build uses the key by itself when `keystore.properties` is there, and stops with a
message when it isn't, so an unsigned APK can never be built by mistake.

### 5.2 Version

Raise `versionCode` (1 → 2, then +1 for every build you install) and `versionName` (e.g. 1.0.0) in
`android-app/app/build.gradle.kts`. A box won't install an APK whose versionCode is lower than the
one it has. TV Boxes shows each box's app version, so you can see which boxes are up to date.

### 5.3 Build

```powershell
cd D:\welcome_tv_platform\android-app
$env:JAVA_HOME = "C:\Users\Junior Dev\.jdks\jbr-21.0.11"
.\gradlew.bat assembleRelease "-PreleaseApiBaseUrl=https://api-dining.clubultima.com/api/tv/"
```

The APK is in `android-app\app\build\outputs\apk\release\`. Copy it to
`dist\CITG-Welcome-TV-<version>.apk`.

### 5.4 Test the release build first

The release build is shrunk (R8). On 2026-12-11 it was built, signed with a throwaway test key, and
started on the emulator: no crash, standard screen, the language list works. It could not be tried
against the live API yet (Part 2 not done). Once Part 2 is done, install your signed build on one
spare box and check: it registers, Welcome/Vacant switch, the photo and Hotel Info load, YouTube and
Netflix open. Only then install it in rooms. (An emulator or box with a test build needs that app
uninstalled first: the keys differ.)

---

## Part 6 — Install the boxes

Per box, from your PC on the same network as the box (full steps: PROJECT_PLAN.md section 11).

**Guest rooms (Setup B, device owner):**

1. Factory reset the box; skip Google sign-in. Set language, network, resolution only.
2. Developer options → USB debugging and network (Internet) adb on; restart the box.
3. Run (with the release APK and the box's hotel ID):
   ```powershell
   cd D:\welcome_tv_platform
   .\tools\setup-box.ps1 -Ip <box-ip> -HotelId 85 -DeviceOwner -Apk dist\CITG-Welcome-TV-<version>.apk
   ```
   Accept "Allow debugging" on the TV. The device owner step must say `Success` (or "Already").
4. Back office → **TV Boxes**: the box appears as **New** (find it by its IP). Pick its room.
5. If YouTube or Netflix needs an update: Play Store with the **hotel** Google account only.
6. Turn USB debugging off.
7. Power cut test: unplug, plug back in: the app opens by itself within 90 s.

**The Room 011 pilot box** has a debug (test) build, signed with another key. A release build won't
install over it, and a device owner app can't simply be removed: **factory reset it** and set it up
as above.

### 6.1 Updating the app later (no visit to the box)

Only boxes set up as **device owner** (step 3) can update themselves.

1. Raise `versionCode` (and `versionName`) in `android-app/app/build.gradle.kts`, build the release
   (Part 5.3) and copy it to `dist\`.
2. Back office → **App Updates** → **Upload version**. The page refuses the demo build, a file that
   isn't the app, and a versionCode already uploaded. A test (debug) build can only be tried.
3. **Try on one box** (a box in an empty room or the pilot room). Within a minute it downloads the
   version; it installs it after 5 minutes with no remote key pressed, and opens itself again.
   The box's row turns **Up to date**.
4. **Send to all boxes**: every box of the hotel does the same. Boxes that are in use wait.
5. A box that can't take it shows **Problem** with the reason (for example "signed with a different
   key", "this box isn't device owner"). **Stop sending** stops boxes that haven't installed yet;
   boxes never go back to an older version.

---

## Part 7 — Pilot tests (one room)

Until the front desk API is connected, make stays by hand on the server (head dev, root):

```bash
cd /var/www/one-system-project
/home/citg/one_system_3_10/venv/bin/python manage.py tv_stay 85 011 --guest "Test Guest" --check-out "2026-12-20 12:00"
/home/citg/one_system_3_10/venv/bin/python manage.py tv_stay 85 011 --end
```

Then go through PROJECT_PLAN.md section 12 (check-in name within 60 s, check-out → Vacant and
YouTube/Netflix signed out, server down → standard screen, power cut, remote only, no Settings,
7 days without freezing, 720p and 1080p).

---

## Part 8 — When the front desk API is ready

The API's program saves stays in `hotel_system.T_GuestStay`. The stay watch (Part 2.4) shows them on
the TVs within a minute. Each row needs:

- `PMBranchID` (the hotel), and `RoomNo` **exactly** as the box's room on TV Boxes (`011`, not `11`);
- `GuestFullName`, `CheckInDate`, `CheckOutDate` (a date with no time = leaves that day);
- `ReferenceStayStatusID` = Checked In (M_Reference group StayStatus, code `SSI`) while the guest is
  in; Checked Out (`SSO`), a deleted row or `ReferenceTableStatusID` 2 = the guest has gone;
- optionally `ExternalStayID` (the stay's ID in the front desk system) and `BirthMonthDay` (`MM-DD`).

Check it on a test room first: the TV Dashboard and Guest Stays pages show the stays, and
`journalctl -u tv-stay-watch -f` prints each room the watch tells (no guest names).

---

## Not built yet (planned, not needed for the pilot)

- A staff PIN to reach Settings on a box.
- Blocking a lost box's access (removing it on TV Boxes keeps its token working).
- Turning the TV on and to the box's input by HDMI-CEC (optional).
