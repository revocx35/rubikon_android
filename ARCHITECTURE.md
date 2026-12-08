# Architecture

## Shape

```
core/  API contract (Models.kt), HTTP client (ApiClient.kt), authentik OAuth2 (Authentik.kt), formatting
app/   Application/DI (RubikonApp, AppGraph), prefs, TLS trust, encrypted cookie jar, controller, UI
```

`core` is pure Kotlin/JVM except for the OkHttp dependency: it knows nothing about Android, so the whole
contract is unit-testable against a fake server.

## Data flow

`AppRoot` → `ServerScreen` (address probe) → `AuthentikScreen` on a forward-auth wall → `MainShell`.

- `AppController` owns state flows (status, jobs, live job, homework, settings, errors) and is the only thing
  that calls `ApiClient`. Screens collect, they do not fetch (except their own detail load).
- Every request goes through one `OkHttpClient` built in `AppGraph`: scoped TLS trust → encrypted cookie
  jar → authentik access-token interceptor → User-Agent. Redirects are not followed: a redirect is either a
  wrong address or an authentik wall, handled as `AuthentikRequiredException`.
- Polling runs only in the foreground and only on the selected tab; the live job polls at 2 s, the rest at 5 s.
- Work that must outlive a screen (queue/cancel/upload/save) runs on `graph.scope`, never a screen's
  `rememberCoroutineScope`.

## The server contract

Field for field from the server's `app/api.py` (`job_summary`, `homework.view`, `get_settings`) and
`static/general.js`. `ApiJson` ignores unknown keys so the server can grow. Errors are the server's own
user-facing text (`detail`/`error`); `ApiException.userMessage` shows it unchanged.

`/api/ping` is the address probe and the identity check — a host that answers but is not Rubikon is refused
before it replaces a working address.

## Foldable layout

`Fold.kt` reads two independent things:

1. the current window size (from `LocalConfiguration`, so a fold/unfold recomposes immediately), and
2. the hinge (`WindowInfoTracker.windowLayoutInfo` → `FoldingFeature`, converted to dp; a separate state so a
   stale captured configuration can never win).

`FoldInfo` reduces them to decisions: `expanded` (≥ 840 dp), `medium` (≥ 600 dp), `horizontalHinge`. The shell
splits only when wide enough (or medium with the setting on), places the break on a separating vertical hinge,
and stacks on a horizontal one. `FoldSplit` computes the left pane width from the hinge centre so no control
sits across the crease. Compact keeps one column with a bottom bar and a back arrow on the detail page.

## Branding

The mark is the glyph from the web UI's own logo (wordmark cropped off, `#1a1a1a` cleared, its own red kept),
as a transparent PNG. The launcher icon is **adaptive** with a transparent `<background>` shape, the glyph as
`<foreground>` and the same glyph in white as `<monochrome>`: the owner's launcher runs an icon-colour pack
that re-tints adaptive icons (some apps come out red, some grey, some clear), and a legacy PNG icon is
excluded from it and wrapped in a white tile. Without such a pack the framework fills the transparent
background opaque black — that is expected. `brand_logo.png` is the same glyph for the in-app marks.

## Security

- The session cookie and authentik tokens are AES-256-GCM encrypted with a non-exportable Keystore key, in
  `noBackupFilesDir`; backups are off; `FLAG_SECURE` is on by default.
- TLS uses the system CAs plus certificates the owner confirms for that host only (trust-on-first-use dialog
  with the SHA-256 fingerprint, or an imported CA). Hostname verification always stays on. Plain HTTP is an
  explicit choice and only pre-selected for private addresses.
- The agent API token is shown masked-of-nothing on purpose: it is the owner's own token and can be copied.

## Threat model

The phone holds a long-lived authentik refresh token and a session; anyone with the unlocked device can queue
work and upload files. The app grants no new server powers — it can do exactly what the web UI can, no more.
