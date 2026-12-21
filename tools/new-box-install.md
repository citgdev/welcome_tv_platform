# Installing the new guest-room boxes (Android 11, Amlogic S905X4)

Full steps to set up a new TV box for a guest room, from your PC or from another PC.

- The new boxes run **Android 11** and update themselves later (App Updates), so they are set up as
  **device owner** (locked-down kiosk).
- See also: `tools/setup-box.md` (the script's options), `tools/remote-box.md` (remoting a box later).
- Hotel IDs: **85** = Crown Regency Hotel & Towers (CRHT), 86 = CRSM, **87** = Makati / Manila (CRHM).
  **Use the ID of the hotel the box is going to**, even when you set the box up somewhere else (see
  Part 6).

---

## Part 1: prepare the PC that will set up the boxes

Do this once per PC. **Your main PC is already done** (it has the Android SDK's adb and the project).
For **another PC**, do steps 1–3.

### 1. Install adb (and scrcpy, for remoting)

Open **PowerShell** and run:

```powershell
winget install --exact Genymobile.scrcpy
```

Close PowerShell, open a new one, and check adb works:

```powershell
adb version
```

If it says "not recognized", add it to PATH (from `tools/remote-box.md` A2):

```powershell
$d = (Get-ChildItem "$env:LOCALAPPDATA\Microsoft\WinGet\Packages" -Recurse -Filter scrcpy.exe | Select-Object -First 1).DirectoryName; [Environment]::SetEnvironmentVariable("Path", [Environment]::GetEnvironmentVariable("Path", "User") + ";$d", "User"); $d
```

Open a new PowerShell and run `adb version` again.

### 2. Copy the setup script and the app

Copy these from the main PC (a shared folder or a USB drive) to the other PC. Keep the same folder
layout, e.g. `D:\welcome_tv_platform\`:

- `tools\setup-box.ps1`
- `dist\CITG-Welcome-TV-1.1.0.apk` (the live release; use the newest version in `dist\`)

Simplest is to copy the whole `D:\welcome_tv_platform` folder.

### 3. One adb only (PC with the Android SDK)

If the PC has the Android SDK (the developer PC does), tell scrcpy to use the SDK's adb, so two adb
versions don't fight (boxes then show "offline"):

```powershell
[Environment]::SetEnvironmentVariable("ADB", "C:\Android\Sdk\platform-tools\adb.exe", "User")
```

A PC with only scrcpy's adb needs nothing here.

### About the PC's adb key

You do **not** copy any key to set up boxes. Each PC has its own adb key (made automatically). During
setup, someone is at the TV to accept **"Allow USB debugging?"**, which stores that PC's key on the box.
Key sharing is only for remoting a box later with nobody at the TV (`tools/remote-box.md` A4).

---

## Part 2: prepare the box (at the TV, with the remote)

### 1. Factory reset

Reset the box to factory. **Device owner only works on a fresh box with no Google account.**

### 2. First-time setup

- **Skip Google sign-in.** Do not add any Google account.
- Set **language**, **network** (LAN cable or Wi-Fi), and **screen resolution**. Nothing else.

### 3. Turn on adb

1. **Settings → About → click "Build" 7 times** to unlock Developer options.
2. **Developer options** → turn on **USB debugging**.
3. Turn on network adb — **"ADB over network" / "Internet Adb"**, or on Android 11 **"Wireless
   debugging"**.
4. Turn on **"Disable adb authorization timeout"** (so the box doesn't forget your PC after 7 days).
5. **Restart the box** (network adb starts only after a restart).

### 4. Note the box's details

Settings → Network: write down the **IP address** and the **MAC address**. Ask IT for a **DHCP
reservation** for that MAC, so the IP never changes. On Wi-Fi, also set the network's **Privacy** to
**"Use device MAC"** first, so the MAC is the box's real one.

---

## Part 3: connect to the box from the PC

The box and the PC must be on the **same network**. Check the box answers:

```powershell
Test-NetConnection <box-ip> -Port 5555
```

### If `TcpTestSucceeded : True`

Good — go to Part 4.

### If `TcpTestSucceeded : False` (but PingSucceeded is True)

The box uses **Android 11 "Wireless debugging"**, which uses a random port and needs pairing first.
On the box: Developer options → **Wireless debugging** → **"Pair device with pairing code"**. The TV
shows an `IP:port` and a 6-digit code.

```powershell
adb pair <box-ip>:<pairing-port>
```

Type the 6-digit code when asked. Then look at the main **Wireless debugging** screen for the
**connect** port (a different number) and switch the box to the fixed port 5555:

```powershell
adb connect <box-ip>:<connect-port>
```

```powershell
adb -s <box-ip>:<connect-port> tcpip 5555
```

Now `Test-NetConnection <box-ip> -Port 5555` should be True. (Port 5555 resets on reboot; after a
restart, pair again or just use the setup script, which finds the port.)

### If even ping fails on Wi-Fi

The Wi-Fi blocks devices from reaching each other (**client isolation**). Ask IT to turn it off for
that network, or allow the IT PCs to reach the boxes on ports 5555 and 3222. Or use a **LAN cable**,
or a **phone hotspot** (both the PC and the box on the hotspot) for bench setup.

---

## Part 4: run the setup script (on the PC)

```powershell
cd D:\welcome_tv_platform
```

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\setup-box.ps1 -Ip <box-ip> -HotelId 85 -DeviceOwner -Apk dist\CITG-Welcome-TV-1.1.0.apk
```

- `-HotelId 85` = CRHT (use 87 for Makati).
- `-DeviceOwner` locks the box for a guest room.
- When it says **"Look at the TV"**, accept **"Allow USB debugging?"** with **"Always allow from this
  computer"** ticked.
- The **device owner** step must say **`Success`** (or "Already"). If it fails with "accounts on the
  device", a Google account is on the box — factory reset and redo Part 2.
- The script prints the box's **serial** and the **adb port** — note them.
- The **"Setting the box's clock"** step must end with **`Box clock: ... +08 2026`** (today's date,
  Manila time). New boxes start at **1 Jan 2020, GMT**; with that date the app can't make a secure
  connection, so the box never registers and never shows on TV Boxes. The script sets the time zone,
  turns internet time on and copies this PC's time to the box, so this PC's own clock must be right.

**First box only:** check it is a real Android 11 box before doing the rest:
- The script's `real API level` line must be **30** (or at least 28). If it says 25, the box is faking
  its version — do not use it.
- Play Store → Settings → About → **Play Protect certification** should say "certified" (else Netflix
  may not work).
- Sign in to **Netflix** with a test account and play something in HD.

---

## Part 5: finish the box

1. **Give it its room:** live back office `https://app-dining.crownregency.online` → Guest TV → **TV
   Boxes**. The new box shows as **New** (match it by its IP) → pick its room. Also type its **MAC**
   (pen button), so staff can match box to IP.
2. **Clock:** the setup script has set it (Part 4). Only if its clock step showed a warning, set it by
   hand as in **Part 8**.
3. **Streaming apps:** if YouTube or Netflix needs an update, open the **Play Store** with the
   **hotel's** Google account only, then sign out. Don't leave a personal account on the box.
4. **USB debugging:** turn it **off**, unless the box is on a staff-only network and you want to remote
   it later (then leave USB debugging and network adb on — `tools/remote-box.md`).
5. **Power-cut test:** unplug the box, plug it back in. The app must open by itself within ~90 seconds.
6. **Label the box** and record room, serial, IP, MAC and date.

---

## Updating the boxes later (no visit)

Once a box is set up as device owner, you never touch it again to update the app. Build a new version
(`docs/deploy-commands.md` section C) and send it from the back office **App Updates** page: try it on
one box, then send it to all boxes. See `docs/deploy-live.md` section 6.1.

---

## Part 6: set up in one place, deploy to another (e.g. set up in Cebu, ship to Manila)

Device owner and the installed app **survive the move and a change of network**, so you can set a box
up on your bench and ship it. Watch three things:

### 1. Use the destination hotel's ID

The box registers to whatever `-HotelId` you give it, not to where it physically is. A box going to
**Manila/Makati** is set up with **`-HotelId 87`**, even while it sits in Cebu:

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\setup-box.ps1 -Ip <box-ip> -HotelId 87 -DeviceOwner -Apk dist\CITG-Welcome-TV-1.1.0.apk
```

Set it to 85 by mistake and it shows up under Cebu — you'd have to redo it.

### 2. Test it fully before shipping

The box reaches the **live server over the internet**, so one set to hotel 87 appears under **Manila**
even on your Cebu network. On the bench, confirm: it shows on **TV Boxes** under the right hotel,
Welcome/Vacant work, Hotel Info loads, YouTube and Netflix play in HD, the power-cut test passes, and
one **App Updates** send installs. Assign rooms now if known, or after delivery.

### 3. Plan how the box joins the destination network

The destination network isn't the bench network, so this is the one part that can't be finished on the
bench. Pick one per box:

- **LAN cable (simplest):** on arrival, plug into Ethernet → DHCP gives it an IP → it just works.
- **Wi-Fi:** the box needs the destination Wi-Fi name and password. Because the box is locked (device
  owner), add that Wi-Fi **during bench setup**: Android Wi-Fi settings → **Add network** → type the
  destination SSID and password, so the box auto-joins on arrival. Get those from the destination's IT
  first.

Also ask the destination IT for **DHCP reservations** for each box's MAC, so IPs stay fixed, and label
each box with its room, serial, MAC and date.

### After delivery

You manage the shipped boxes from the bench site over the internet: **App Updates** pushes new versions
and the **back office** shows each box's status (online, version, errors) and changes content — none of
that needs adb. Direct adb/scrcpy across the two sites only works if the sites share a routed network or
a VPN (test with `ping <box-ip>` from your PC once a box is online there); otherwise remote it from a PC
on-site at the destination.

---

## Part 7: switch between the app and the box's own home screen

Use this when a technician needs the box's own launcher (to reach an app or a setting the kiosk hides),
then puts the app back. The app stays installed and stays **device owner**: this only changes which
screen **Home** opens. Tested on the Android 9 test box (Droidlogic launcher) on 2026-12-15.

Replace `<box-ip>` with the box's IP. Connect first: `adb connect <box-ip>:5555`.

### 1. Find the box's own launcher

```powershell
adb -s <box-ip>:5555 shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

It lists the home screens. Ignore `com.citg.welcome/.MainActivity` (our app) and
`com.android.tv.settings/.system.FallbackHome`. The other one is the box's launcher. On the current
boxes it is **`com.droidlogic.mboxlauncher/.Launcher`**. The commands below use that name. On a
different box model, use the name your box lists.

If only the app and FallbackHome are listed, the setup script turned the launcher off. List the turned-off
apps, then turn the launcher back on:

```powershell
adb -s <box-ip>:5555 shell pm list packages -d
```

```powershell
adb -s <box-ip>:5555 shell pm enable com.droidlogic.mboxlauncher
```

### 2. Go to the box's own home screen

**a. Make Home open the box's launcher.** It must print `Success`:

```powershell
adb -s <box-ip>:5555 shell cmd package set-home-activity com.droidlogic.mboxlauncher/.Launcher
```

**b. Unlock the kiosk.** The app pins itself to the screen, and adb can't unpin it: `am task lock stop`
and `am force-stop` don't work on a device-owner app. Use the app's admin exit: **hold OK on the remote
for 5 seconds**, type the hotel's **TV Settings PIN** (set on the back office: Guest TV > Hotel Content >
TV Settings PIN) with the remote's number keys or the on-screen pad, then select **OK** on the pad, and
Settings opens. With no PIN set for the hotel, Settings can't be opened from the TV: set one first. With
nobody at the TV, do the same over adb: the 6-second hold, the PIN, then down 3 and right 2 to the pad's
OK (focus starts on 1), and OK:

```powershell
adb -s <box-ip>:5555 shell "sendevent /dev/input/event0 1 28 1; sendevent /dev/input/event0 0 0 0; sleep 6; sendevent /dev/input/event0 1 28 0; sendevent /dev/input/event0 0 0 0"
adb -s <box-ip>:5555 shell input text <PIN>
adb -s <box-ip>:5555 shell "input keyevent KEYCODE_DPAD_DOWN KEYCODE_DPAD_DOWN KEYCODE_DPAD_DOWN KEYCODE_DPAD_RIGHT KEYCODE_DPAD_RIGHT KEYCODE_DPAD_CENTER"
```

Five wrong PINs in a row lock the pad for 5 minutes.

(`event0` is the remote, `aml_keypad`, and `28` is its OK key on the current boxes. On another box
model, find the remote with `adb -s <box-ip>:5555 shell getevent -pl`.)

**c. Press Home.** The box's launcher shows:

```powershell
adb -s <box-ip>:5555 shell input keyevent KEYCODE_HOME
```

While the box is on its own home screen it is **not locked**: anyone with the remote can reach Settings.
Don't leave a guest room like this. A restart brings the app back on screen by itself, but **Home keeps
opening the box's launcher** until you do step 3.

### 3. Make the app the home screen again

```powershell
adb -s <box-ip>:5555 shell cmd package set-home-activity com.citg.welcome/com.citg.welcome.MainActivity
```

```powershell
adb -s <box-ip>:5555 shell input keyevent KEYCODE_HOME
```

The app opens and pins itself again. Check that Home now opens the app: the last line must be
`com.citg.welcome/.MainActivity`.

```powershell
adb -s <box-ip>:5555 shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

If you turned the launcher on in step 1, turn it off again, so it can't cover the app when the box starts:

```powershell
adb -s <box-ip>:5555 shell pm disable-user --user 0 com.droidlogic.mboxlauncher
```

---

## Part 8: set the box's time and date

`setup-box.ps1` does all of this by itself (its "Setting the box's clock" step). Use these commands only
when that step warned, or to check a box later.

The box's clock matters twice: the Welcome greeting (Good morning / afternoon / evening) follows it, and
with a wrong **date** the app can't connect to the server at all (the server's certificate looks "not
valid yet"). New boxes come set to **1 Jan 2020, GMT**. The boxes also have **no clock battery**: after
every power cut they start at 1 Jan 2020 again and take the real time from the internet within about a
minute. So keep internet time on (step 3), and make sure the box's network lets it through (NTP, UDP
port 123); otherwise the box stays offline after every power cut.

Set the **time zone first**, then the date and time.

### 1. Check the box's clock

```powershell
adb -s <box-ip>:5555 shell date
```

Correct looks like `Tue Dec 15 09:53:54 +08 2026`: Manila time, with **`+08`**. `GMT` or `+00` means
the time zone is wrong (step 2). A wrong time with `+08` means only the time is wrong (step 3).

### 2. Time zone: Manila

```powershell
adb -s <box-ip>:5555 shell settings put global auto_time_zone 0
```

```powershell
adb -s <box-ip>:5555 shell setprop persist.sys.timezone Asia/Manila
```

```powershell
adb -s <box-ip>:5555 reboot
```

The new zone **only takes effect after the restart**: the app keeps the old zone until then. After
~30–90 s the app comes back by itself. Reconnect (`adb connect <box-ip>:5555`) and check with `date`.

### 3. Date and time

Normally the box takes the time from the internet. Make sure that is on:

```powershell
adb -s <box-ip>:5555 shell settings put global auto_time 1
```

If the time is still wrong after the box has been online for a few minutes (no internet time on that
network), copy the PC's clock to the box. The PC's own clock must be right. Run this in **PowerShell**:

```powershell
adb -s <box-ip>:5555 shell service call alarm 2 i64 ([DateTimeOffset]::Now.ToUnixTimeMilliseconds())
```

`Result: Parcel(00000000 00000001 ...)` means it worked. Check with `adb -s <box-ip>:5555 shell date`.

---

## Quick reference

| Step | Command |
|---|---|
| Check the box is reachable | `Test-NetConnection <box-ip> -Port 5555` |
| Pair (Android 11 wireless debugging) | `adb pair <box-ip>:<pairing-port>` |
| Connect | `adb connect <box-ip>:5555` |
| List devices | `adb devices` |
| Set up a guest-room box | `powershell -ExecutionPolicy Bypass -File .\tools\setup-box.ps1 -Ip <box-ip> -HotelId 85 -DeviceOwner -Apk dist\CITG-Welcome-TV-1.1.0.apk` |
| See the box's screen | `scrcpy -s <box-ip>:5555 --max-size 1024 --video-bit-rate 4M --max-fps 30` |
| Which app version is on the box | `adb -s <box-ip>:5555 shell dumpsys package com.citg.welcome` (look for `versionName`) |
| List the box's home screens | `adb -s <box-ip>:5555 shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME` |
| Home opens the box's launcher | `adb -s <box-ip>:5555 shell cmd package set-home-activity com.droidlogic.mboxlauncher/.Launcher` |
| Unlock the kiosk (hold OK 6 s, then the TV Settings PIN: Part 7, 2b) | `adb -s <box-ip>:5555 shell "sendevent /dev/input/event0 1 28 1; sendevent /dev/input/event0 0 0 0; sleep 6; sendevent /dev/input/event0 1 28 0; sendevent /dev/input/event0 0 0 0"` |
| Press Home | `adb -s <box-ip>:5555 shell input keyevent KEYCODE_HOME` |
| Home opens the app again | `adb -s <box-ip>:5555 shell cmd package set-home-activity com.citg.welcome/com.citg.welcome.MainActivity` |
| Check the box's clock | `adb -s <box-ip>:5555 shell date` (must end in `+08`) |
| Time zone Manila (then reboot) | `adb -s <box-ip>:5555 shell setprop persist.sys.timezone Asia/Manila` |
| Internet time on | `adb -s <box-ip>:5555 shell settings put global auto_time 1` |
| Copy the PC's time to the box | `adb -s <box-ip>:5555 shell service call alarm 2 i64 ([DateTimeOffset]::Now.ToUnixTimeMilliseconds())` |
| Let go of the box | `adb disconnect <box-ip>:5555` |
