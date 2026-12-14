# presenter (Android, Kotlin + Compose)

Presenter: a phone remote control and speaker-notes viewer for a
reveal.js deck open in a desktop browser (applicationId
`com.connor.presenter`, the on-device install identity; it must never
change, or installs stop being updates). The phone is the controller,
the deck page in the browser is the display, and a realtime WebSocket
hub on the deck host relays between them per deck slug. The app polls
`GET /present/active` on the API base every 4 s with the controller
token and auto-connects: no per-deck key, no link pasting.

Nothing personal is baked into the build. The API base, the
deck/WebSocket base, and the controller token are entered in Settings
and stored on device; they survive app updates. Diagnostics (events +
crash records) are device-local files behind an off-by-default
toggle: no network path in that code at all.

## Layout

```
app/src/main/java/com/connor/presenter/
  App.kt                 # Application: settings, discovery, crash handler
  MainActivity.kt        # single activity, Compose back stack
  net/DiscoveryApi.kt    # GET /present/active, GET /present/decks
  net/PresenterClient.kt # /ws controller: state flow, commands,
                         # auto-reconnect, notes HTML stripping
  telemetry/             # local-only diagnostics (Telemetry +
                         # TelemetryLogWriter), off by default
  ui/HomeScreen.kt       # poll + auto-connect + empty states
  ui/Controls.kt         # speaker notes + control buttons
  ui/SettingsScreen.kt   # server bases, token, diagnostics toggle
  data/SettingsStore.kt  # on-device settings (SharedPreferences)
  data/Models.kt
app/build.gradle.kts     # machine-local debug signing + SOURCE_HASH
scripts/bin/run-checks   # push-gate pointer (see below)
local.properties.example # template for the machine-local build config
shell.nix                # pinned JDK 17 + SDK (platform 35, BT 35.0.0)
```

## Build and verify

- The machine-local build config must exist before anything builds:
  `~/.config/presenter/local.properties` (template:
  `local.properties.example`). It carries `presenter.debugKeystore`,
  the signing keystore: the install identity. A different key breaks
  install-over updates.
- Build: `./gradlew :app:assembleDebug` (or `nix-shell --run
  './gradlew :app:assembleDebug'`).
- No unit tests yet; the app is small and UI-driven.

## Push gate

`scripts/bin/run-checks` is a thin pointer to the maintainer's
central pre-push check suite; the global git pre-push hook invokes
it on every push, and it can be run by hand for a full check. It
needs the machine-local build config to exist, same as the build.

## Release flow

Releases are stamped by the maintainer's release script, which
assigns the next version (highest published + 1), builds the debug
APK in a dedicated clone, verifies the signing certificate matches
the deployed build, commits the release metadata (version.properties
is untracked and never dirties the tree), and ships the APK to the
GitHub Releases of this repo with the changelog entry as notes.

## Gotchas

- Settings live in the SharedPreferences file named `settings`; the
  keys are `api_base`, `present_base`, `controller_token`. Do not
  rename them casually: renames silently drop existing users'
  configured servers on update.
- The diagnostics toggle writes `presenter/loggingEnabled`
  SharedPreferences; `Telemetry.init` reads it once per process
  start, `setLoggingEnabled` flips the in-memory gate live.
- `DeckState.notes` arrives as HTML from the reveal.js notes; the
  stripping regexes in `PresenterClient.stripHtml` handle the shapes
  the deck host emits (br/blocks/entities). Test changes there
  against nested markup, not just flat text.
