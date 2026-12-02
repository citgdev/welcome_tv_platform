# CITG server — TV endpoints

The TV API is **not a new service**. It is a set of `/api/tv/*` endpoints added to the
dining system's existing cloud server and database, written in whatever language that
backend already uses.

```
Hotelogix API  ->  CITG server (dining server + DB)  ->  /api/tv/*  ->  TV box
```

## Ground rules

- **Separate tables.** Everything the TV feature stores lives in tables prefixed `tv_`
  (see `db/schema.sql`), so it never mixes with dining data.
- **Separate database user.** The TV endpoints connect with their own DB user that can
  only read and write the `tv_` tables. A bug on the TV side can't reach dining data.
- **Boxes never touch the database.** They only call the HTTPS API.
- **Hotelogix credentials stay on the server.** No box ever calls Hotelogix. If the
  dining system already has a Hotelogix connection, reuse it rather than adding a second.
- **Identity comes from the token, not the request.** The device token in the
  `Authorization: Bearer` header resolves to one hotel and one room. Never accept a room
  number from the box.

## Load

Every TV polls `GET /state` every 10 seconds and sends a heartbeat every 60.

| Rooms | State requests/sec |
| --- | --- |
| 100 | ~10 |
| 500 | ~50 |
| 1,000 | ~100 |

That is light **only if `/state` is answered from a cache** (Redis, or an in-process map
refreshed when Hotelogix data changes). Do not run a database query per poll.

## Endpoints

Full contract: `openapi.yaml`. Summary:

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/tv/register` | Swap a one-time setup code for a device token |
| GET | `/api/tv/state` | `occupied` / `vacant`, a version number, and `clear_apps` |
| GET | `/api/tv/content` | Hotel name, logo, photo, messages, info tiles |
| GET | `/api/tv/guest` | Guest name and stay dates (occupied rooms only) |
| POST | `/api/tv/folio` | PIN in, bill out. 401 wrong PIN, 429 locked |
| POST | `/api/tv/heartbeat` | Online/offline for the dashboard |
| POST | `/api/tv/cleared` | Box confirms guest data and sign-ins were wiped |

### The version number

`state.version` increases whenever anything about the room changes — check-in, check-out,
room move, a new photo. The box only re-downloads `content` and `guest` when it changes,
which keeps the polling cheap.

### Check-out

1. Hotelogix reports the check-out (webhook, or the next poll picks it up).
2. The server sets the room to `vacant` **and** `clear_apps: true`.
3. The box wipes the guest name and the YouTube / Netflix sign-ins, then calls `/cleared`.
4. The server sets `clear_apps` back to false.

### PIN lockout

5 wrong PINs within 10 minutes → `429` for that room until the window passes. Count
attempts server-side, in `tv_pin_attempts`; never trust the box to enforce it.

## Still to confirm with Hotelogix

- Does it offer check-in / check-out **webhooks**, or must the server poll? How often?
- Does its API expose the **folio** — line items, payments, balance?
- How does the guest get their PIN: printed on the key-card sleeve, or told at the desk?
