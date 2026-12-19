# Home

- **Dock**: a glass band with the first five apps (`COLS`); the focused tile lifts with a real shadow
  and shows its name, under a spring-animated glass `Highlight`.
- Settings and Live TV are left out of the dock and grid (`Apps.HIDDEN`): the Settings and Inputs
  pills open them. doot is left out too: it is not an app to open.
- **Grid**: every other app below, reached with Down; the content scrolls the dock up like tvOS and
  the stage dims. An "All apps" header shows in the grid.
- **Chevron**: a faint downward chevron under the dock when there are more apps below; it nods in
  once and fades out in the grid.
- **Focus**: Up/Down move exactly one row, Up from the dock reaches the top bar pills, Back returns
  to the dock, Home always lands on the dock. The last focused app is remembered (`focus`).
- **Order** (Lumen settings › Home screen, Manual by default): "Most used" sorts the apps by
  `Habits`, a score per package that gains a point at each launch from Lumen (tiles, the Inputs
  menu, the remote's app buttons) and halves every week. The dock is re-sorted when you come back
  Home, the focus staying on its app. Rearranging switches back to Manual, keeping the order shown.
- **Tile menu** (`openTileMenu`): long-press OK on a tile for Force stop, Move and App info. It
  rises out of the tile, just above its highlight (see [menus.md](../architecture/menus.md)).
  The long press is timed (`hold`, and the release time), never read from key repeats: `LumenKeys`'
  key filter stops a held remote key from repeating.
- **Force stop** opens the same package URI as App info, then asks
  [LumenKeys](remote-keys.md) to select Force stop once. Android handles confirmation and stopping
  the app. If the shortcut is unavailable, the user can still select Force stop in App info.
  Android 14 [ignores requests to kill other apps' background processes](https://developer.android.com/about/versions/14/behavior-changes-all#kill-own-background-processes).
  Even on older versions, killing background processes never put the package in the stopped state.
- **Uninstall** opens Android's confirmation dialog with `ACTION_DELETE` in Lumen's task.
  `Apps.load` checks the system and updated system flags so built-in apps skip this row.
  App info still opens the TV's Settings, which can [leave the page open after removal](../../README.md#things-learned-the-hard-way).
  For five minutes after opening App info, `packageReceiver` asks Android to bring Lumen back
  if that package is removed while Lumen is in the background. Updates are ignored. Resuming
  Lumen clears the pending package. `ACTION_AFTER_UNINSTALL` keeps the current grid position.
- **Rearranging**: Move in the tile menu (or Menu), arrows move the tile, OK saves the order
  (`order`); Settings › Lumen settings › Home screen › Reset tile order undoes it.
- **Apps coming and going** (`packageReceiver`, `applyApps`): the tiles are rebuilt and the focus
  follows its app, on the top bar too. When the focused app is the one uninstalled the focus keeps
  its position, on the app that slid into it, or on the last tile.
- Each focus change sets the stage's scene, the clock and date accent and the sky's parallax.
- **Boot** (`Boot`, `BOOT_COMPLETED`): starts Lumen once the TV has booted, if Home resolves to it.
  TCL's system server opens `com.tcl.tv` on the last input right after the boot, whatever Home is.

## Sources

- `lumen/src/com/arzaroth/lumen/LumenActivity.java` (`applyFocus`, `navigate`, `hintMore`, `openTileMenu`, `startMoving`)
- `Tile.java`, `Highlight.java`, `Chevron.java`, `Apps.java`, `Boot.java`
- `lumen/test/com/arzaroth/lumen/ActivityTest.java` (`onlyRemovingTheInspectedAppReturnsHomeAndKeepsGridFocus`)
