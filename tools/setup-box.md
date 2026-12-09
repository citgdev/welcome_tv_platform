# How to use setup-box.ps1

`setup-box.ps1` sets up one TV box for the CITG Welcome app. Run it once per box, from PowerShell on your PC.

## Before you start (on the box, with the remote)

1. Plug in the box's **Ethernet** cable. The box and the PC must be on the same network.
2. Turn on **Developer options**: go to Settings → About and click **Build** 7 times.
3. In **Developer options**, turn on **USB debugging** and **Internet Adb**.
4. **Restart the box.** Internet Adb only starts working after a restart.
5. Note the box's **IP**: Settings → Network → Ethernet, for example `192.168.14.7`.

## Run the script (on the PC)

1. Open **PowerShell**: press Start, type `powershell`, then Enter.
2. Paste this, put the box's IP after `-Ip` and its hotel's ID after `-HotelId`:

   ```powershell
   powershell -ExecutionPolicy Bypass -File "D:\welcome_tv_platform\tools\setup-box.ps1" -Ip 192.168.14.7 -HotelId 85
   ```

   The hotel ID is the branch's ID in the dining system, the same number as in its ordering
   link (`?hotel=85`): **85** is Crown Regency Hotel & Towers. It tells the server which hotel
   the box belongs to. Every box needs it except the demo.

   The `-ExecutionPolicy Bypass` part lets the script run even if Windows normally blocks scripts.
3. When the script says **"Look at the TV"**, accept **"Allow USB debugging?"** on the TV. Tick **"Always allow from this computer"** and choose **OK**. The script waits up to 2 minutes for this.
4. Wait for **"Done with the PC part"**. Every step should show a green line.

## Choose the right version

Add these to the end of the command:

| Add | When |
|---|---|
| nothing | Normal app for a room (`dist\CITG-Welcome-TV-debug.apk`) |
| `-Demo` | Demo app for showing the design (`dist\CITG-Welcome-TV-DEMO.apk`). No `-HotelId` needed. |
| `-DeviceOwner` | Locked guest-room box. The box must be factory reset with no Google account. **Test it on one box first.** |
| `-Port 3222` | You already know the port. This skips the search. |
| `-KeepBoxLauncher` | Don't turn off the box's own launcher (the app then may not open at boot, and Home may open that launcher instead of bringing a guest back from YouTube or Netflix). |

For example, a guest-room box with the port already known:

```powershell
powershell -ExecutionPolicy Bypass -File "D:\welcome_tv_platform\tools\setup-box.ps1" -Ip 192.168.14.7 -HotelId 85 -Port 3222 -DeviceOwner
```

## After the script (on the box)

The script prints the same list at the end:

1. **Assign the box to its room:** in the dashboard's **TV Boxes** page of the hotel you gave the
   script, find the new box by its IP and pick its room. The box adds itself to that page within a
   minute of opening the app. Until it has a room it shows Vacant.
2. Turn off **sleep / screen saver**, if the box has those options.
3. **Power-cut test:** pull the cable, wait 10 s, and plug it back in. The app must come up by itself.
4. **Remoting this box from a PC?** Leave **USB debugging** and **Internet Adb** on, and follow
   `tools/remote-box.md` (Part B). Otherwise turn both off.
5. **Label the box**, and record the room, serial, IP and date. The script prints the serial for you.

## If it stops with a red error

| Message | Fix |
|---|---|
| `Give the box's hotel ID` | Add `-HotelId` and the hotel's ID, for example `-HotelId 85`. |
| `No answer from ...` | Wrong IP, or the PC and box are on different networks. Check the IP on the box. |
| `No adb port found` | Internet Adb is off or the box hasn't been restarted since you turned it on. Turn it on, restart, and run again. |
| `The box did not allow this PC` | No prompt was accepted. On the box, choose Developer options → **Revoke USB debugging authorizations**, turn Internet Adb off and on, and run again. This removes **every** PC the box allowed; see `tools/remote-box.md` Part A4. |
| `APK not found` | Rebuild the APKs into `dist\`, or point the script at a file with `-Apk "path\to\file.apk"`. |
| `Install failed` | Read the message. Usually there isn't enough space, or an app with the same name was built with a different signing key. Uninstall the old app on the box and run again. |

Running the script twice on the same box is safe. It keeps the app's room setup and only redoes what's needed.
