# assets

Brand artwork shared by the design page and the app. **None of it is in the repo yet** —
the logo and photo used while designing were cut out of a small 1081×325 web banner and
are placeholders only (plan section 5).

| Put here | What is needed |
| --- | --- |
| `logo/logo.png` | The official Crown Regency mark, **transparent background**, PNG or SVG, at least 600 px wide |
| `photos/hotel.webp` | The hotel / tower photo, at least **1920×1080**, one per property |

Once `logo/logo.png` and `photos/hotel.webp` exist, `docs/design/screens.html` renders the
approved screens exactly as approved.

## In production these are served, not bundled

The app does **not** ship these files. `GET /api/tv/content` returns `logo_url` and
`photo_url`, and the box downloads and caches them (Coil, disk cache). That way each
property gets its own photo, and marketing can change it from the dashboard without a new
APK.

The copies here are for the design page and for seeding the dashboard.
