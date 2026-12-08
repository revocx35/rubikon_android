# AGENTS.md — working on rubikon for Android

Guidance for anyone (human or agent) changing this repo. It is the phone client of the Rubikon server
(`revocx35/edpuzzle-auto`): read that repo's `app/api.py` and `app/static` before changing a screen.

## Non-negotiable rules

1. **The server contract is the truth.** Every field, path and state name comes from the server's `app/api.py`.
   A server change lands first (or the client sends both keys) — a client update against an old server looks
   like a device bug.
2. **No third-party host is contacted directly.** Edpuzzle, Classroom and the LLM all live behind the server.
3. **One HTTP path.** Everything goes through `AppGraph.http` (TLS trust, cookie jar, authentik token,
   User-Agent) via `ApiClient`. Never a bare `OkHttpClient` for server traffic.
4. **Redirects are not followed.** A redirect is a wrong address or an authentik wall; let
   `AuthentikRequiredException` reach the controller.
5. **Polling is foreground-only and per-tab.** A new poller needs a reason to outlive `syncPolling`.
6. **Long work goes on `graph.scope`**, never a screen's `rememberCoroutineScope` (the composition dies right
   after a successful action and cancels the request that would have reloaded the list).
7. **Secrets stay encrypted.** Cookies and authentik tokens only via `SecureCookieJar` / `KeystoreAuthentikStore`,
   never in `Prefs`. The API key and telerouter token only ever arrive masked and are sent back only when the
   owner typed one.
8. **The fold layout is a contract.** A new screen must work in all three layouts (compact, split, laptop
   stack). Size class alone never forces a split on a phone; the hinge decides where the break goes when the
   device reports one. Keep `resizeableActivity` and the `configChanges` list — without them the activity is
   recreated mid-fold.
9. **FLAG_SECURE stays on by default.** New screens carry no screenshot exception.
10. **The mark is the web UI's glyph, transparent, and the launcher icons are legacy PNGs.** Adaptive icons
    cannot have a transparent background — the framework fills the `<background>` layer opaque black — so the
    icon is plain `mipmap-*/ic_launcher.png` with alpha (walking the wallpaper through), not
    `mipmap-anydpi-v26`. Keep the glyph at its own red `#F50100` (not the lighter `--brand-a`), at 74 % of
    the tile with the rest transparent, and never add a plate behind it. The in-app mark is the same
    transparent drawable with no box.
11. **The tokens and the palette are the web UI's.** `--brand-a/b/c` (red/orange), `#1a1a1a` mark tile, the
    RUBIKON logo for every icon. Do not introduce a second hue.

## Layout

- `core/src/main/kotlin/.../core/Models.kt` — the contract. Keep it lenient (`ignoreUnknownKeys`).
- `core/.../ApiClient.kt` — the only talker. New endpoints go here, with the server's own error text.
- `core/.../Authentik.kt` — the shared forward-auth OAuth2 code; copy it, do not fork it.
- `app/.../data/` — `AppGraph` (clients), `Prefs`, `ServerTrust` (per-host TLS pins), `SecureCookieJar`,
  `AuthentikSignIn` (browser half), `AppController` (all state and actions).
- `app/.../ui/` — `AppRoot` (which screen), `MainShell` (rail/bottom bar/split), `Fold.kt` (hinge decisions),
  `screens/` (one file per tab, `AuthScreens.kt` for the pre-shell screens), `components/`, `theme/`.
- `tests/fake_rubikon.py` — the emulator's fake server. Extend it, never point the emulator at production.

## Commands

```sh
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=/opt/android-sdk
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Run the suite and lint before every commit; `StateFlow.value` reads in composition are a lint error. A new
screen needs a render test, a new layout decision a `FoldTest` case.

## Emulator check

Boot `rwr_test` headless, install the debug APK (`applicationId` carries `.debug`), `pm grant` the
`ACCESS_LOCAL_NETWORK` permission, start `tests/fake_rubikon.py` on the Hermes host and enter
`http://192.168.68.52:18090`. `uiautomator dump` is the eyes (FLAG_SECURE blocks `screencap`). Simulate an
unfolded fold with `wm size 1768x2208; wm density 374` and check that the rail, list and detail appear and
that the detail starts right of the pane break; `wm size reset; wm density reset` returns to the phone.

## Never

- Never add a class-selector-like hard-coded UI constant that duplicates a server state name.
- Never turn the review gate into a client decision: `ready`/`revise` come from the server.
- Never let "mark finished" be reachable without a file (`canFinish` needs `hasFinished`).
- Never commit `keystore.properties`, `local.properties` or an APK.
- Never change the application id or the signing key: updates and F-Droid entries pin both.
