# Menus

`Menu` is the glass menu: a stack of `Page`s. A page is either a list of `Row`s or a question with
two buttons.

## Where it opens

One `Menu` view, placed by `LumenActivity` before each opening:

- `dropMenu` puts it under the top bar's pills, right-aligned, and `Menu.open` drops it down from
  its top edge (Settings, Inputs).
- `openTileMenu` puts its bottom edge just above the focused tile's highlight (`frame`), centred on
  the tile and kept inside the dock's band, and `Menu.rise` grows it upwards out of the tile's
  centre. There is always room above: the dock sits at the bottom of the screen and the grid keeps
  its focused row 36% down the screen or lower.

## Rows

- `Row.action(label, runnable)`, `Row.sub(label, supplier)` (pushes a page), `Row.choice(label,
  values, value, onChoice)` (cycles), `Row.note(label)` (disabled text).
- Up/Down (`move`) skip notes and roll over from the last row to the first and back.
- Right acts as OK (`right`), Left as Back (`left`); on a choice or a question they change the value
  or move between the buttons. A choice can set `onOk` to open the theme browser or start a download.
- A browser page can show palette swatches in the header or preview artwork above the rows.
  The menu calls its dismissal handler on close or when another root replaces it.

## Width

A page asks for a width (`Page(title, width)`, a question 560), and `widthOf` widens it when its
title, a row (label plus the widest of its values) or a question's buttons need more, as a longer
translation does ([../features/languages.md](../features/languages.md)). A dropdown grows to the
left from the top right corner. A tile menu uses the wider size to centre itself over its tile
and stays inside the dock margins. The parent caps the width, and a question wraps its message
to fit the space left inside the panel.

## Refreshing a page in place

`showing(page)` tells whether a page is on screen; `swap(page)` redraws it in place keeping the
cursor. The update row uses this to follow the updater's state.

## Who builds the pages

`LumenSettings` (Settings: system settings or Lumen's groups, Advanced, Spooky doot) and `Inputs`
(Live TV and HDMI). Pages are built fresh on each push, so they always reflect the preferences.

## Sources

- `lumen/src/com/arzaroth/lumen/Menu.java`, `LumenActivity.java`, `LumenSettings.java`, `Inputs.java`
- `lumen/test/com/arzaroth/lumen/MenuTest.java`, `ActivityTest.java`, `SettingsTest.java`
