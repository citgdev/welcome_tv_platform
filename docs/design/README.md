# Design reference

`screens.html` is the approved design, as a browser page. Open it in Chrome or Edge and
each screen renders at its real 1280×720 size. It is the source of truth for colour,
spacing and type while building the Compose UI.

## Missing assets

Two images are referenced but **not in the repo** — drop them into the top-level
`assets/` folder:

| File | What it is | Needed |
| --- | --- | --- |
| `assets/photos/hotel.webp` | Hotel / tower photo for the background | At least 1920×1080 per property |
| `assets/logo/logo.png` | Crown Regency logo, **transparent background** | PNG or SVG from marketing |

Until they're there the page still renders; the photo area is just empty.

## The palette

| Token | Value | Used for |
| --- | --- | --- |
| Background | `#0E0E10` | Screen ground |
| Surface | `#1C1C1F` (80% alpha) | Cards, unfocused buttons |
| Brand red | `#D2232A` | Focused button, focused tile, balance due, accent rule, current PIN box |
| Soft red | `#FF6A6F` | Small labels on dark, error text |
| Text | `#FFFFFF` / `#C9C9CC` / `#8D8D93` | Primary / secondary / hints |
| Positive | `#8FD6A6` | Payment lines on the bill |
| Logo panel | white at **90%** | The angled top-left corner |

Fonts: **Playfair Display** for headings (guest name in italic), **Inter** for everything
else. Corners: 16 px on buttons, 18–22 px on cards. Keep a 5% safe margin on every edge —
some TVs crop the picture.

## Rules the screens encode

- No room number anywhere, and no "Dial 0" or stay-dates lines on Welcome, PIN or Bill.
- "Good evening" changes with the time of day.
- The welcome block sits low, just above the buttons.
- The focused item is the only red thing on screen, so it reads from across the room.
- Bill and PIN close after 3 minutes idle.

Everything here matches the Visual design section of the spec:
https://claude.ai/artifact/S9WENC2wWGzhpgAMxmSjqf
