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
- [ ] Confirm the Hotelogix API exposes the **folio** (line items, payments, balance).
- [ ] Decide how the guest gets their **bill PIN** — printed on the key-card sleeve is
      the easiest.
- [ ] **Official logo** as a transparent PNG/SVG, and a **1920×1080 photo** per property.
- [ ] Which **language** the dining backend uses, so the `/api/tv/*` endpoints match it.

## Server

- [ ] Create the `tv_` tables (`server-api/db/schema.sql`) in the dining database.
- [ ] Create the restricted `citg_tv` database user.
- [ ] Implement the seven endpoints in `server-api/openapi.yaml`.
- [ ] Answer `/state` from a cache, not a query per poll — 500 rooms is ~50 req/s.
- [ ] Hotelogix sync job: check-in, check-out, room move, folio.
- [ ] Setup-code generation + device-token issuing in the CITG dashboard.
- [ ] PIN lockout: 5 failures in 10 minutes, counted server-side.

## TV app

- [ ] Point the release `API_BASE_URL` in `android-app/app/build.gradle.kts` at the real
      CITG host. (Debug already points at `mock-api`.)
- [ ] Drop the brand fonts into `android-app/app/src/main/res/font/` (see
      `android-app/FONTS.md`), then switch the two families in `ui/theme/Type.kt` off the
      system fallback.
- [ ] Language picker on the Welcome screen — the button is wired to nothing yet
      (the chips on Vacant do work).
- [ ] Translate `strings.xml`; the picker only changes the label today.
- [ ] Self-update: download the APK from the server, install via `PackageInstaller`
      as device owner.
- [ ] Lock task mode once device owner is set, so guests can't reach Settings.
- [ ] Send crash reports with the heartbeat (no guest data).
- [ ] Replace the placeholder launcher icon and TV banner.

## Pilot (one room)

- [ ] Check-in shows the right name within 60 seconds.
- [ ] Checkout returns to Vacant within 60 seconds and clears the name.
- [ ] YouTube and Netflix sign-ins cleared after checkout.
- [ ] Room move: old room clears, new room shows the welcome.
- [ ] Correct PIN shows the bill and it matches Hotelogix.
- [ ] 5 wrong PINs locks the bill.
- [ ] Bill and PIN return to Welcome after 3 minutes idle.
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
