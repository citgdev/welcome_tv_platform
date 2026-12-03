# CITG Guest Welcome TV Platform

Read `PROJECT_PLAN.md` first: it holds every decision, the API, the approved design and the build order.

- Android TV app: Kotlin + Jetpack Compose for TV, package `com.citg.welcome`, minSdk 28, in `android-app/`.
- The app talks only to the CITG server's `/api/tv/*` endpoints. It never calls Hotelogix directly and never stores Hotelogix credentials.
- During development, use the fake responses in `mock-api/` (`node server.js` inside that folder; port 8080). Not `npx serve`: it answers only GET, so the PIN/folio flow can't work.
- Match the approved screens in `docs/design/` (cr-1 … cr-5) and the colours and fonts in PROJECT_PLAN.md section 5.
- Never show the room number, stay dates or "Dial 0" lines on the Welcome, PIN or Bill screens.
- The bill is behind a 4-digit PIN and is never cached on the box.
- Developer machine is Windows (PowerShell). If `claude` is blocked by the execution policy, use `claude.cmd`.
