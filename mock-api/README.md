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
> (`/state`, `/folio`). `server.js` handles the POST endpoints and the status
> codes the PIN screen depends on.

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
| `folio.json` | `POST /folio` |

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
| PIN `1234` | open the bill |
| Any other PIN | say the PIN didn't match |
| Five wrong PINs | show "Please contact the front desk" (429) |
| Set `"clear_apps": true` | wipe streaming sign-ins, then POST `/cleared` (watch the log) |
| Leave the bill open 3 minutes | return to Welcome by itself |

`POST /register` accepts any code and hands back a token, so the setup screen
can be exercised without the dashboard.
