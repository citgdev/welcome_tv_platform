# How to remote a TV box from a PC

See a box's screen on your PC and control it with the mouse and keyboard, without going to the room.
It uses **scrcpy** (free, open source) over the hotel network, through **adb**, the same connection
`setup-box.ps1` uses.

- **Part A** is done once on **each PC** that will remote the boxes.
- **Part B** is done once on **each box**.
- **Part C** is how to remote a box every day.

Read **Part D (safety)** before you leave remoting switched on in guest rooms.

---

## Part A: set up each PC (once)

### A1. Install scrcpy (it includes adb)

Open **PowerShell** (Start, type `powershell`, Enter) and paste:

```powershell
winget install --exact Genymobile.scrcpy
```

### A2. Make the `scrcpy` and `adb` commands work

winget doesn't always add scrcpy to the PATH. Paste this once. It finds the scrcpy folder and adds it
to your PATH:

```powershell
$d = (Get-ChildItem "$env:LOCALAPPDATA\Microsoft\WinGet\Packages" -Recurse -Filter scrcpy.exe | Select-Object -First 1).DirectoryName; [Environment]::SetEnvironmentVariable("Path", [Environment]::GetEnvironmentVariable("Path", "User") + ";$d", "User"); $d
```

**Close PowerShell and open a new one**, then check:

```powershell
scrcpy --version
adb version
```

Both must print a version.

### A3. Use only one adb on this PC

Two different adb versions on one PC keep stopping each other's connections, and a box then shows as
**offline**. The developer PC has a second adb, from the Android SDK (`C:\Android\Sdk\platform-tools`), so
it needs one extra step:

- **PC with the Android SDK** (the developer PC): tell scrcpy to use the SDK's adb, the one
  `setup-box.ps1` uses:

  ```powershell
  [Environment]::SetEnvironmentVariable("ADB", "C:\Android\Sdk\platform-tools\adb.exe", "User")
  ```

  Then open a new PowerShell.
- **PC without the Android SDK**: nothing to do. `setup-box.ps1` and scrcpy both use scrcpy's adb.

If an old adb is still running from earlier tests, stop it once (it ran on port 5038 on the developer PC):

```powershell
adb -P 5038 kill-server
```

### A4. Allow this PC on each box

A box only accepts PCs it has allowed. Do this for every PC and every box. Each box's **Part B** does it for
the PC that sets the box up. For any other PC, choose one of these ways:

- **Accept the PC on the TV** (simplest). On the new PC, run `adb connect <box IP>:<port>` (see C1). On the
  TV, **"Allow USB debugging?"** appears: tick **"Always allow from this computer"** and choose **OK**.
  This needs someone at the TV with the remote, once per box.
