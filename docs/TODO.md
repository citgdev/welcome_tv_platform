# What's next

The scaffold follows PROJECT_PLAN.md section 10. The five screens are written, the API
client and polling are wired, and `mock-api` drives all of it. Nothing talks to a real
CITG server yet, and the project has not been compiled — Android Studio and the SDK are
not installed on this machine.

**First run:** open `android-app/` in Android Studio, let it sync, then
`node mock-api/server.js` and Run. Expect to fix a version or an import or two on the
first build; the dependency versions in `gradle/libs.versions.toml` were pinned by hand.

## Blocked on someone else

- [ ] **Hotelogix API access** — credentials per property. Everything downstream waits
      on this (phase 1 in the proposal deck).
- [ ] Confirm Hotelogix offers **check-in / check-out webhooks**; if not, how often we
      may poll.
- [ ] **Official logo** as a transparent PNG/SVG, and a **1920×1080 photo** per property.
- [ ] Which **language** the dining backend uses, so the `/api/tv/*` endpoints match it.

## Server

- [x] Guest TV tables in `hotel_system` (head dev's `M_TVBox`, `T_GuestStay` + our `tv/sql/008`), local dev 2026-12-09.
- [ ] Run `008` on production `hotel_system`; ask the head dev to remove her test box/stay in room 101.
- [x] Welcome message + Check-out Reminder (her `M_WelcomeMessage`) on Hotel Content and the TV, 2026-12-09.
      Only {GuestName}: {RoomNo} / {CheckOutDate} refused (CLAUDE.md). WelcomeImage not used yet.
- [ ] Head dev: tell her {RoomNo} / {CheckOutDate} are refused; her prod rows 1-2 still have them, so the
      TVs skip those messages until staff fix them on Hotel Content. Ask what WelcomeImage is for.
- [x] Box name + MAC (her `M_TVBox.TVBoxName`, `MACAddress`) on TV Boxes, typed by staff, 2026-12-09.
- [x] TV Boxes: Removed filter + Restore, Added / Last change by whom (`AddedByUserID`, `UpdatedByUserID`), 2026-12-09.
- [x] TV Boxes: Remove replaced by Make inactive / Make active (power button, Inactive filter). An inactive box keeps its room, shows Vacant, stays inactive when restarted (head dev, 2026-12-15).
- [x] Guest Stays: Plan B for when the front desk API has a problem (head dev, 2026-12-15). Add Stay (room, guest, check-in, check-out), Edit and Check out a stay added by hand, Check out any checked-in stay. Stored in T_GuestStay as Checked In with ExternalStayID `MANUAL-...`. The API's stay for a room is shown first, and the stay watch ends the manual one once the API writes its own (same guest name: sign-ins kept).
- [x] Guest Stays page (read-only list of her `T_GuestStay`, status + room/name search), 2026-12-09.
- [ ] Run `tv/sql/009_guest_stays_page.sql` on production `profile_management`, then tick Guest Stays for the
      Guest TV groups in User Access > Assign Modules (done locally: copied from Rooms).
- [ ] Head dev: box adding, ExternalStayID.
- [ ] Create the restricted `citg_tv` database user.
- [ ] Implement the seven endpoints in `server-api/openapi.yaml`.
- [ ] Answer `/state` from a cache, not a query per poll — 500 rooms is ~50 req/s.
- [ ] Hotelogix guest record (`server-api/hotelogix-guest.md`): ask where the room number and times are,
      every `status` value, the `dob` format; head dev: `guestId` is text but `CustomerID` is BIGINT;
      birthday from `dob`: decided automatic + staff switch, built 2026-12-09.
- [x] Birthday message in her `M_WelcomeMessage` (new type MTB, `tv/sql/011`), set on Hotel Content with a title, 2026-12-09.
- [ ] Run `tv/sql/011_birthday_message.sql` on production `hotel_system` (adds MessageType MTB to `M_Reference`,
      copies each hotel's old birthday message); tell the head dev first. Until then the editor says "not available yet".
- [ ] Run `tv/sql/010_guest_birthday.sql` on production `hotel_system` (adds `BirthMonthDay`, `BirthdayAuto`
      to her `T_GuestStay`); tell the head dev first.
- [ ] Hotelogix sync job: check-in, check-out, room move. The receiving side is done
  (dining `tv/services.py`: `sync_stays`, `apply_stay`, `end_stay`; `manage.py tv_stay` to test a TV);
  only the call to Hotelogix is left, it needs API credentials.
- [ ] Setup-code generation + device-token issuing in the CITG dashboard.

## TV app

- [ ] Point the release `API_BASE_URL` in `android-app/app/build.gradle.kts` at the real
      CITG host. (Debug already points at `mock-api`.)
- [x] Brand fonts in `android-app/app/src/main/res/font/` (see `android-app/FONTS.md`).
- [ ] Language picker on the Welcome screen — the button is wired to nothing yet
      (the chips on Vacant do work).
- [ ] Translate `strings.xml`; the picker only changes the label today.
- [x] Birthday Welcome: greeting, message and confetti, 10 languages (2026-12-09, emulator).
- [ ] Birthday confetti on the MXQ Pro box: smooth while moving between buttons and opening
      Language, Dining and the Wi-Fi QR? Report stutter rather than hide it.
- [ ] Self-update: download the APK from the server, install via `PackageInstaller`
      as device owner.
- [ ] Lock task mode once device owner is set, so guests can't reach Settings.
- [ ] Send crash reports with the heartbeat (no guest data).
- [ ] Replace the placeholder launcher icon and TV banner.

## Later (decided to wait, 2026-12-09)

- [ ] **Room picked during box setup.** `setup-box.ps1 -Room 011` passes the room to the app; the box sends
      it on its first registration and the server puts it in that room (unless an active box is already
      there: then it waits on TV Boxes as today). The script prints the room at the end so IT can check it.
      Once per box (new, replaced or factory-reset box); a move is still done on TV Boxes. Saves staff
      finding each new box by IP on TV Boxes.
- [ ] **Setup without the room's TV.** The MXQ Pro's firmware already has adb on (USB, and network on port
      3222; `userdebug` build), but `ro.adb.secure = 1`: the first connection from a PC still needs
      "Allow USB debugging?" accepted on a screen, once per box. Options: a prep desk with one monitor in
      the IT office, or ask the supplier to pre-load the IT PC's adb key on a bulk order. To confirm:
      factory-reset one box and try to connect with only power and a network cable.

## Pilot (one room)

- [ ] Check-in shows the right name within 60 seconds.
- [ ] Checkout returns to Vacant within 60 seconds and clears the name.
- [ ] YouTube and Netflix sign-ins cleared after checkout.
- [ ] Room move: old room clears, new room shows the welcome.
- [ ] Server unplugged → Vacant within ~30 seconds.
- [ ] Power cut → app returns by itself within 90 seconds, 5 times out of 5.
- [ ] Works with the box remote; TV remote works where the TV supports HDMI-CEC.
- [ ] Guests can't reach Settings or other apps except YouTube / Netflix.
- [ ] Runs 7 days without freezing, crashing or overheating.
- [ ] Looks right at 720p and 1080p on the actual hotel TV, nothing cropped.

## Hardware note

The **MXQ Pro** test box reports "Android 12.1" but is really **Android 7.1** (security
patch April 2017, kernel 3.10). It is below this app's minimum of Android 9 and cannot
run it. Use the **HK1 X4** (Android 11, 4 GB, gigabit LAN) for development and the pilot.
If Netflix is offered to guests, the rollout box must be Netflix-certified — the HK1 X4
is not.
