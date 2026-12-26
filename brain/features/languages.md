# Languages

Lumen speaks the TV's language: English by default, French when the TV is set to French. Android
picks the strings from the TV's locale; nothing in Lumen chooses.

- Android string resources cover the greeting, the pills, the menus and their
  questions, the tile menu and its toasts, the update row and the update screen (`Ascent`), the
  built-in theme names and options, and the names Android shows for the screensaver (`dream_name`) and the
  keys service (`keys_name`). English is `lumen/res/values/strings.xml`, French
  `lumen/res/values-fr/strings.xml`.
- The date and the temperature already follow the locale (`DateFormat.getBestDateTimePattern`,
  `Weather.temperature`); the clock follows the 12/24-hour setting.
- Brand names (`wifi`, `ethernet`, `youtube`, `smarttube`) are `translatable="false"`. "Lumen" and
  its version are not translated either.
- Theme names: a built-in theme reads its name from a resource (`Theme.name(Context)`); a pack carries
  its own translations in `theme.json` (`"names": {"fr": "Volcan"}`), falling back to `name`
  ([../architecture/themes.md](../architecture/themes.md)).
- A translation can be longer than the English it replaces: a menu page widens to fit its title, its
  rows and a question's buttons ([../architecture/menus.md](../architecture/menus.md)).

## Adding a language

Copy `res/values/strings.xml` to `res/values-<code>/strings.xml`, translate every string not marked
`translatable="false"` (keep the `%1$s` and `%2$d` placeholders and escape apostrophes as `\'`), add
the language to the `names` of each pack's `theme.json` and of `DrawnVolcano`, then run lint:
`MissingTranslation` fails the build on a string left out. Check the menus on the emulator, since a
long label widens its page. The TV emulator image has no root to change the system language, but
Android 13+ gives each app its own: `adb shell cmd locale set-app-locales com.arzaroth.lumen
--locales fr-FR`, then restart Lumen.

## Sources

- `lumen/res/values/strings.xml`, `lumen/res/values-fr/strings.xml`, `lumen/AndroidManifest.xml`
- `lumen/src/com/arzaroth/lumen/LumenSettings.java`, `LumenActivity.java`, `Inputs.java`, `Menu.java` (`widthOf`), `Ascent.java`, `Theme.java`, `SpaceTheme.java`, `Option.java`, `Pack.java` (`name(Locale)`), `PackTheme.java`, `DrawnVolcano.java`
- `lumen/assets/themes/volcano/theme.json`, `lumen/assets/themes/napoleon/theme.json`
- `lumen/test/com/arzaroth/lumen/LanguagesTest.java`, `MenuTest.java` (`aPageWidensToFitItsLongestRow`), `PackTest.java`
