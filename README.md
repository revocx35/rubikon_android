# rubikon for Android

The native Android client for **Rubikon** — the self-hosted homework desk that finishes an Edpuzzle
assignment in a real browser and runs the General homework approval/review queue.

Same server, same data, same token-gated agent flow, on the phone. The app is a remote control: it never
talks to Edpuzzle or Classroom itself, only to your Rubikon server.

Kotlin + Jetpack Compose, two modules (`core` = API contract and HTTP client, `app` = UI, prefs, authentik).
It mirrors `app/static` of the server and nothing more.

## Why the layout is built for a foldable

The app targets a Galaxy Z Fold-class device as well as an ordinary phone:

- **Closed (cover display)** it is a single column with a bottom bar.
- **Opened flat** — a wide, hinge-free window — it becomes a navigation rail, a list and a detail pane
  (`FoldInfo.expanded`, or `medium` while the *List + detail on wide screens* setting is on).
- **Half folded** the break is placed on the hinge from `WindowManager`'s `FoldingFeature` bounds, so the list
  reads on one half and the work on the other and no control sits across the crease. A laptop-posture
  (horizontal) hinge stacks the two panes instead.
- `resizeableActivity` plus the `configChanges` list keep the window alive across a fold: the activity is not
  recreated, the composition re-reads the hinge and re-splits.

The setting can turn the split off; the size class alone never forces it on a phone.

## What it does

- **Jobs**: queue an assignment link, watch the container's Firefox through the live status, event log and
  the last frame, cancel a run, open the Edpuzzle login or a self-test.
- **General**: found / approved / submitted homework with the model review, request changes, review again,
  upload the finished file (or replace it), attach the PDF to Classroom as a draft, mark finished, cancel.
- **Settings**: model and review budget, the telerouter Classroom bridge, the agent API token, screen
  privacy and the wide-screen setting.
- **authentik**: the server sits behind forward auth; the app signs in with OAuth 2 + PKCE in the browser
  and sends the access token as `Authorization: Bearer`. The proxy cookie never enters the app's jar.

## Build

The build host needs JDK 21 and the Android SDK (platform 37, build-tools 36).

```sh
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/opt/android-sdk
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

A release build needs `keystore.properties` in the project root (absolute `storeFile=`) or the env vars
`KEYSTORE_PATH`/`KEYSTORE_PASSWORD`/`KEY_ALIAS`/`KEY_PASSWORD`; without either the APK is unsigned.

## Tests

`core` holds the API contract tests (bodies, paths, error text, the ping probe) against `mockwebserver3`.
`app` holds the prefs, layout-decision and Compose render tests. No browser, network or Classroom account is
needed. `tests/fake_rubikon.py` is the throwaway server for emulator checks — point the app at
`http://<build-host>:18090`.

## Screenshots

| Jobs (closed) | General, half folded |
|---|---|
| ![jobs](docs/screenshots/phone_jobs.png) | ![fold](docs/screenshots/fold_general.png) |

## authentik

The app needs an OAuth2 **public** client (PKCE, code + refresh) named `rubikon-android`, redirect regex
`^io\.github\.revocx35\.rubikon(\.debug)?\:/?/authentik$`, added to the site's proxy provider's
`jwt_federation_providers`; the proxy provider also needs `intercept_header_auth` and an `internal_host`.

## Licence

MIT. Use it only where you are allowed to.
