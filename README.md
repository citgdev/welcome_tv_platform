# CITG Guest Welcome TV Platform

A small Android box behind each Crown Regency room TV shows a personalised welcome while
the room is occupied, the guest's bill behind a 4-digit PIN, and a standard hotel screen
once they check out.

```
Hotelogix PMS API  ->  CITG server (dining server + DB, tv_ tables)
                         |  /api/tv/*  (HTTPS, JSON, device token)
                         v
               Android box (Kotlin app)  --HDMI-->  room TV
```

**Read [`PROJECT_PLAN.md`](PROJECT_PLAN.md) first.** It holds every decision: the API, the
approved design, the hardware findings and the build order. Online copy of the spec:
<https://claude.ai/artifact/S9WENC2wWGzhpgAMxmSjqf>

## Folders

| Folder | What's in it |
| --- | --- |
| `android-app/` | The Android TV app — Kotlin, Compose for TV, package `com.citg.welcome` |
| `server-api/` | `/api/tv/*` contract (`openapi.yaml`) and the `tv_` table schema for the dining server |
| `mock-api/` | A zero-dependency fake server so the app can be built before the real one exists |
| `assets/` | Logo and hotel photos (not in the repo yet — see `assets/README.md`) |
| `docs/` | The approved screen designs and the open-items list |

## Running it

You need **Android Studio** (it brings the SDK and JDK 17) and **Node** (already here).

```powershell
node mock-api/server.js
```

Then open `android-app/` in Android Studio, let Gradle sync, and Run on an Android TV
emulator. The debug build already points at `http://10.0.2.2:8080/`, which is the mock
server as seen from the emulator. For a real box, put your laptop's LAN IP in
`android-app/app/build.gradle.kts` and connect with `adb connect <box-ip>:5555`.

The bill PIN in the mock data is **1234**. `mock-api/README.md` lists the things worth
testing — check-out, the server going away, the 3-minute idle timeout.

Once the SDK is installed the terminal build works too:

```powershell
cd android-app
.\gradlew.bat assembleDebug
```

> The Gradle wrapper **jar** is not in the repo. Android Studio writes it on the first
> sync; until then `gradlew.bat` won't run.

## Where things stand

The project is scaffolded to PROJECT_PLAN.md section 10 and has **not been compiled yet** —
there is no Android SDK on this machine. Expect to fix a dependency version or an import
on the first sync. `docs/TODO.md` lists what is left, and what is blocked on Hotelogix
access and on marketing's logo and photos.
