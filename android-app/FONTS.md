# Fonts

Plan section 5: headings in **Playfair Display**, body in **Inter**.

The files are in `app/src/main/res/font/`, one static file per weight the design uses:

| File | Font, weight |
| --- | --- |
| `playfair_display_medium.ttf` | Playfair Display 500 |
| `playfair_display_medium_italic.ttf` | Playfair Display 500 italic |
| `playfair_display_semibold.ttf` | Playfair Display 600 (the balance due) |
| `inter_regular.ttf` | Inter 400 |
| `inter_medium.ttf` | Inter 500 |
| `inter_semibold.ttf` | Inter 600 (info tile values) |

Both are SIL Open Font License; the licence texts are in `android-app/licenses/`.

## Where they came from

They were cut from the variable fonts in google/fonts
(`ofl/inter/Inter[opsz,wght].ttf`, `ofl/playfairdisplay/PlayfairDisplay[wght].ttf` and
`PlayfairDisplay-Italic[wght].ttf`) with fontTools:

```
fonttools varLib.instancer Inter[opsz,wght].ttf wght=600 opsz=14 -o inter_semibold.ttf
```

Static files are used, not the variable ones, because Android did not apply the
variable font's weight to a resource font: SemiBold text came out Regular.

To add a weight, cut it the same way and add a `Font(...)` line to `CitgFonts` in
`ui/theme/Type.kt`.

Android resource names allow only lowercase letters, digits and underscores, and
`res/font/` may hold only `.ttf`, `.otf`, `.ttc` or `.xml` files. That is why this note
lives here and not in that folder: any other file there fails the Gradle build.
