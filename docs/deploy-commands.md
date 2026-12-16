# Guest TV — deployment commands

The commands for each kind of change, with no explanations. The reasons and first-time setup are in
[deploy-live.md](deploy-live.md). Written 2026-12-11.

- **Git** commands: Git Bash. **Build and box** commands: PowerShell. **Server** commands: over SSH.
- API: `https://api-dining.clubultima.com`. Back office: `https://app-dining.crownregency.online`.
- Hotel IDs: 85 = Crown Regency Hotel & Towers (CRHT), 86 = CRSM, 87 = Makati (CRHM).

| I changed… | Do |
|---|---|
| Hotel content, tiles, photos, rooms (back office) | Nothing: the TVs pick it up within a minute |
| The server (one-system-project, PR merged into `main`) | A (and its SQL first) |
| The back office (kwatro, PR merged into `main-crown`) | B |
| The TV app | C, then E |
| A new box to install | D |

---

## A. Live API server

1. If the change has a new SQL script (`tv/sql/0xx_*.sql`): back it up and run it **first** in
   SQLyog, connection "Dining Prod DB" (F9 = run all).
2. On the server:

```bash
ssh junior-dev-citg@167.71.206.101 -p 49222
cd /var/www/one-system-project
git status --short                 # only: ?? assets/branches/, ?? assets/tv/ and ?? nohup.out
git log --oneline -1               # write this commit down: it is your undo point
git fetch origin                   # username + a GitHub token; delete the token afterwards
git merge --ff-only origin/main
/home/citg/one_system_3_10/venv/bin/python manage.py check      # "no issues"
touch system_settings/wsgi.py
sudo systemctl restart tv-stay-watch
systemctl is-active tv-stay-watch                               # active
curl -s https://api-dining.clubultima.com/api/tv/state; echo    # {"error":"unknown device token"}
```

If `config.json` has to change (rare), back it up before editing it:

```bash
sudo cp config.json /root/config.json.bak-$(date +%Y%m%d)
```

**Undo:**

```bash
git reset --hard <undo point>
touch system_settings/wsgi.py
sudo systemctl restart tv-stay-watch
```

---

## B. Back office

No commands: merging the PR into `main-crown` deploys the back office by itself.

For a **new page**: run its SQL on live (A, step 1), then **User Access → Assign Modules** → tick the
page for the groups that need it → sign out and in again.

---

## C. New TV app version

1. Commit the code changes first (or merge their PR), so the build matches what is in Git.
2. In `android-app/app/build.gradle.kts`: `versionCode` + 1 and a new `versionName`
   (e.g. `versionCode = 3`, `versionName = "1.0.1"`).
3. Build (PowerShell):

```powershell
cd D:\welcome_tv_platform\android-app
$env:JAVA_HOME = "C:\Users\Junior Dev\.jdks\jbr-21.0.11"
.\gradlew.bat assembleRelease "-PreleaseApiBaseUrl=https://api-dining.clubultima.com/api/tv/"
Copy-Item app\build\outputs\apk\release\app-release.apk ..\dist\CITG-Welcome-TV-1.0.1.apk
```

4. Check it is signed with the hotel key: the `SHA-256 digest` line must start with `724505b6`.

```powershell
& C:\Android\Sdk\build-tools\36.0.0\apksigner.bat verify --print-certs ..\dist\CITG-Welcome-TV-1.0.1.apk
```

5. Commit the version change and mark it with a tag, so you always know which code is in which APK
   (Git Bash; use your version numbers):

```bash
cd /d/welcome_tv_platform
git switch main
git pull
git add android-app/app/build.gradle.kts
git commit -m "TV app: version 1.0.1 (versionCode 3)"
git tag v1.0.1
git push origin main v1.0.1
```

The APK itself is never committed (`*.apk` is ignored): keep the `dist\` copies.

---

## D. Install a new box

Factory reset the box, skip Google sign-in, set language/network/resolution, turn on USB debugging
and network (Internet) adb, restart it. The box must run **Android 9 or newer** (the MXQ Pro can't).

```powershell
cd D:\welcome_tv_platform
powershell -ExecutionPolicy Bypass -File .\tools\setup-box.ps1 -Ip <box-ip> -HotelId 85 -DeviceOwner -Apk dist\CITG-Welcome-TV-<version>.apk
```

Accept "Allow debugging" on the TV; the device owner step must say `Success`. Then:

1. Back office → **TV Boxes**: the box is **New** (find it by its IP) → pick its room.
2. YouTube/Netflix updates: Play Store with the **hotel** Google account only.
3. Turn USB debugging off.
4. Unplug and plug back in: the app opens by itself within 90 s.

---

## E. Send a new version to the boxes

Back office → Guest TV → **App Updates**:

1. **Upload New Version** → the APK from `dist\`.
2. **Try on one box** (an empty room or the pilot room) → wait until it shows **Up to date** and check
   the app on that TV.
3. **Send to all boxes**. Repeat for each hotel: switch the branch at the top, then Send.

A box installs it when nobody has used the remote for 5 minutes, then opens again. **Problem** on a
box shows the reason. **Stop sending** stops boxes that haven't updated yet; boxes never go back to
an older version (to undo, send a fixed version with a higher versionCode).

---

## F. Test stays by hand (until the front desk API writes the stays)

```bash
cd /var/www/one-system-project
sudo /home/citg/one_system_3_10/venv/bin/python manage.py tv_stay 85 011 --guest "Test Guest" --check-out "2026-12-20 12:00"
sudo /home/citg/one_system_3_10/venv/bin/python manage.py tv_stay 85 011 --end
sudo journalctl -u tv-stay-watch -f        # what the TVs are told (Ctrl+C to stop)
```