- **Share one key across the IT PCs** (no TV prompts). Every PC has its own key in
  `%USERPROFILE%\.android\` (`adbkey` and `adbkey.pub`). Copy those 2 files from a PC that the boxes
  already allow into the same folder on the new PC, then run `adb kill-server`. The boxes now see the new
  PC as the allowed one.
  **Treat these 2 files like a password:** anyone who has them can control every box. Keep them on IT PCs
  only. Never email them or put them in git.

---

## Part B: set up each box (once)

### B1. On the box, with the remote

1. Plug in the box's **Ethernet** cable. The box and the PCs must be on the same network.
2. Turn on **Developer options**: Settings → About → click **Build** 7 times.
3. In **Developer options**, turn on **USB debugging** and **Internet Adb**.
4. **Restart the box.** Internet Adb only starts working after a restart.
5. Note the box's **IP** (Settings → Network → Ethernet, for example `192.168.14.7`) and its **MAC address**
   (same screen, or the sticker under the box).

### B2. Give the box a fixed IP

If the box gets a new IP after a power cut, PCs can't find it any more. Ask IT to make a **DHCP reservation**
on the router: the box's MAC address always gets the same IP. Then type the MAC on the dashboard's
**TV Boxes** page (pen button), so staff can match the box to its IP.

### B3. Set the box up with the script (on the PC)

Run `setup-box.ps1` as described in `tools/setup-box.md`. It installs the app, and when it says
**"Look at the TV"**, accept **"Allow USB debugging?"** with **"Always allow from this computer"** ticked.
The script prints the box's **adb port**: **3222** on the MXQ Pro, **5555** on most other boxes.
Note it.

### B4. Stop the box from forgetting the PC after 7 days

Boxes with **Android 11 or newer** (the MXQ Pro runs Android 12.1) forget a PC that hasn't connected for
7 days. After that the TV asks "Allow USB debugging?" again, and nobody is there to accept it.

On the box: Developer options → turn on **"Disable adb authorization timeout"**.

Or from the PC, with the box connected (C1):

```powershell
adb -s 192.168.14.7:3222 shell settings put global adb_allowed_connection_time 0
adb -s 192.168.14.7:3222 shell settings get global adb_allowed_connection_time
```

The second line must print `0`.

### B5. Leave remoting on

`setup-box.md` says to turn off USB debugging and Internet Adb at the end. **For a box you want to remote,
leave both on.** Turning either off stops remoting until someone switches it on again at the TV.
Only leave them on if the boxes are on a network guests can't reach (Part D).

### B6. Test it

Do Part C once from each PC that should remote this box.

---

## Part C: remote a box (every day)

### C1. Connect

```powershell
adb connect 192.168.14.7:3222
adb devices
```

Use the box's IP and port. `adb devices` must show the box as **`device`**. Any other state: see Part E.

### C2. Open its screen

```powershell
scrcpy -s 192.168.14.7:3222 --max-size 1280 --window-title "Box 192.168.14.7"
```

A window opens with the TV's picture. Sound stays on the TV (the MXQ Pro doesn't send it to the PC).

| Do this in the window | On the box |
|---|---|
| Arrow keys / **Enter** | Remote's D-pad / OK |
| Left-click | Tap or select |
| Right-click, or **Alt+B** | Back |
| Middle-click, or **Alt+H** | Home |
| **Alt+S** | Recent apps |
| **Alt+↑ / Alt+↓** | Volume |
| Typing | Text into the selected field |

### C3. When you're done: let go of the box

Close the scrcpy window, then:

```powershell
adb disconnect 192.168.14.7:3222
```

**Always do this.** The MXQ Pro accepts **one adb connection at a time**. While your PC holds the box, no
other PC can connect to it, and the other PC just sees it as **offline**.

### Useful commands without opening the screen

Connect first (C1). The app's name on the box is `com.citg.welcome` for a room box, and
`com.citg.welcome.demo` for a box with the demo app: use the right one below.

| What | Command |
|---|---|
| Bring the Welcome app to the front | `adb -s 192.168.14.7:3222 shell am start -n com.citg.welcome/com.citg.welcome.MainActivity` |
| The same, demo app | `adb -s 192.168.14.7:3222 shell am start -n com.citg.welcome.demo/com.citg.welcome.MainActivity` |
| See which app version is installed | `adb -s 192.168.14.7:3222 shell dumpsys package com.citg.welcome \| findstr versionName` |
| Restart the box | `adb -s 192.168.14.7:3222 reboot` |

To save a screenshot of the box to the PC (the file `box.png` lands in the folder PowerShell is in):

```powershell
adb -s 192.168.14.7:3222 shell screencap -p /sdcard/box.png
adb -s 192.168.14.7:3222 pull /sdcard/box.png
adb -s 192.168.14.7:3222 shell rm /sdcard/box.png
```

Don't use `adb exec-out screencap -p > box.png` in Windows PowerShell: `>` damages the picture.

---

## Part D: safety

- **Keep the boxes off the guest network.** The "Allow USB debugging?" prompt appears on the TV in the
  guest's room. A guest on the same network who runs adb could accept it with their own remote and take over
  the box. Put the TV boxes on a separate network (VLAN) that only staff PCs can reach. Ports **3222** and
  **5555** must never be reachable from guest Wi-Fi.
- **Protect the adb key files** (`%USERPROFILE%\.android\adbkey*`). They work like a password for every box
  that allowed them.
- **Removing every PC at once:** Developer options → **Revoke USB debugging authorizations** removes **all**
  allowed PCs from that box, not just one. Afterwards every PC must be allowed again (A4).
- A PC that has left IT: revoke the authorizations on each box, then allow the remaining PCs again. If they
  share one key, make a new key first: delete the 2 files and run `adb kill-server`, and adb makes a new pair.

---

## Part E: when it doesn't work

| What you see | Why, and the fix |
|---|---|
| `adb devices` shows **offline**, but `ping 192.168.14.7` answers | Another adb holds the box: another PC, or a second adb on this PC (A3). Run `adb disconnect` on the other PC. On this PC, run `adb -P 5038 kill-server` if an old adb is still running, then connect again. |
| **unauthorized** | The TV is showing "Allow USB debugging?". Accept it, with "Always allow" ticked. Nobody near the TV? Use the shared key (A4). |
| `failed to connect` and ping fails | Wrong IP, or the PC is on a different network. Check the IP on the box (B1) and its DHCP reservation (B2). |
| `failed to connect`, ping works, nothing else is connected | Internet Adb is off, or the box hasn't been restarted since it was turned on. Turn it on and restart the box (B1). Check the port: 3222 on the MXQ Pro, 5555 on others. |
| `adb server version (...) doesn't match this client` | Two adb versions on this PC. Do A3. |
| scrcpy: `more than one device/emulator` | Add `-s <IP>:<port>` to the scrcpy command (C2). |
| The TV asks "Allow USB debugging?" again after some days | The 7-day timeout. Do B4. |
| No "Allow USB debugging?" prompt at all | On the box: Developer options → Revoke USB debugging authorizations, turn Internet Adb off and on, restart, then connect again. This removes every allowed PC (Part D). |
| `scrcpy` or `adb` is not recognized | Do A2, then open a new PowerShell. |
