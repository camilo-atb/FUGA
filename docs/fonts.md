# Fonts

Task 19.1, decision D27 (approved 28 Nov 2026). Both families are packaged in the app (`app/src/main/res/font`). Nothing is downloaded: no `fontProvider`, no `ui-text-google-fonts`, no new dependency, no INTERNET.

## What ships

| Resource | Family and style | Source | Bytes |
|---|---|---|---|
| `figtree_regular.ttf` | Figtree 400, static | `Figtree[wght].ttf` | 26,624 |
| `figtree_medium.ttf` | Figtree 500, static | `Figtree[wght].ttf` | 26,644 |
| `figtree_semibold.ttf` | Figtree 600, static | `Figtree[wght].ttf` | 26,636 |
| `fraunces_soft_regular.ttf` | Fraunces 400, SOFT 100, WONK 0, opsz 28, static | `Fraunces[SOFT,WONK,opsz,wght].ttf` | 44,464 |

Figtree is the voice of the app (titles, buttons, labels, body). Fraunces is used only for the person's own text: Intentions and the names of Spaces they named. Original variable files: Figtree 62,712 bytes, Fraunces 360,440 bytes.

Fraunces opsz 28: the Fraunces styles are 30/40 sp (`intencionDisplay`) and 22/30 sp (`intencionMedia`). 28 is inside that range and close to the largest use, so the display shapes stay sturdy enough for the 22 sp lists. A single value keeps the file static.

## Licenses

- Both families are SIL Open Font License 1.1. The `OFL.txt` of each family was read: the notices are `Copyright 2022 The Figtree Project Authors (https://github.com/erikdkennedy/figtree)` and `Copyright 2018 The Fraunces Project Authors (https://github.com/undercasetype/Fraunces)`. Neither copyright line declares a Reserved Font Name, so the modified (instanced and subset) files may keep the family names.
- The unmodified OFL text of each family ships in the app as `app/src/main/assets/licenses/OFL-Figtree.txt` and `OFL-Fraunces.txt` (they are inside the APK under `assets/licenses/`).
- The app has no licenses or About screen yet, so no screen mentions them. Adding a line there is left to a later task if the owner wants one.

## Source

- Repository: `https://github.com/google/fonts`, branch `main`, files fetched on 28 Nov 2026 from `ofl/figtree` and `ofl/fraunces` (`.../raw/main/ofl/<family>/<file>`).
- Last commit touching each directory at download time: `ofl/figtree` a60a77e14f28abd4ef243a1b5dfc48df0cec5205 (2026-03-03), `ofl/fraunces` 4024282d9b0cffcdb8e3024560862746178d741f (2026-02-27).
- Tool: fontTools 4.69.1 (with brotli 1.2.1), Python 3.14.5, installed in a virtual environment. It is a one-time developer tool, not a project dependency. Work files are in `scratch/fonts` (not committed).

## Commands

```python
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
from fontTools import subset

U = "U+0020-007E,U+00A0-00FF,U+0100-017F,U+2010-2027,U+2030-205E,U+20AC"

def sub(t, out):
    o = subset.Options()
    o.layout_features = ['kern', 'liga', 'calt', 'ccmp', 'locl', 'mark', 'mkmk']
    o.name_IDs = [0, 1, 2, 3, 4, 5, 6, 13, 14, 16, 17]
    o.notdef_outline = True; o.hinting = False; o.glyph_names = False
    o.drop_tables += ['DSIG']
    s = subset.Subsetter(o); s.populate(unicodes=subset.parse_unicodes(U)); s.subset(t); t.save(out)

for w, n in [(400, 'regular'), (500, 'medium'), (600, 'semibold')]:
    t = instancer.instantiateVariableFont(TTFont('figtree_vf.ttf'), {'wght': w}, updateFontNames=True)
    sub(t, f'figtree_{n}.ttf')

t = instancer.instantiateVariableFont(TTFont('fraunces_vf.ttf'), {'wght': 400, 'SOFT': 100, 'WONK': 0, 'opsz': 28}, updateFontNames=False)
sub(t, 'fraunces_soft_regular.ttf')
# Then the Fraunces name table was set by hand (family Fraunces, style Regular, PostScript name Fraunces-Regular, weight class 400),
# because the default instance names read "Fraunces 9pt Black".
```

Subset: Basic Latin, Latin-1 Supplement, Latin Extended-A, general punctuation (U+2010 to 2027, U+2030 to 205E) and the euro sign. Layout features present in the result: Figtree `kern` (GPOS) and `locl` (GSUB); Fraunces `kern` and `liga`. The source fonts have no `calt`.

## Glyph coverage (fontTools, cmap)

Checked for every shipped file: ñ Ñ á é í ó ú Á É Í Ó Ú ü Ü ¿ ¡ « » … — – “ ” ‘ ’ €, digits and `. , ; : ! ? ( ) -`. Result: **no missing glyph in any of the four files** (`missing []`). No `fvar` table remains in any file (all static).

The same check also runs in the JVM test `FugaTypographyTest.everyShippedFontCoversTheSpanishCharacters`, which reads the format 4 cmap of each `.ttf`.

## Size

APK `app/build/outputs/apk/debug/app-debug.apk`: 35,800,385 bytes before (the debug APK already in the build folder, built before this task) and 36,633,082 bytes after. The raw difference (832,697) is not only fonts: the earlier APK predates other commits. Measured from the APK itself, the four font entries are 124,368 bytes uncompressed and 73,061 bytes compressed (15,786 + 15,855 + 15,809 + 25,611), plus 4,103 compressed bytes for the two license files. Device check, manual and not done: ñ, tildes, ü, ¿, ¡ on screen.
