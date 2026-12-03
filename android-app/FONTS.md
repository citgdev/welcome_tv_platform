# Fonts

Plan section 5: headings in **Playfair Display**, body in **Inter**.

The `.ttf` files are not in the repo (licence files ship with the download). Put them
in `app/src/main/res/font/` with these exact lowercase names, then `ui/theme/Type.kt`
picks them up:

| File | Download |
| --- | --- |
| `playfair_display_medium.ttf` | https://fonts.google.com/specimen/Playfair+Display (weight 500) |
| `playfair_display_medium_italic.ttf` | same family, 500 italic |
| `inter_regular.ttf` | https://fonts.google.com/specimen/Inter (weight 400) |
| `inter_medium.ttf` | Inter, weight 500 |
| `inter_semibold.ttf` | Inter, weight 600 |

Android resource names allow only lowercase letters, digits and underscores, and
`res/font/` may hold only `.ttf`, `.otf`, `.ttc` or `.xml` files. That is why this note
lives here and not in that folder: any other file there fails the Gradle build.

Until the files are added, `Type.kt` falls back to the system default, so the app still
builds and runs — it just won't match the approved screens.
