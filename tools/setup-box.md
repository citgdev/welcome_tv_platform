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
2. Paste this and put the box's IP after `-Ip`:

   ```powershell
   powershell -ExecutionPolicy Bypass -File "D:\welcome_tv_platform\tools\setup-box.ps1" -Ip 192.168.14.7
   ```

   The `-ExecutionPolicy Bypass` part lets the script run even if Windows normally blocks scripts.
3. When the script says **"Look at the TV"**, accept **"Allow USB debugging?"** on the TV. Tick **"Always allow from this computer"** and choose **OK**. The script waits up to 2 minutes for this.
4. Wait for **"Done with the PC part"**. Every step should show a green line.

## Choose the right version

Add these to the end of the command:

| Add | When |
|---|---|
| nothing | Normal app for a room (`dist\CITG-Welcome-TV-debug.apk`) |
| `-Demo` | Demo app for showing the design (`dist\CITG-Welcome-TV-DEMO.apk`) |
| `-DeviceOwner` | Locked guest-room box. The box must be factory reset with no Google account. **Test it on one box first.** |
| `-Port 3222` | You already know the port. This skips the search. |
| `-KeepBoxLauncher` | Don't turn off the box's own launcher (the app then may not open at boot). |

For example, a guest-room box with the port already known:

```powershell
powershell -ExecutionPolicy Bypass -File "D:\welcome_tv_platform\tools\setup-box.ps1" -Ip 192.168.14.7 -Port 3222 -DeviceOwner
```

## After the script (on the box)

The script prints the same list at the end:

1. Enter the **room setup code**.
2. Turn off **sleep / screen saver**, if the box has those options.
3. **Power-cut test:** pull the cable, wait 10 s, and plug it back in. The app must come up by itself.
4. Turn off **USB debugging** and **Internet Adb**.
5. **Label the box**, and record the room, serial, IP and date. The script prints the serial for you.

## If it stops with a red error

| Message | Fix |
|---|---|
| `No answer from ...` | Wrong IP, or the PC and box are on different networks. Check the IP on the box. |
| `No adb port found` | Internet Adb is off or the box hasn't been restarted since you turned it on. Turn it on, restart, and run again. |
| `The box did not allow this PC` | No prompt was accepted. On the box, choose Developer options → **Revoke USB debugging authorizations**, turn Internet Adb off and on, and run again. |
| `APK not found` | Rebuild the APKs into `dist\`, or point the script at a file with `-Apk "path\to\file.apk"`. |
| `Install failed` | Read the message. Usually there isn't enough space, or an app with the same name was built with a different signing key. Uninstall the old app on the box and run again. |

Running the script twice on the same box is safe. It keeps the app's room setup and only redoes what's needed.
