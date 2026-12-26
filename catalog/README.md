# Make a Lumen theme

Put a picture and a file called `theme.json` in the same folder. Start with this manifest and a
widescreen JPEG called `lake.jpg`.

```json
{
  "id": "my-lake",
  "name": "Lake at night",
  "names": {"fr": "Lac de nuit"},
  "image": "lake.jpg",
  "palette": {"hot": "#FFFFFF", "warm": "#9DEBDD", "glow": "#4AB9BF"},
  "layers": [{"type": "snow", "count": 48, "period": 10}]
}
```

Only `id` and `image` are required. See [Northern Lights](aurora/theme.json) for a working pack
and [the layer reference](../brain/architecture/themes.md#packs) for the other effects.

## Use it on your TV

Press OK on **Settings › Lumen settings › Browse themes**.

- **Add from URL** works without a catalog submission. Host the files together and enter the direct
  HTTPS link to the JSON file, such as `https://example.org/lake/metadata.json`. Any manifest filename
  works. Lumen fetches `https://example.org/lake/lake.jpg` in this example. Use direct links that
  return the files without redirects, sign-in or an HTML preview. Query parameters on the manifest
  link stay on that request. Only use hosts you trust.
- **Import a folder** opens the Android folder picker. Choose the folder containing `theme.json`
  and its images. Some TVs have no folder picker. Use the URL option there.
- **Community themes** shows catalog previews. Choose a theme and press OK to download it.

Lumen saves a copy on the TV. Left and Right on **Preview** show each installed theme on Home.
Choose **Apply** to keep it. Back restores your previous look and leaves the download installed.
**Remove theme** deletes only the TV’s copy. Removing the active theme returns Home to Space.
To replace a pack, remove the old copy before importing the same ID again.

## Pack limits

- Use a unique ID of 1 to 48 lowercase ASCII letters, digits, hyphens or underscores. Start with a
  letter or digit. Keep each display name within 36 characters.
- Keep the UTF-8 manifest within 64 KiB and use at most eight layers. Only cloth can repeat.
  Use fractions for positions and sizes relative to the image. Keep cloth radii at or below 0.25,
  counts and emission rates at or below 400, and periods, lifetimes and spark sizes from 0.01 to 120.
- Use JPEG, PNG or WebP images up to 8 MiB and 2.5 million pixels each, at most 4096 pixels per side.
  A 1920 × 1080 picture works well. Use simple filenames like `night-sky.jpg`, starting with an
  ASCII letter or digit. Use only letters, digits, underscores, dots or hyphens. Keep files directly
  beside the manifest. Paths, remote image URLs and executable plugins are unsupported.

## Share a pack in the community catalog

Add a folder named after the pack ID here. Include the pack and a 16:9 `preview.jpg` up to
640 × 360 and 512 KiB. Add the same ID, name and optional translations to [index.json](index.json).
Include the artwork credit and redistribution terms in your pull request. The catalog reads the
repository’s master branch, so additions reach existing installations without an APK update.
