# Fonts

Plan section 5: headings in **Playfair Display**, body in **Inter**.

The `.ttf` files are not in the repo (licence files ship with the download). Put them
here with these exact lowercase names, then `ui/theme/Type.kt` picks them up:

| File | Download |
| --- | --- |
| `playfair_display_medium.ttf` | https://fonts.google.com/specimen/Playfair+Display (weight 500) |
| `playfair_display_medium_italic.ttf` | same family, 500 italic |
| `inter_regular.ttf` | https://fonts.google.com/specimen/Inter (weight 400) |
| `inter_medium.ttf` | Inter, weight 500 |
| `inter_semibold.ttf` | Inter, weight 600 |

Android resource names allow only lowercase letters, digits and underscores.

Until the files are added, `Type.kt` falls back to the system default, so the app still
builds and runs — it just won't match the approved screens.
