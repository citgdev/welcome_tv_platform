# New guest-room box — setup steps (per box)

A do-this checklist for setting up one new TV box for a guest room, from the box's own
settings through to a finished box. Companion to `new-box-install.md` (background/reference)
and `setup-box.md` (the script's options).

- Boxes run as **device owner** (locked kiosk) and update themselves later via **App Updates**.
- A box **signs in by its own permanent ID** (the Android device ID, shown as `BOX-…` on TV Boxes).
  It registers itself on first launch and then stays Online on its own — there is no token or
  password to copy, and nothing to re-sync if it moves network.
- **Hotel IDs:** `85` = CRHT (Cebu), `86` = CRSM, `87` = CRHM (Makati / Manila).
  Use the **destination** hotel's ID even when you set the box up somewhere else.
- **App:** install the newest release in `dist\` — currently **`CITG-Welcome-TV-1.0.3.apk`**.
- **adb on the dev PC:** `C:\Android\Sdk\platform-tools\adb.exe` (or just `adb` if it's on PATH).

Replace `<box-ip>` with the box's IP everywhere below.

---

## Phase A — On the box (at the TV, with the remote)

1. **Factory reset.** Device owner only works on a fresh box with no Google account.
2. **First-time wizard:**
   - **Skip the Google sign-in** — add no account.
   - Set **language**, **network** (join the **same Wi-Fi / hotspot** your PC is on, or plug in LAN),
     and **screen resolution**. Nothing else.
3. **Turn on adb:**
   - Settings → **About** (or Device Preferences → About) → click **"Build" 7 times**.
   - **Developer options** → turn on **USB debugging**.
   - Turn on network adb: **"ADB over network" / "Internet Adb"** (Android-11-style menus call it
     **"Wireless debugging"**).
   - Turn on **"Disable adb authorization timeout"** if present.
   - **Restart the box** — network adb only starts after a reboot.
4. **Note the box's details.** Settings → Network: write down the **IP** and **MAC**. Ask IT for a
   **DHCP reservation** on that MAC so the IP never changes.

---

## Phase B — Connect from the PC

PC and box must be on the **same network**. Check it answers:

```powershell
Test-NetConnection <box-ip> -Port 5555
```

**If `TcpTestSucceeded : True`** — connect:

```powershell
C:\Android\Sdk\platform-tools\adb.exe connect <box-ip>:5555
```

Watch the TV and accept **"Allow USB debugging?"** → tick **"Always allow from this computer"** → OK.

**If port 5555 is False but ping works** (Android-11 Wireless debugging — random port, needs pairing).
On the box: Developer options → Wireless debugging → **"Pair device with pairing code"** (shows
`IP:port` + a 6-digit code):

```powershell
C:\Android\Sdk\platform-tools\adb.exe pair <box-ip>:<pairing-port>
```

Enter the code, then take the **connect** port from the main Wireless-debugging screen and switch the
box to a fixed port 5555:

```powershell
C:\Android\Sdk\platform-tools\adb.exe connect <box-ip>:<connect-port>
C:\Android\Sdk\platform-tools\adb.exe -s <box-ip>:<connect-port> tcpip 5555
```

**If even ping fails on Wi-Fi** — the network blocks device-to-device (client isolation). Use a **LAN
cable** or a **phone hotspot** (both PC and box on it) for bench setup.

Confirm:

```powershell
C:\Android\Sdk\platform-tools\adb.exe devices
```

---

## Phase C — Check the version (before anything else)

```powershell
C:\Android\Sdk\platform-tools\adb.exe -s <box-ip>:5555 shell "getprop ro.build.version.release; getprop ro.build.version.sdk; getprop ro.product.model"
```

- **The API level (`ro.build.version.sdk`, the 2nd line) is the number that matters — it must be ≥ 28.**
- The Android version **label can lie**: a box may report "14.0" while its real API level is 28
  (Android 9). That's fine. **Only reject a box if the sdk is below 28** (e.g. 25).

See the screen while you work (optional):

```powershell
scrcpy -s <box-ip>:5555 --max-size 1024 --video-bit-rate 4M --max-fps 30
```

---

## Phase D — Run the setup script

```powershell
cd D:\welcome_tv_platform; powershell -ExecutionPolicy Bypass -File .\tools\setup-box.ps1 -Ip <box-ip> -HotelId 87 -DeviceOwner -Apk .\dist\CITG-Welcome-TV-1.0.3.apk
```

- **`-HotelId 87`** = Makati / Manila (CRHM) — the box's **destination** hotel.
- **`-Apk .\dist\CITG-Welcome-TV-1.0.3.apk`** — the live release. Don't let it default to the debug APK.
- When it says **"Look at the TV"**, accept the debugging prompt.
- The **"Making the app device owner"** line must say **`Success`** (or "Already"). If it says
  *accounts on the device*, a Google account is on the box — factory reset and redo Phase A.
- Note the **serial** and **adb port** it prints.

---

## Phase E — Check the clock

`setup-box.ps1` now sets the clock itself: its **"Setting the box's clock"** step must end with
**`Box clock: ... +08 2026`** (today, Manila time). New boxes start at **1 Jan 2020, GMT**, and with
that date the app can't connect to the server, so the box never shows on TV Boxes. The script copies
this PC's time to the box, so this PC's own clock must be right.

Only if that step warned, set Manila time by hand (then copy the time as in `new-box-install.md`
Part 8, step 3):

```powershell
C:\Android\Sdk\platform-tools\adb.exe -s <box-ip>:5555 shell settings put global auto_time_zone 0
C:\Android\Sdk\platform-tools\adb.exe -s <box-ip>:5555 shell setprop persist.sys.timezone Asia/Manila
```

**This only takes effect after a reboot** — the Android framework caches the timezone, so a force-stop
is not enough. The reboot in Phase F applies it (and is also the power-cut test).

---

## Phase F — Finish the box

1. **Reboot** (the power-cut test):

   ```powershell
   C:\Android\Sdk\platform-tools\adb.exe -s <box-ip>:5555 reboot
   ```

   After ~30–90 s the app must come up **by itself**, showing the correct time and greeting. (A real
   power-cut — unplug, wait 10 s, plug in — does the same.)
2. **Give it its room:** live back office `https://app-dining.crownregency.online` → Guest TV →
   **TV Boxes** → the box shows as **New** (match by IP) → pick its room, and type its **MAC**.
3. **Streaming:** if YouTube / Netflix need updating, use the **hotel's** Google account in Play Store,
   then sign out — leave no personal account on the box.
4. **Lock down:** turn **USB debugging + network adb off** (Developer options) once placed — unless you
   want to manage it remotely, then leave them on.
5. **Label & record:** room, serial, IP, MAC, date.

---

## Per-box quick sequence (after Phase A is done on the box)

```powershell
Test-NetConnection <box-ip> -Port 5555
C:\Android\Sdk\platform-tools\adb.exe connect <box-ip>:5555
C:\Android\Sdk\platform-tools\adb.exe -s <box-ip>:5555 shell getprop ro.build.version.sdk
cd D:\welcome_tv_platform; powershell -ExecutionPolicy Bypass -File .\tools\setup-box.ps1 -Ip <box-ip> -HotelId 87 -DeviceOwner -Apk .\dist\CITG-Welcome-TV-1.0.3.apk
C:\Android\Sdk\platform-tools\adb.exe -s <box-ip>:5555 reboot
```

(The script sets the clock; the reboot is the power-cut test.)

---

## Updating the app on a box already in service

Two ways, depending on whether the box is **Online**:

- **Online box (the normal way):** live back office → Guest TV → **App Updates** →
  **Upload New Version** (`dist\CITG-Welcome-TV-1.0.3.apk`) → **Try on one box**, wait for
  **Up to date**, then **Send to all boxes**. The box installs it once the remote has been idle
  5 min, then reopens. No adb needed.
- **Offline / stuck box (can't receive App Updates):** install over adb. The release is signed with
  the hotel key, so it updates **in place** and keeps the box's data, **device owner** and box ID:

  ```powershell
  C:\Android\Sdk\platform-tools\adb.exe connect <box-ip>:5555
  C:\Android\Sdk\platform-tools\adb.exe -s <box-ip>:5555 install -r .\dist\CITG-Welcome-TV-1.0.3.apk
  C:\Android\Sdk\platform-tools\adb.exe -s <box-ip>:5555 reboot
  ```

  Never **uninstall** to update — that drops device owner; `install -r` keeps it. After the reboot,
  check the box shows the new version and **Online** on **TV Boxes**.

---

## Set up in one place, ship to another (e.g. set up in Cebu, deploy to Manila)

Device owner and the installed app survive the move and a change of network. Watch three things:

- **Use the destination hotel's ID** (`-HotelId 87` for Manila), even on the Cebu bench.
- **Test fully before shipping:** it appears under the right hotel on **TV Boxes**, Welcome/Vacant work,
  Hotel Info loads, YouTube/Netflix play in HD, power-cut test passes, one **App Updates** send installs.
- **Plan the destination network:** LAN cable is simplest; for Wi-Fi, add the destination SSID/password
  during bench setup (the box is locked, so it can't be added later without adb). Ask destination IT for
  DHCP reservations per MAC.

See `new-box-install.md` Part 6 for the full version.
