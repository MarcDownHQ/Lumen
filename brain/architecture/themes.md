# Themes

A theme is the whole look of Lumen: what is drawn behind the logo, how the logo dances, the light
every effect is made of, and the settings that belong to it. Choose one in Lumen settings › Browse themes.
Lumen saves its ID in the `theme` preference.

## The interfaces

- `Theme`: an id, a name in the TV's language (`name(context)`), `backdrop(context, scale)`, and three defaults: `palette()` (Space's),
  `choreography()` (`Stage.COSMOS`, meteors and starbursts, or `Stage.FIREWORKS`, rockets and
  shells, which picks the logo's holds and exits) and `options()` (none).
- `Option`: one of a theme's own settings, a row of choices kept as an int under its own key; its
  label and values are string resources, so they are translated
  ([../features/languages.md](../features/languages.md)).
  Lumen settings › Backdrop lists what every theme shares (Animations, Motion, Parallax, Weather),
  then the current theme's options; `applySettings` sends each to the backdrop.
- `Backdrop`: what the stage draws behind the logo. Required: `look` (one app's look from its logo's
  colours, built off the UI thread), `setLook`, `layout`, `update`, `drawBack`, `moving`. Optional,
  with no-op defaults: `intro`, `setParallax`, `setWarp` (the hyperspace exit), `setWeather`,
  `setStill`, `storm`, and `setOption` for the theme's own settings. Nothing in it belongs to one
  theme.
- `Palette`: the light of every effect besides each app's own colours: the first two colours of the
  logo's sparks (`hot`, `warm`), the clock's flying digits (`dust`), the update's dust, glow and
  scrim (`motes`, `glow`, `scrim`), and the screensaver's accent (`calm`). The stage passes it to the
  mosaic builder with the backdrop; `applySettings` hands it to the clock and the update; the
  screensaver reads the theme from the preferences.
- `Themes`: the registry. The built-in themes come first, Space being the default; `discover`
  adds packs from `assets/themes/`. Home and the screensaver call `load` to include installed packs.
  `byId` falls back to Space, so a pack that disappears never leaves Home bare.
- `Stage.setTheme` swaps the backdrop and the choreography, drops every cached app look (they belong
  to the old backdrop) and shows the current app again; `LumenActivity.applySettings` then sends
  every setting to it.

## Themes included in the APK

| Theme | Kind | Backdrop | Options | Palette |
|---|---|---|---|---|
| Space | built in | `Cosmos` ([cosmos.md](cosmos.md)) | Meteors, Sky rotation, Nebula, Real sky | `Palette.SPACE` |
| Fireworks | built in | `Cosmos`, with the fireworks choreography | as Space | `Palette.SPACE` |
| Volcano (drawn) | painted pack (`DrawnVolcano`) | `PictureBackdrop`, picture by `VolcanoPainter` | none | embers |
| Napoleon Bonaparte | pack (`assets/themes/napoleon`) | `PictureBackdrop`, wind in the cloak and falling snow | none | ivory and gold |
| Volcano | pack (`assets/themes/volcano`) | `PictureBackdrop` | none | embers |

Space and Fireworks are one class, `SpaceTheme`, in two instances. Space's options keep their old
preference keys; `Cosmos.setOption` maps them, and finds the real sky itself (where home is through
`Place`, the catalogue from `stars.bin`). `Prefs.migrate` turned the old Sky › Backdrop choice into
the Fireworks theme or the Motion setting.

## Packs

A pack is a folder: a picture and a `theme.json`. `Pack` reads it, `PackTheme` wears it, and
`PictureBackdrop` draws any pack: the picture covers the screen with a margin for the parallax, a
point of it pinned to a point of the screen (past its bottom edge its last row carries on), and the
layers bring it to life.

```json
{
  "id": "volcano",
  "name": "Volcano",
  "names": {"fr": "Volcan"},
  "image": "night.jpg",
  "anchor": {"image": [0.296, 0.693], "screen": [0.30, 0.52]},
  "palette": {"hot": "#FFF1C2", "warm": "#FF9A3C", "dust": ["#FFE6C0", "#FF8A3D"],
              "motes": ["#FFF1C2", "#FF8A3D"], "glow": "#FF7A2A", "scrim": "#0C0504", "calm": "#FFB27A"},
  "layers": [
    {"type": "glow", "period": 2.4, "depth": 0.45},
    {"type": "stars", "above": 0.7, "count": 140},
    {"type": "sparks", "from": [0.296, 0.688], "width": 0.025, "rate": 22, "speed": [0.08, 0.2],
     "angle": [-118, -62], "gravity": 0.1, "life": [1.0, 2.4], "size": [1.0, 2.2],
     "colors": ["#FFF0B0", "#FFA040", "#FF4A10"]}
  ]
}
```

- `name` is shown in Lumen settings; `names` gives it in other languages, by language code, and a
  language it does not list falls back to `name`.
- Positions are fractions of the picture's width and height (`anchor.image`, `from`) or of the
  screen's (`anchor.screen`). Speeds and gravity are fractions of the picture's height per second.
- `glow`: whatever burns in the picture (warm, bright pixels, found automatically) flickers; `depth`
  is how much it brightens, `period` how slowly it wavers. Eruptions flash it.
- `stars`: the picture's stars (small bright grey points above `above`), the `count` brightest,
  twinkle.
- `sparks`: thrown from `from` in a fan between the `angle`s (degrees, -90 straight up), cooling
  through `colors`; `rate` per second, scaled by each app's vigour. Eruptions throw a burst.
- `portrait` places the pack's vertical painting on the left of a widescreen `background` image.
  `Portrait.frame` blends the painting's top and right edges into the landscape and shades the
  areas behind the clock and app name. This runs once when the picture loads. Anchors and layer
  positions refer to the combined picture.
- `cloth` ripples a patch of the picture around `center`, fading to zero displacement at the
  elliptical boundary given by `radius`. Both pairs are fractions of picture width and height.
  `amplitude` is a fraction of the patch's shorter side. Each patch has its own mesh.
- `snow` sends `count` flakes across the screen independently of local weather. Snow and cloth
  both loop every `period` seconds (six by default) and stop with Motion set to Still.
- `palette` and every layer are optional; a missing colour falls back to Space's.

### Theme browser

`ThemeBrowser` shows palette swatches and previews each choice on the actual Home stage after
a short pause. Apply saves the ID. Closing the menu restores the saved choice. Each theme swap
gets a separate mosaic cache so a late logo build cannot supply another backdrop’s look.
`PictureBackdrop` builds pictures one at a time.

`ThemeSources` reads a directory chosen through Android’s document picker, a direct HTTPS manifest
URL or the [catalog](../../catalog/index.json) on master. Catalog entries have a preview JPEG and
a folder matching the ID. A direct URL bypasses the catalog. Lumen opens only the manifest and
its image files on that host. It does not store the URL.

`ThemeFiles` bounds the JSON, layer inputs, filenames and decoded images. `ThemeStore` stages
the files under `files/themes/.install`, then renames the complete folder to its ID and refreshes
the registry. Removal first renames the folder out of view. A pack cannot replace an existing ID.
[Northern Lights](../../catalog/aurora/theme.json) is a downloadable pack with twinkling stars
and falling snow. See [the author guide](../../catalog/README.md) for the file format and installation steps.

### Painted packs

A pack can paint its picture in code instead of shipping it: `Pack.painted(json, painter)`. The
painter gets the screen's size (with the parallax margins) once per screen, off the UI thread, and
returns a `Pack.Painting`: the picture, and optionally what moves on it.

- `smoke`: two takes of a cloud (here two plumes from different seeds), with where they sit, their
  scale against the picture (they can be stored at half resolution) and the `origin` they rise
  from. `PictureBackdrop` shows one take at a time, rising and growing over 14 s, and fades the
  next in over it for 3 s; the old one thins only once covered, so the swap never shows, and most
  frames draw a single take. Stars found under the smoke do not twinkle.
- `over`: drawn on top of the smoke, added and flickering (the vent's fire column).
- `flows`: paths lava runs down, a heat then points; beads of molten lava travel each, cooling from
  yellow to red.

`VolcanoPainter` paints the drawn volcano that way: the sky, stars, horizon mist and lit ash; the
cone shaded from a relief of ravines; rivers traced downhill into the ravines, forking; and the
plume as a density field of puffs budding smaller puffs, its surface lit by the vent from below.
The picture takes about two seconds to paint at 1080p on a desktop. On the TV the drawn volcano
costs what the photographic one does (11.9 ms of GPU median against 11.8).

## Where it is going

1. The interfaces, with Space on them unchanged. (Done.)
2. Every other surface themed through `Palette`. (Done.)
3. Each theme its own settings and choreography; nothing theme-specific left in `Backdrop` or in
   Lumen settings. (Done.)
4. Picture packs, local import, direct links and a downloadable community catalog. (Done.)
5. Possible additions include mist and clouds. Code plugins would require an explicit switch
   because their code would run inside Home.

Every theme must fit the GPU budget ([gpu-budget.md](gpu-budget.md)).

A first procedural volcano (an eruption at dusk after Anak Krakatau) was dropped: realism out of
noise and strokes never got past looking cheap; it is in git history (`Volcano.java`, removed after
`1b66561`). The Volcano pack took the photographic route; Volcano (drawn) came back to code with a
method per part (a lit density field for the smoke, a relief for the cone, traced rivers).

## Sources

- `lumen/src/com/arzaroth/lumen/ThemeBrowser.java`, `ThemeSources.java`, `ThemeFiles.java`, `ThemeStore.java`, `LumenActivity.java` (`wear`, `onActivityResult`)
- `lumen/test/com/arzaroth/lumen/ThemeBrowserTest.java`, `ThemeSourcesTest.java`, `ThemeFilesTest.java`, `ThemeStoreTest.java`
- `lumen/src/com/arzaroth/lumen/Theme.java`, `Option.java`, `Backdrop.java`, `Palette.java`, `Themes.java`, `SpaceTheme.java`, `Pack.java`, `PackTheme.java`, `PictureBackdrop.java`, `Precipitation.java`, `Noise.java`, `Prefs.java` (`migrate`), `Stage.java` (`setTheme`, `setOption`), `LumenSettings.java` (`themeChoice`, `backdrop`)
- `lumen/src/com/arzaroth/lumen/VolcanoPainter.java`, `DrawnVolcano.java`
- `lumen/src/com/arzaroth/lumen/Portrait.java`, `Cloth.java`
- `lumen/assets/themes/volcano/`, `lumen/assets/themes/napoleon/`
- `lumen/test/com/arzaroth/lumen/ThemesTest.java`, `PackTest.java`, `PictureBackdropTest.java`, `VolcanoPainterTest.java`, `StageTest.java` (`Plain`)
