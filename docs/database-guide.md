# Guest TV database guide

Every table the Guest TV uses, what each column is for, and when its data is
written. Up to date on 2026-12-16 (after SQL 019).

The TV app never reads the database itself. It asks the server (`/api/tv/...`),
and only the server reads and writes these tables. The SQL scripts named here
are in the one-system-project repository, under `tv/sql/`.

## Contents

1. [Summary: purpose and when data goes in](#summary-purpose-and-when-data-goes-in)
2. [Who made which table](#who-made-which-table)
3. [Where the data lives](#where-the-data-lives)
4. [Columns that almost every table has](#columns-that-almost-every-table-has)
5. [M_Reference: the code list](#m_reference-the-code-list)
6. [The tables, one by one](#1-m_tvhotelcontent-one-row-per-hotel)
7. [profile_management: menu and access](#profile_management-menu-and-access)
8. [On the TV box itself](#on-the-tv-box-itself)
9. [How it fits together](#how-it-fits-together)
10. [How the server signals a box: StateVersion, ClearApps, StayKey](#how-the-server-signals-a-box-stateversion-clearapps-staykey)
11. [Columns removed](#columns-removed)

---

## Summary: purpose and when data goes in

| Table | Purpose | New rows are added when... | Rows change when... |
|---|---|---|---|
| **`M_TVHotelContent`** | The hotel's look: name, photo, languages, Wi-Fi, ordering link | **Automatically**, the first time anything happens for that hotel (a box registers, staff open Hotel Content, or a stay arrives). One row per hotel | Staff save **Hotel Content**, upload or remove the photo, set the ordering link on the **Dining tile**, or use **Send to all boxes** |
| **`M_TVBox`** | Each TV box: its hotel, room, online status and orders | **The box adds itself** on first start (`/api/tv/register`). Rarely, staff add one by hand on **TV Boxes** | Every few minutes (heartbeat: IP, version, last seen). Staff assign a room, rename or deactivate it. The server marks changes and check-out wipes. The stay watch updates it every minute |
| **`T_GuestStay`** | Who is in which room, and when they arrive and leave | **The front desk API** (Hotelogix) sends a reservation or check-in. Plan B: staff add one on **Guest Stays** (`MANUAL-`) | The API sends updates. The **stay watch** sets Checked Out when time passes. Staff edit or check out on Guest Stays and set the birthday on **Rooms** |
| **`M_WelcomeMessage`** | The text of the Welcome, Check-out Reminder and Birthday screens | The **first time** staff save that message on **Hotel Content** (up to 3 per hotel) | Staff edit the text or timing, or switch it on or off on Hotel Content |
| **`M_TVInfoTile`** | The tiles on the Hotel Info screen | Staff **add a tile** on **Hotel Info Tiles** | Staff edit, reorder, remove it, or tick it as the Dining tile. Translations are refreshed automatically |
| **`M_TVAppRelease`** | Uploaded TV app versions (APKs) | Staff **upload an APK** on **App Updates** | Staff edit notes or delete it |
| **`T_TVEventLog`** | History of what happened (for troubleshooting) | **Automatically, after almost every action** above (check-in, box assigned, photo uploaded...) | Never: rows are only added |
| **`M_Reference`** | The code list (statuses, message types) | Once, by setup SQL scripts | Never by the app |
| **`profile_management`** tables | The Guest TV menu, pages and access groups | Once, by setup SQL scripts (002, 006, 009, 013) | Staff in **User Access** |

**On each TV box** (stored on the box itself, not in the database):

| Box store | Purpose | Written when... |
|---|---|---|
| **DeviceStore** | The box's secret key, Box ID, hotel ID, language and saved warnings | At setup and registration. Warnings are saved as soon as they appear and cleared only when fixed |
| **ContentStore** | A copy of the hotel content and photo, for showing while offline | Each time the server reports a content change |
| **GuestStore** | The current guest's Welcome screen (encrypted), so it survives outages | When the server confirms a guest. Erased at check-out or when its time limits run out |

---

## Who made which table

### The head dev's tables (they existed before the Guest TV work)

The head dev created these when Dining moved into one database, `hotel_system`.
The Guest TV added columns to three of them.

| Head dev's table | Columns the head dev made | Columns added for the Guest TV |
|---|---|---|
| **`M_TVBox`** | `TVBoxID`, `UUID`, `PMBranchID`, `RoomNo`, `TVBoxName`, `IPAddress`, `MACAddress`, `DeviceToken`, `LastSeenAt`, `ReferenceTableStatusID`, the audit columns | `BoxCode`, `AppVersion`, `LastError`, `StateVersion`, `ClearApps` (SQL 008); `StayKey` (SQL 012); `AppReleaseID` (SQL 013) |
| **`T_GuestStay`** | `GuestStayID`, `UUID`, `PMBranchID`, `ExternalStayID`, `RoomNo`, `CustomerID`, `GuestFullName`, `CheckInDate`, `CheckOutDate`, `ReferenceStayStatusID`, `LastSyncedAt`, `ReferenceTableStatusID`, the audit columns | `BirthdayOnDate`, `BirthdayName` (SQL 008); `BirthMonthDay`, `BirthdayAuto` (SQL 010); `BirthdayWholeStay` (SQL 020); `CheckedOutByHandAt` (SQL 022) |
| **`M_WelcomeMessage`** | `WelcomeMessageID`, `UUID`, `PMBranchID`, `ReferenceMessageTypeID`, `WelcomeTitle`, `WelcomeMessage`, `ShowHoursAfterCheckIn`, `ReferenceTableStatusID`, the audit columns | `ShowMinutesBeforeCheckOut` (SQL 015) |
| **`M_Reference`** | The whole code list | No columns. One row: **MTB Birthday** (SQL 011, only if it wasn't there yet) |
| **`profile_management`**: `M_UserModule`, `M_UserMainGroup`, `M_UserGroup` | The whole menu and access system | No columns. Rows only: the Guest TV menu and pages, and the two Guest TV groups |

Other changes made to the head dev's tables:

- **`M_TVBox`:** `RoomNo` may be empty, because a box adds itself before staff
  pick its room. `DeviceToken` holds the SHA-256 fingerprint of the token,
  never the token itself. `BoxCode` has a unique key (all SQL 008).
- **`M_TVBox`:** `IPAddressManual` was added (SQL 014) and later removed again
  (SQL 016).
- **`M_WelcomeMessage`:** two of the head dev's own columns were dropped on
  2026-12-16 (SQL 019): `WelcomeImage` (never used) and
  `ShowHoursBeforeCheckOut` (replaced by `ShowMinutesBeforeCheckOut`).

### Tables made for the Guest TV

| Table | Made by | Later changes |
|---|---|---|
| **`M_TVHotelContent`** | SQL 008 | `AppReleaseID` added (SQL 013); `BrandName`, `HotelogixRef`, `HotelNameFromHotelogix` dropped (SQL 017); `BirthdayMessage` dropped (SQL 018) |
| **`M_TVInfoTile`** | SQL 008 | `IsHidden` (SQL 023) |
| **`T_TVEventLog`** | SQL 008 | none |
| **`M_TVAppRelease`** | SQL 013 | none |

---

## Where the data lives

| Place | What's there |
|---|---|
| **`hotel_system` database** | The 7 Guest TV tables, plus `M_Reference` |
| **`profile_management` database** | The Guest TV menu and pages, and who may open them |
| **The TV box itself** | A small local copy, so the TV keeps working during outages |

## Columns that almost every table has

| Column | Meaning | Filled by |
|---|---|---|
| `...ID` (e.g. `TVBoxID`) | The row's number, counting up | The database, automatically |
| `UUID` | A random unique code for the row | The server, when the row is made |
| `PMBranchID` | Which hotel: the branch ID from `M_Branch`. Makati (CRHM) = **87** | The server |
| `ReferenceTableStatusID` | **1 = Active, 2 = Inactive.** Rows are switched off, never deleted | The server, when staff switch something on or off |
| `DateAdded` / `AddedByUserID` | When the row was made, and by which staff login (empty = the system or a box) | The server |
| `DateUpdated` / `UpdatedByUserID` | When it last changed, and by whom | The server |

## M_Reference: the code list

| ID | Group | Code | Meaning |
|---|---|---|---|
| 1 | TableStatus | AC | Active |
| 2 | TableStatus | INS | Inactive |
| 31 | StayStatus | SSR | Reserved |
| 32 | StayStatus | SSI | Checked In |
| 33 | StayStatus | SSO | Checked Out |
| 34 | StayStatus | SSC | Cancelled |
| 35 | MessageType | MTW | Welcome |
| 36 | MessageType | MTR | Check-out Reminder |
| 37 | MessageType | MTB | Birthday |

---

## 1. M_TVHotelContent: one row per hotel

**Purpose:** everything about a hotel that the TVs show to every room.

**Inserted:** automatically, the first time anything happens for the hotel.
The branch code and name are copied from `M_Branch`.
**Updated:** by staff on **Hotel Content** and **Hotel Info Tiles**, and by
**App Updates**.

| Column | What it holds | When and how it's filled |
|---|---|---|
| `TVHotelContentID` | Row number | Automatic |
| `PMBranchID` | The hotel (87 = Makati) | Copied from `M_Branch` when the row is made |
| `BranchCode` | Short hotel code, e.g. `CRHM` | Copied from `M_Branch` |
| `HotelName` | The hotel name on the TV | First the branch name; then what staff type on **Hotel Content > Hotel Name** |
| `PhotoPath` | Where the uploaded background photo is saved (under `assets/tv/`). Empty = the app's built-in photo. The TV always shows the **whole** photo | Staff upload or remove it on Hotel Content |
| `DiningURL` | The online food ordering link, shown as the **Order Food QR** on the Dining tile | "Online Ordering Link" on the **Dining tile** in Hotel Info Tiles |
| `Languages` | Guest languages, e.g. `["en","fil","zh","ja","ko"]` | Hotel Content |
| `WifiSSID` | Wi-Fi name, shown as a QR on the Welcome screen | Hotel Content |
| `WifiPassword` | Wi-Fi password, inside the QR | Hotel Content (emptied when security is "none") |
| `WifiSecurity` | `WPA`, `WEP` or `nopass` | Hotel Content |
| `WifiHidden` | 1 = a hidden network | Hotel Content |
| `AdminPinHash` | SHA-256 of the **TV Settings PIN** (never the PIN itself). The TV asks for this PIN after OK is held for 5 seconds, before Android Settings open. Empty = no PIN: Settings can't be opened from the TV (added by SQL 021) | Hotel Content > **TV Settings PIN** |
| `AppReleaseID` | The app version every box of this hotel should install (points to `M_TVAppRelease`). Empty = none sent | App Updates > **Send to all boxes** |

---

## 2. M_TVBox: one row per TV box

**Purpose:** each Android box: which hotel and room it's in, whether it's
online, and what it should do next.

**Inserted:** by the **box itself** when the app first starts
(`/api/tv/register`), with its Box ID and no room. Rarely, staff add one by
hand (a name with no Box ID), which TV Boxes flags.
**Updated:** by the box's heartbeat every few minutes, by staff on
**TV Boxes**, and by the server and the stay watch.

| Column | What it holds | When and how it's filled |
|---|---|---|
| `TVBoxID` | Row number | Automatic |
| `BoxCode` | The Box ID, `BOX-<Android ID>`. This is how staff identify a box | The box, when it registers |
| `PMBranchID` | The hotel the box belongs to | At registration; staff can move it |
| `RoomNo` | The room. Empty = not placed yet. One box per room | Staff, on TV Boxes |
| `TVBoxName` | A name staff can give it | Staff, on TV Boxes |
| `IPAddress` | The box's network address, as last seen | The box's heartbeat (automatic only; fix it with DHCP reservations) |
| `MACAddress` | The box's network card ID | The box reports it |
| `DeviceToken` | A **fingerprint (SHA-256)** of the box's secret key, never the key itself | The server, at registration |
| `LastSeenAt` | Last time the box checked in. If it's old, TV Boxes shows the box as **offline** | The box's heartbeat |
| `AppVersion` | App version on the box, e.g. `1.0.8` | The box's heartbeat |
| `LastError` | The last problem the box reported | The box |
| `StateVersion` | A "something changed" number. The server bumps it; the box sees it and reloads | The server, on every change for that box |
| `ClearApps` | 1 = wipe YouTube and Netflix sign-ins (check-out). The box does it and reports back, then it's 0 | The server at check-out; the box clears it |
| `StayKey` | What the box was last told about its room, e.g. `309\|<stay ID>\|<code>`, or `309\|-` when vacant. **Never a name** | The stay watch, every minute |
| `AppReleaseID` | An app version to **try on this one box first**. Clears itself once the box runs it | App Updates > **Try on one box** |
| `ReferenceTableStatusID` | 2 = **made inactive** on TV Boxes. The box still checks in but shows Vacant | Staff, with the power button |

---

## 3. T_GuestStay: one row per guest stay

**Purpose:** who is in which room, and when they arrive and leave. The TV picks
Welcome or Vacant from this.

**Inserted, three ways:**

1. **Normally by the front desk API.** The head dev's Hotelogix link writes each
   reservation and check-in.
2. **Plan B:** staff add one on **Guest Stays** (ID `MANUAL-...`). When the API
   sends its own stay for that room, the API wins and the manual one ends.
3. A test command on the server (`manage.py tv_stay`).

**Updated:** by the API, by the **stay watch** (every minute it checks out stays
whose time has passed), and by staff on Guest Stays and Rooms.

| Column | What it holds | When and how it's filled |
|---|---|---|
| `GuestStayID` | Row number | Automatic |
| `ExternalStayID` | The stay's ID in the front desk system. `MANUAL-...` = added by staff; `AUTO-...` = the sender gave none | The API, or Guest Stays |
| `RoomNo` | Room number, matched to `M_TVBox.RoomNo` | The API, or Guest Stays |
| `CustomerID` | The guest's ID in the front desk system, if sent | The API |
| `GuestFullName` | The name on the Welcome screen | The API, or Guest Stays |
| `CheckInDate` / `CheckOutDate` | Arrival and departure. They control when the messages show. **Never displayed on the TV** | The API, or Guest Stays |
| `ReferenceStayStatusID` | 31 Reserved / 32 Checked In / 33 Checked Out / 34 Cancelled. Only **32** shows the guest on the TV | The API; the stay watch sets 33; staff on Guest Stays |
| `LastSyncedAt` | When the API last sent this stay | The API |
| `BirthdayOnDate` | "Birthday Today": staff turned the greeting on **for that one day**. It shows only on that date | **[Staff – Rooms]** |
| `BirthdayName` | The name on the birthday screen, e.g. "Rey". Empty = the TV uses the guest's own name (`GuestFullName`) | **[Staff – Rooms]** |
| `BirthMonthDay` | The guest's birthday as `MM-DD` (**never the year**). The greeting starts **by itself** on that day, if `BirthdayAuto` = 1 | **[Hotelogix]** from the date of birth (`dob`); or **[Staff – Guest Stays]** (birthday date on Add/Edit Stay) |
| `BirthdayAuto` | The on/off switch for that automatic greeting: 1 = start it on the birthday, 0 = staff switched it off. Default 1. Does nothing while `BirthMonthDay` is empty | **[Default 1]**; **[Staff – Rooms]** sets 0 (birthday Off); **[Staff – Guest Stays]** sets it back to 1 when the birthday is changed |
| `BirthdayWholeStay` | 1 = the greeting shows **every day of the stay**, not just one day (added by SQL 020) | **[Staff – Guest Stays]** ("Every day of the stay"); **[Staff – Rooms]** clears it when the birthday is switched Off |
| `CheckedOutByHandAt` | When staff checked the stay out by hand. If the API later writes the stay as 32 Checked In again, the server sets it back to 33 before any TV reads it, without wiping the next guest's sign-ins (added by SQL 022) | Staff, on Guest Stays (**Check out**) |

**Birthday sources:** **[Hotelogix]** = written by the API from the front desk; **[Staff – Rooms]** = the Rooms page (Birthday Today / On-Off / name to greet); **[Staff – Guest Stays]** = the Guest Stays page (Add/Edit Stay). The TV shows the birthday screen only while the guest is checked in (32), when **any** of these is true: `BirthdayOnDate` is today, **or** `BirthdayWholeStay` = 1, **or** `BirthdayAuto` = 1 and today is `BirthMonthDay`.

---

## 4. M_WelcomeMessage: the hotel's messages

**Purpose:** the text on the guest screens, **up to three rows per hotel**:

| Type | When the TV shows it |
|---|---|
| **35 Welcome** | After check-in |
| **36 Check-out Reminder** | Shortly before check-out |
| **37 Birthday** | All day on the birthday |

**Inserted:** the first time staff save that message on **Hotel Content**.
**Updated:** each later save. Switching a message off sets the status to 2, and
the text is kept.

| Column | What it holds | When and how it's filled |
|---|---|---|
| `WelcomeMessageID` | Row number | Automatic |
| `ReferenceMessageTypeID` | 35 / 36 / 37 | The server, when the row is first made |
| `WelcomeTitle` | The heading, e.g. `Happy Birthday, {GuestName}` | Hotel Content |
| `WelcomeMessage` | The body. `{GuestName}` becomes the guest's name. Room number and dates are **not allowed** | Hotel Content |
| `ShowHoursAfterCheckIn` | **Welcome:** show it this many hours after check-in (empty = the whole stay; maximum 720) | Hotel Content |
| `ShowMinutesBeforeCheckOut` | **Reminder:** show it this many minutes before check-out (1 minute to 3 days). Staff pick Hours or Minutes; it's always saved as minutes | Hotel Content |
| `ReferenceTableStatusID` | 1 = message on, 2 = off | The on/off switch on Hotel Content |

---

## 5. M_TVInfoTile: the Hotel Info tiles

**Purpose:** the tiles on the TV's **Hotel Info** screen. The Check-out tile
isn't a row: it's built from the stay.

**Inserted:** staff add a tile on **Hotel Info Tiles**.
**Updated:** edits, reordering, removal (set inactive), and ticking it as the
Dining tile.

| Column | What it holds | When and how it's filled |
|---|---|---|
| `TVInfoTileID` | Row number | Automatic |
| `SortOrder` | Position on the screen | Staff drag to reorder |
| `TileKey` | The label, e.g. `Breakfast` | Staff |
| `TileValue` | The main line, e.g. `6:00 - 10:00 AM` | Staff |
| `TileDetail` | An optional extra line | Staff |
| `TileRole` | `dining` = **the Dining tile** with the Order Food QR. Only one per hotel | Staff tick "This is the Dining tile" |
| `IsHidden` | 1 = **hidden from the TV**, but still listed on Hotel Info Tiles. A hidden Dining tile hides its Order Food QR too | Staff, the eye button on Hotel Info Tiles (SQL 023) |
| `Translations` | The tile in other languages, e.g. `{"ja": {...}}` | Translated automatically (Azure) on save |

---

## 6. M_TVAppRelease: uploaded app versions

**Purpose:** each TV app file uploaded on **App Updates**, so the boxes can
update themselves.

**Inserted:** staff upload an APK. The version is read from the file.

| Column | What it holds | When and how it's filled |
|---|---|---|
| `TVAppReleaseID` | Row number | Automatic |
| `VersionCode` | Android's version number (e.g. 10). A box only installs a **higher** one | Read from the APK |
| `VersionName` | The version staff see, e.g. `1.0.8` | Read from the APK |
| `FilePath` | Where the APK is saved on the server | The server |
| `FileSize` | Size in bytes | The server |
| `FileSHA256` | The file's fingerprint; the box checks it before installing | The server |
| `Notes` | What's new | Staff |
| `IsTestBuild` | 1 = a debug build: "Try on one box" only | Read from the APK |
| `ReferenceTableStatusID` | 2 = deleted from App Updates | Staff |

---

## 7. T_TVEventLog: the activity history

**Purpose:** a record of what happened, for troubleshooting. **Never a guest's
name.** Rows are only ever added.

| Column | What it holds |
|---|---|
| `TVEventLogID` | Row number |
| `PMBranchID` / `RoomNo` | Which hotel and room |
| `EventCode` | What happened (list below) |
| `EventDetail` | A short note |
| `AddedByUserID` | The staff member (empty = the system or a box) |
| `DateAdded` | When |

Event codes by area:

- **Stays:** `check_in`, `check_out`, `stay_changed`, `stay_handed_over`,
  `birthday_set`
- **Boxes:** `box_added`, `box_assigned`, `box_unassigned`, `box_moved_out`,
  `box_room_released`, `box_details`, `box_id_filled`, `box_inactive`,
  `box_active`, `cleared`
- **Content:** `content_saved`, `photo_uploaded`, `photo_removed`,
  `tile_saved`, `tile_removed`, `tile_hidden`, `tile_shown`, `tiles_reordered`
- **App updates:** `app_uploaded`, `app_sent`, `app_send_stopped`, `app_try`,
  `app_try_done`, `app_try_stopped`, `app_deleted`

---

## profile_management: menu and access

Filled once by SQL scripts:

| Script | What it did |
|---|---|
| 002 | Created the menu |
| 006 | Created the Staff group |
| 009 | Added the Guest Stays page |
| 013 | Added the App Updates page |

| Table | What the Guest TV added |
|---|---|
| `M_UserModule` | The **Guest TV** menu (ModuleID 21 on live) and its pages: TV Boxes, Rooms, Hotel Content, Hotel Info Tiles, Guest Stays, App Updates |
| `M_UserMainGroup` | Main group `MGRPTV` |
| `M_UserGroup` | **GR79TV - Dining Guest TV Technical** (every page) and **GR79TVR - Dining Guest TV Staff** (selected pages) |

Which group may open which page is set in **User Access > Assign Modules**.

---

## On the TV box itself

| Store | What it holds | Written when... | Erased when... |
|---|---|---|---|
| **DeviceStore** | Secret key, Box ID, hotel ID, chosen language, and the saved staff warnings | Setup and registration; a warning the moment it appears | The key, when the server refuses it (the box then registers again). A warning only when its problem is fixed |
| **ContentStore** | The last hotel content and photo | Each time the server reports a content change | Replaced by the next content |
| **GuestStore** | The current guest's Welcome screen and language (encrypted) | When the server confirms a guest | At check-out, or when its time limits run out (end of the check-out day, 48 hours at most) |

---

## How it fits together

**A guest checks in to room 309:**

1. The API writes `T_GuestStay` with status 32.
2. Within a minute the stay watch updates `M_TVBox.StayKey` and bumps
   `StateVersion`.
3. The box reloads. The server sends:
   - the guest's name, from `T_GuestStay`;
   - the Welcome text, from `M_WelcomeMessage` type 35;
   - the photo, languages and Wi-Fi, from `M_TVHotelContent`;
   - the tiles, from `M_TVInfoTile`.
4. The box saves the guest in **GuestStore**, and a `check_in` row goes into
   `T_TVEventLog`.

**Before check-out:**

- From `ShowMinutesBeforeCheckOut` minutes before `CheckOutDate`, the TV shows
  the Check-out Reminder (type 36).

**At check-out time:**

1. The stay watch sets the stay to 33 and `ClearApps` = 1.
2. The TV wipes the YouTube and Netflix sign-ins, erases GuestStore, reports
   back, and shows Vacant.

---

## How the server signals a box: StateVersion, ClearApps, StayKey

These three are **columns on each box's row in `M_TVBox`**. They are never
inserted on their own. When a box registers, its row is created with starting
values (`StateVersion` = the current time, `ClearApps` = 0, `StayKey` empty).
After that, the **server updates them** as things happen. Together they're how
the server tells a box "something changed, look again" without connecting to
the box: the box only ever asks the server.

A `StateVersion` of **1** is not a box that just registered: a box never
registers with 1. It's a row that was already in `M_TVBox` before SQL 008 added
the column (1 is the column's default), and that nothing has changed since.

### StateVersion: "something changed, reload"

**What it is:** a number that changes whenever anything the TV shows changes.
The server sets it to the current time in milliseconds, so it's always a new,
bigger number.

**Why it's needed:** the box asks the server "what's my version?" about every
10 seconds. That's cheap. Only when the number differs from the one the box
last loaded does it download everything again: guest, messages, photo, tiles.
Without it, 500 boxes would download everything every 10 seconds.

**When the server changes it:**

| What happened | Which boxes |
|---|---|
| Staff save Hotel Content, upload a photo, or edit tiles | **Every box of the hotel** |
| A guest checks in, checks out, or their name, dates or birthday change | **The box in that room** |
| Staff assign, move or deactivate a box on TV Boxes | **That box** |

### ClearApps: "wipe the guest's Netflix and YouTube"

**What it is:** a yes/no flag, 1 or 0.

**Why it's needed:** a guest may sign in to Netflix or YouTube on the TV. When
they leave, the next guest must not find their account. The server can't reach
into the box, so it leaves this flag for the box to find.

**When it's set to 1:**

- The guest checks out: by the front desk API, by staff on Guest Stays, or by
  the stay watch when check-out time passes.
- The stay watch sees that the guest the TV showed is gone and a different
  guest (or nobody) is there now.
- A box is moved out of a room, or **made inactive** on TV Boxes.

**When it goes back to 0:** on the box's next check (within about 10 seconds),
it sees `ClearApps` = 1. It then:

1. forgets the guest's name;
2. wipes the Netflix and YouTube sign-ins;
3. tells the server "done" (`/api/tv/cleared`). Only then does the server set
   the flag back to **0**.

If the box is off at that moment, the flag stays 1 and the wipe happens as soon
as the box is back on.

### StayKey: "what this TV was last told about its room"

**What it is:** a short note of the room's guest situation as the TV last knew
it:

| Example | Meaning |
|---|---|
| `309\|1520\|a3f9c2...` | Room 309, guest stay #1520, plus a 16-character code made from the guest's name, dates and birthday |
| `309\|-` | Room 309 was vacant |
| empty | Not checked yet (a new box) |

**It never contains the guest's name.** The code is a one-way fingerprint: it
shows that something changed, but can't be turned back into a name.

**Why it's needed:** the front desk API writes stays straight into
`T_GuestStay` without telling the TV system. The **stay watch** runs every
minute and, for each box with a room, compares the room's stay as it is now
against the box's `StayKey`:

| Comparison | What the stay watch does |
|---|---|
| Same | Nothing |
| A guest arrived (`309\|-` > `309\|1520\|...`) | Saves the new key and bumps `StateVersion`, so the TV shows Welcome |
| The guest left or was replaced (`1520` > `-` or `1533`) | Saves the new key, bumps `StateVersion`, and sets **`ClearApps` = 1** |
| Same guest, but the name, dates or birthday changed (the code differs) | Saves the new key and bumps `StateVersion`, so the TV shows the correction. No wipe, because it's the same guest |
| Empty, or for another room (a new or moved box) | Just notes it and reloads. **No wipe**, because it doesn't know whose sign-ins are on the box |

**When it's written:** by the stay watch every minute, whenever something
differs. Also immediately whenever the server itself changes a room's guest (a
check-in or check-out from the back office), so the stay watch doesn't act on it
a second time.

### An example: room 309 over one stay

| Time | What happens | `StayKey` | `StateVersion` | `ClearApps` |
|---|---|---|---|---|
| Box set up | The box registers itself | *(empty)* | the current time | 0 |
| Next minute | Stay watch: room is vacant | `309\|-` | new | 0 |
| 14:00 | API checks in Josh (stay 1520); within a minute the stay watch notices | `309\|1520\|a3f9...` | new: TV shows "Welcome, Josh" | 0 |
| 18:00 | Front desk corrects his name | `309\|1520\|7c1e...` | new: TV shows the corrected name | 0 |
| Next day 12:00 | Check-out time passes; the stay watch checks him out | `309\|-` | new: TV shows Vacant | **1** |
| ~10 seconds later | The box wipes Netflix and YouTube and reports "done" | `309\|-` | unchanged | **0** |

**In short:**

- **`StateVersion`** tells a box *that* something changed.
- **`StayKey`** lets the server notice guest changes that came straight from
  the front desk.
- **`ClearApps`** makes sure the guest's streaming accounts are wiped when they
  leave.

---

## Columns removed

The server code stops using a column first; the drop-column SQL runs on live
**after** that server update. Once a column is dropped, the server can't go
back to code older than that update.

| Table | Column | Why | SQL |
|---|---|---|---|
| `M_TVBox` | `IPAddressManual` | Box IPs are automatic only (use DHCP reservations) | 016 |
| `M_TVHotelContent` | `BrandName` | The line above the Vacant headline; replaced by a time-of-day greeting | 017 |
| `M_TVHotelContent` | `HotelogixRef` | Never filled or read | 017 |
| `M_TVHotelContent` | `HotelNameFromHotelogix` | Never set: the front desk API sends no hotel name | 017 |
| `M_TVHotelContent` | `BirthdayMessage` | Moved to `M_WelcomeMessage` (type 37) by SQL 011 | 018 |
| `M_WelcomeMessage` | `WelcomeImage` | Never used | 019 |
| `M_WelcomeMessage` | `ShowHoursBeforeCheckOut` | Replaced by `ShowMinutesBeforeCheckOut` (SQL 015) | 019 |
