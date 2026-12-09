# Hotelogix: the guest record

What Hotelogix sends for one guest of a booking (shared 2026-12-09). The values are Hotelogix's own
example, not a real guest:

```json
{
  "id": "V0lxQm1wYS9RQk82emFObTFHcUdWZz09",
  "guestId": "OXNJNWQ3WmI5VWpkQU9JRVZrS2tkdz09",
  "isPrimary": "Yes",
  "isSharer": "Yes",
  "type": "Adult",
  "ciDate": "2019-11-23",
  "coDate": "2019-11-24",
  "status": "RESERVE",
  "code": "P1131",
  "Title": "",
  "firstName": "Mick",
  "lastName": "Foley",
  "mobile": "98999999",
  "email": "mick@gmail.com",
  "dob": "Oct 10, 1977"
}
```

## Where each field goes

| Field | Use | Where |
|---|---|---|
| `id` | The stay's Hotelogix ID: finds the same stay again, also after a room move | `T_GuestStay.ExternalStayID` (`external_id` of `apply_stay` / `sync_stays`) |
| `guestId` | The guest's Hotelogix ID | **Doesn't fit:** it is text, `T_GuestStay.CustomerID` is BIGINT. Head dev to decide (see below). |
| `isPrimary` | `Yes`: the guest the TV greets when a room has several guests | Not used yet: `sync_stays` greets the guest who checked in first |
| `isSharer` | Shares the room with the primary guest | Not stored. A sharer never replaces the primary guest on the TV. |
| `type` | `Adult` / `Child` | Not stored. A child is never the greeted guest. |
| `ciDate`, `coDate` | Check-in and check-out **dates, no time** | `CheckInDate`, `CheckOutDate`. Date only: the stay runs until the end of the check-out day, unless the check-out comes first (`end_stay`). |
| `status` | `RESERVE` = Reserved | `ReferenceStayStatusID`: `RESERVE` → SSR. The other values (check-in, check-out, cancelled, no-show) are not known yet. |
| `code` | The reservation code (`P1131`) | Not stored. The TV doesn't need it. |
| `Title`, `firstName`, `lastName` | The guest's name | `GuestFullName`: `Title firstName lastName`, without the empty parts, at most 100 characters |
| `mobile`, `email` | Contact details | **Never stored and never sent to a TV.** The Guest TV has no use for them. |
| `dob` | Date of birth, as `Oct 10, 1977` (month name, day, year) | Only the month and day: `T_GuestStay.BirthMonthDay` (`birth_date` of `apply_stay` / `sync_stays`). See "Date of birth" below. |

## Not in this record

- **The room number.** The TV needs it most. It is probably on the booking or room level of the answer:
  ask Hotelogix where.
- **Check-in and check-out times.** Only dates. Ask whether the actual check-in time and the
  check-out time (e.g. 12:00) are available elsewhere.
- **The hotel ID and hotel name.** On the booking level too, probably.

## Date of birth

**Decided 2026-12-09: automatic, plus the staff switch.** Built:

- The greeting starts by itself on the guest's birthday during the stay, for that whole day.
- **Only the month and day are kept** (`10-10`), never the year or the full date:
  `T_GuestStay.BirthMonthDay` (`tv/sql/010_guest_birthday.sql`, a new column on the head dev's table).
- Staff can still switch it **on** for any day ("Birthday Today" on Rooms), or **off** on the birthday:
  that sets `BirthdayAuto` to 0 and stops the automatic greeting for the rest of the stay.
- Read formats: `Oct 10, 1977`, `October 10, 1977`, `1977-10-10`. `10/11/1977` is refused (month or day
  first?). Empty or unreadable: the one already stored is kept; none means the staff switch only.
- 29 February: greeted on 28 February in other years.
- Rooms shows the birthday ("Dec 9, Automatic") and, on the day, whether it came from Hotelogix or staff.
- The date of birth is never written to the event log.

## Questions for Hotelogix / the head dev

1. Where is the room number (and the hotel), and is there a check-in / check-out time?
2. Every `status` value, and what each means.
3. Is `dob` always in the form `Oct 10, 1977`, and is it empty or missing when unknown?
4. Head dev: `guestId` is text. Change `CustomerID` to a text column, add a new column, or leave it empty?
5. Head dev: we added `BirthMonthDay` and `BirthdayAuto` to `T_GuestStay` (`tv/sql/010`). Run it on production.
