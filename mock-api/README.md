# mock-api

Fake `/api/tv/*` responses so the Android app can be built before the real CITG
server exists (plan section 6).

## Run it

```powershell
node server.js
```

Listens on `http://0.0.0.0:8080/`. No `npm install` — it uses only Node's own
modules.

> Don't use `npx serve -l 8080` (an earlier draft of the plan suggested it).
> `serve` only answers GET, and it would not match the extension-less paths
> (`/state`). `server.js` handles the POST endpoints and the outage switch.

## Point the app at it

`android-app/app/build.gradle.kts` sets the debug base URL:

| Running on | URL |
| --- | --- |
| Android emulator | `http://10.0.2.2:8080/` (the default; 10.0.2.2 is the host) |
| A real box on your LAN | `http://<your-laptop-ip>:8080/` |

Find your IP with `ipconfig`. The debug build already allows plain HTTP
(`src/debug/res/xml/network_security_config.xml`); the release build does not.

Windows Firewall will usually prompt the first time a box connects — allow Node
on private networks.

## The files

| File | Endpoint |
| --- | --- |
| `state.json` | `GET /state` |
| `content.json` | `GET /content` |
| `guest.json` | `GET /guest` |

They are re-read on every request, so edit one and the TV picks it up on the
next 10-second poll. No restart needed.

## Things worth testing

| Try this | The TV should |
| --- | --- |
| Set `"state": "vacant"` and bump `"version"` | drop the guest's name within ~10 s |
| Stop the server (Ctrl-C) | fall back to Vacant within ~30 s |
| Start it again | return to Welcome |
| Create an empty file `DOWN` in this folder (`New-Item DOWN`) | get 503 for every request, as if the CITG server were down: the standard screen within ~30 s, with the saved photo, Hotel Info and Wi-Fi |
| Delete `DOWN` | return to Welcome on the next poll |
| Restart the box while `DOWN` exists | open on the standard screen with the saved content, not a bare one |
| Create an empty file `BIRTHDAY` in this folder (`New-Item BIRTHDAY`) | the birthday greeting on Welcome within ~10 s: "Happy Birthday, name" with confetti (`birthday_name` in `guest.json` greets that name instead; `birthday_message` in `content.json` is the English message) |
| Delete `BIRTHDAY` | the normal Welcome on the next poll |
| Remove `"role": "dining"` from the first tile in `content.json` | Welcome's Dining QR code shows "Dining" and no hours on the next content refresh |
| Remove `"dining_url"` from `content.json` | hide the Dining QR code on Welcome |
| Set `"hotel_id"` in `content.json` to Makati's ID, `87` | show the Makati photo instead of the Cebu one, on the next content refresh |
| Hold OK on the remote for 5 seconds | the admin PIN pad; the sample PIN is `1234` (`admin_pin_sha256` in `content.json`, hashed for hotel 85). Remove that line to see "No admin PIN is set" |
| Set `"clear_apps": true` | wipe streaming sign-ins, then POST `/cleared` (watch the log) |

`POST /register` accepts any box with a `hotel_id` and hands back a token, so
registration can be exercised without the dashboard. A box with no hotel ID
gets 400. To give the emulator one, open the app the way the setup script does:
`adb shell am start -n com.citg.welcome/.MainActivity --ei hotel_id 85`.
