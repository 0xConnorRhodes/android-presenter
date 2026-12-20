# Presenter

An Android remote control and speaker-notes viewer for a reveal.js
presentation open in a desktop browser.

## What it does

The phone is the *controller*; the deck rendered in a desktop browser is
the *display*. Both connect to a realtime WebSocket hub (`/ws`) on the
deck host, which relays between the two roles per deck slug:

- Display to phone: on every slide change the deck page (loaded with a
  small control script that calls the reveal.js API) sends
  `{type:"state", h,v,f,total,notes,...}`. The hub caches it and forwards
  it to controllers, so the phone shows the current slide's speaker
  notes alongside the controls.
- Phone to display: button presses send
  `{type:"command", cmd:"next"|"prev"|"up"|"down"|"goto"|"toggleOverview"|"togglePause"}`;
  the hub relays them to the display, which applies the matching
  reveal.js call.

The app polls `GET /present/active` on the API base (authenticated with
a low-privilege controller token sent as the `x-present-token` header)
every 4 seconds. When a deck has a live display, the phone connects to
the hub with the controller token and drives it: no per-deck key, no
link to paste. The phone controls whatever deck is open in the browser.
Deck viewer links keep working as before; their keys gate viewing only
and the phone never needs one.

Controls: prev/next, vertical up/down, slide overview toggle, pause
(blackout) toggle, and a goto field. Pressed buttons give visual
feedback; the app follows the system light/dark theme.

## Setup

You supply the server side: a deck host serving the reveal.js decks with
the control script, the API host answering `/present/active` and
`/present/decks`, and a controller token configured on that server.

1. Build and install the APK (see below).
2. Open Settings and enter:
   - **API base** - the base URL of the host answering
     `GET /present/active` (discovery);
   - **Deck + WebSocket base** - the base URL of the deck host serving
     the decks and the `/ws` control channel;
   - **Controller token** - the token your server accepts for discovery
     and active-deck control.
3. Open a deck on the display; the app connects automatically.

Settings are stored on device and survive app updates.

Diagnostics are off by default. When the Settings toggle is on, events
and crash records are written to files in the app's private storage
(`files/telemetry/events.jsonl`, plus `last_crash.json`); nothing ever
leaves the device.

## Settings import over ADB

The same settings bundle the in-app import takes (Settings > Import
settings) can be applied over adb, so a script or agent can bootstrap a
fresh install without touching the screen. Two surfaces, both explicit
component only (no intent filters):

```sh
# silent path (needs the one-time grant; result bundle + logcat):
adb shell content call --uri content://com.connor.presenter.adbimport \
    --method import --arg "$(cat settings-blob.json)"

# or the approval screen (field names only, one Import tap):
adb shell am start -n com.connor.presenter/.AdbImportActivity \
    --es content "$(cat settings-blob.json)"

adb logcat -d -s AdbSettingsImport
```

(The blob is passed as one device-side command with the JSON in single
quotes; `--es path /path/on/device` also works when the file is
somewhere the app can read — its own dirs only, on modern Android.)

How it stays safe:

- Only the adb shell (or root) can reach the silent path: a provider
  call carries the sender's Binder uid, and the provider refuses every
  other caller outright, so no other app on the device can trigger an
  import, silently or with a tap.
- The silent path additionally needs the one-time grant: "Allow future
  ADB imports without asking" on the approval screen (or Allow/Revoke
  in the import section), flipped in person once. Without it the
  provider refuses with `reason=needs_grant`, and the screen always
  shows the field-names-only summary and the same one approval tap as
  the in-app import — an activity cannot verify who started it, so
  the tap is the gate there.
- Values never reach the screen or the log: summaries name fields,
  results name sections plus the raw probe outcome (OK (HTTP 200) or
  the same error the section's own Test connection button shows).
  A malformed file's error is shown raw on screen; the logcat line
  carries the reason only.
- After applying, the filled sections are probed exactly like the
  in-app import and the raw outcomes are shown; the content call
  returns `result=applied|rejected`, `reason=…`, `fields=…` (sorted),
  and `test.<section>=ok|fail`, and logcat carries `RESULT APPLIED
  fields=…`, `TEST <section> ok|fail`, and `RESULT REJECTED reason=…`
  under the `AdbSettingsImport` tag for scripts to read.

Threat model, plainly: ADB access on an unlocked, authorized device is
already game over for anything on it, so the gate is not against adb
itself — it is against every other app on the device (which can never
reach this surface) and against a rogue adb host applying settings
silently (which needs the one-time grant, granted on the screen, in
person). Rotate a token, revoke the grant, and a stale host is back to
needing the tap.

## Building

Requirements: JDK 17, an Android SDK with platform 35 and build-tools
35.0.0 (AGP 8.7.3, Kotlin 2.0.21). The debug build signs with a debug
keystore configured in a machine-local file: copy
`local.properties.example` to `~/.config/presenter/local.properties`,
point `presenter.debugKeystore` at a keystore, and never commit that
copy. The build fails while the file is missing, so a checkout can
never silently build against placeholder values.

```
./gradlew :app:assembleDebug
```

or `nix-shell --run './gradlew :app:assembleDebug'` for a pinned
toolchain (the shell.nix composes the SDK and pins the JDK).

`version.properties` is untracked and supplies `versionCode`/
`versionName`; without it the build falls back to version 1.

## Layout

```
app/src/main/java/com/connor/presenter/
  net/DiscoveryApi.kt     # /present/active + /present/decks (OkHttp)
  net/PresenterClient.kt  # the /ws controller: state flow, commands,
                          # auto-reconnect, notes HTML stripping
  telemetry/Telemetry.kt  # local-only diagnostics (off by default)
  telemetry/TelemetryLogWriter.kt
  ui/HomeScreen.kt        # polls active, connects, renders controls
  ui/Controls.kt          # notes + buttons
  ui/SettingsScreen.kt    # server bases, token, diagnostics toggle
  data/SettingsStore.kt   # on-device settings
  data/Models.kt
scripts/bin/run-checks    # pre-push check entry point
```

## Licence

MIT. See [LICENSE](LICENSE).
