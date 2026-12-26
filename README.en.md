<div align="center">
  <img src="assets/logo.svg" width="96" alt="Volna Launcher">
  <h1>Volna Launcher · Волна Лаунчер</h1>
  <p>
    <b>A fast, open-source 120Hz Android home screen — zero ads, zero subscriptions, zero cloud telemetry.</b><br>
    Folds marketplace push spam into a quiet capsule without deleting it from Android's shade, handles unknown calls and copied numbers without cluttering your contacts, fixes mistyped keyboard layouts in 0.2 ms, and transcribes voice 100% offline on-device.
  </p>

  <p>
    <a href="README.md"><b>Читать на русском (основной) →</b></a> &nbsp;·&nbsp; <b>English</b>
  </p>

  <p>
    <a href="https://play.google.com/store/apps/details?id=studio.alot.volna.launcher">
      <img src="docs/assets/google-play-badge-en.svg" height="54" alt="Get it on Google Play">
    </a>
    <br>
    <sub>
      <a href="https://play.google.com/store/apps/details?id=studio.alot.volna.launcher"><b>Google Play</b></a> (auto-updates, no Android 13–16 Restricted Settings block) &nbsp;·&nbsp;
      <a href="https://github.com/Alot-Studio/volna-launcher/releases"><b>Direct APK on GitHub</b></a> &nbsp;·&nbsp;
      <a href="https://4pda.to/forum/index.php?showtopic=1132014"><b>4PDA Thread</b></a>
    </sub>
  </p>

  <p>
    <a href="https://github.com/Alot-Studio/volna-launcher/releases"><img src="https://img.shields.io/github/v/release/Alot-Studio/volna-launcher?label=Stable&color=0EA5E9&style=flat-square" alt="Stable Release"></a>
    <a href="https://github.com/Alot-Studio/volna-launcher/releases"><img src="https://img.shields.io/github/v/release/Alot-Studio/volna-launcher?include_prereleases&label=Pre-release&color=6366F1&style=flat-square" alt="Pre-release"></a>
    <a href="https://github.com/Alot-Studio/volna-launcher/actions/workflows/check.yml"><img src="https://img.shields.io/github/actions/workflow/status/Alot-Studio/volna-launcher/check.yml?branch=main&label=CI%20Check&color=10B981&style=flat-square" alt="CI Check"></a>
    <img src="https://img.shields.io/badge/Android-8.0%E2%80%9316%2B-3B82F6?style=flat-square" alt="Android 8.0–16+">
    <img src="https://img.shields.io/badge/Speech-100%25%20Offline%20ONNX-06B6D4?style=flat-square" alt="Offline Speech">
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache_2.0-D97706?style=flat-square" alt="Apache-2.0"></a>
  </p>
</div>

<div align="center">
  <table>
    <tr>
      <td align="center" width="25%">
        <a href="docs/assets/screenshots/01-home-glass-2x2.webp">
          <img src="docs/assets/screenshots/01-home-glass-2x2.webp" width="195" alt="Glass mode, Zapomin plugin card, and 2x2 Live Folder">
        </a>
        <br><sub><b>Glass Mode &amp; 2×2 Folder</b><br>Launch top apps straight from the cover</sub>
      </td>
      <td align="center" width="25%">
        <a href="docs/assets/screenshots/02-wave-folder-top3.webp">
          <img src="docs/assets/screenshots/02-wave-folder-top3.webp" width="195" alt="One-handed Wave mode and expanded folder with top-3 quick strip">
        </a>
        <br><sub><b>One-Handed Wave Mode</b><br>Top-3 strip &amp; 1.5s Mindful Pause</sub>
      </td>
      <td align="center" width="25%">
        <a href="docs/assets/screenshots/03-drum-3d-dark.webp">
          <img src="docs/assets/screenshots/03-drum-3d-dark.webp" width="195" alt="120 FPS 3D A-Z Alphabet Drum">
        </a>
        <br><sub><b>120 FPS 3D A–Z Drum</b><br>Zero-lag edge letter scrubbing</sub>
      </td>
      <td align="center" width="25%">
        <a href="docs/assets/screenshots/05-live-nav-bt-calendar.webp">
          <img src="docs/assets/screenshots/05-live-nav-bt-calendar.webp" width="195" alt="Live turn-by-turn navigation, Bluetooth player, and calendar agenda">
        </a>
        <br><sub><b>Live Home Cards</b><br>Turn-by-turn route, car audio &amp; meetings</sub>
      </td>
    </tr>
  </table>
</div>

## What It Is & How It Helps You and Your Phone

Stock OEM launchers bury apps in unreachable top-row grids and mix parcel pickup codes with marketing spam. Text-only minimalist launchers remove the clutter by stripping away widgets, folders, and live context. **Volna Launcher** (`studio.alot.volna.launcher`) by **[Alot Studio](https://alot.studio)** eliminates daily friction while keeping full Android power.

### How It Helps You Every Day
- **Filters push spam without losing orders:** a 4-layer on-device filter catches promos, picks, and clickbait (including fake *"1 missed call 📞"* titles from shopping apps) and tucks them into a quiet **Spam Filter** capsule while leaving 100% of notifications untouched in Android's system shade. Pickup codes, bank OTPs, receipts, and real chats pass through with iron immunity.
- **Keeps one-off numbers out of your address book:** right after an unknown incoming call, missed call, or number copy, a card lets you look up who called, message on *Telegram / WhatsApp / MAX*, transfer money, or block the caller in one tap.
- **Cuts unnecessary taps:** copied street addresses and coordinates open your installed navigation apps directly, deep-links bypass browser redirects, and `0.2 ms` search fixes forgotten `RU ↔ EN` keyboard layouts (`ntktuhfv → Telegram`), evaluates math expressions, and dictates text offline.
- **Surfaces travel and work context when needed:** live turn-by-turn maneuvers, ride & delivery codes, 1-tap webinar join buttons from your calendar, per-device Bluetooth music player bindings, and 1-tap clipboard/file push to PC via *KDE Connect*.
- **Breaks automatic social-feed scrolling:** selected distracting apps turn greyscale and require a deliberate `1.5s` hold before opening, backed by scheduled *Work* and *Rest* profiles.

### How It Helps Your Phone
- **0% background battery drain:** shaders and motion sensors stop completely the instant you open another app or turn off the screen.
- **Locked 120 FPS on heavy app lists:** 3D drum icons draw via direct `BitmapShader` passes with zero offscreen FBO allocations while background blur runs on Android's `RenderThread`.
- **100% local processing:** neural voice transcription (`sherpa-onnx`), spam scoring, and clipboard parsing run strictly on-device — zero bytes leave your phone.
- **Minimal permissions enforced in CI:** Volna never asks for `READ_CALL_LOG` or `QUERY_ALL_PACKAGES`; [`permissions.allow`](permissions.allow) fails the CI build if any undeclared permission enters the manifest.
- **Isolated `:safe` recovery & `.txt` diagnostics:** if repeated startup crashes ever occur, a separate pure-View process opens an emergency app launcher with instant search and 1-tap privacy-safe `.txt` diagnostics export/share.

## How Volna Compares

| Capability | Volna Launcher (`v1.0.4`) | Stock OEM Launcher | Text-Only Minimalist |
| :--- | :---: | :---: | :---: |
| 4-layer push spam filter (non-destructive to OS shade) | **Yes** (learns from `×` &amp; opens) | No | No |
| Unknown &amp; missed call action cards without `READ_CALL_LOG` | **Yes** | No | No |
| 3 switchable layouts (`Wave` / `Glass` / `Compact`) + `Fold` | **Yes** (preserves all data) | Grid only | List only |
| `2×2` Live Folders (launch from cover) &amp; 120 FPS 3D `A–Z` Drum | **Yes** | `1×1` folders only | No folders |
| Smart clipboard → maps, chat without saving contact, native deep-links | **Yes** | No | No |
| Layout-fixing search (`0.2 ms`), inline calculator &amp; offline voice | **Yes** (works in airplane mode) | Online / no layout fix | Basic text filter |
| Live route maneuvers, 1-tap webinar join, per-BT player, KDE Connect | **Yes** | Partial | No |
| Open-source &amp; zero telemetry | **Apache-2.0** | Proprietary / ads | Project-dependent |

## Core Capabilities

### 1. Four-Layer Notification Spam Shield

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <a href="docs/assets/screenshots/07-spam-wildberries-raw.webp">
          <img src="docs/assets/screenshots/07-spam-wildberries-raw.webp" width="240" alt="Real marketplace dark-pattern notification flood">
        </a>
        <br><sub><b>Typical app push flood:</b><br>curiosity hooks with “→” tails &amp; fake “(1) missed call 📞” titles</sub>
      </td>
      <td align="center" width="50%">
        <a href="docs/assets/screenshots/08-antispam-studio.webp">
          <img src="docs/assets/screenshots/08-antispam-studio.webp" width="240" alt="Volna Anti-Noise & Spam Filter studio">
        </a>
        <br><sub><b>Inside Volna:</b><br>promos folded into a quiet capsule; 1-tap sweep &amp; two-way rules</sub>
      </td>
    </tr>
  </table>
</div>

- **Layer 1 — Iron transactional immunity:** `RemoteInput` chats, calls, alarms, 4–8 digit OTP and parcel pickup codes, order/account IDs, real banking charges/balances, and courier arrival alerts never get hidden — even on mixed channels.
- **Layer 2 — Spoofing & CTA anatomy detector:** catches non-communication apps mimicking missed calls, trailing CTA arrows (`"View →"`), and multi-push bursts that avoid obvious words like *"discount"*.
- **Layer 3 — Per-user online learner (`~16 KB`):** learns from `×` dismissals on promo-like cards (closing read receipts or OTPs never adds spam weight) and rehabilitates `3×` faster when you open a notification.
- **Layer 4 — Two-way 1-tap control:** Android's notification shade retains 100% of items until you tap *Clear all from shade* inside the **Spam Filter** capsule. Pull out or push back either a specific semantic type (*Deals*, *Clickbait*, *Digest*) or an entire app in one tap.

### 2. Post-Call Cards, Smart Clipboard & PC Bridge

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <a href="docs/assets/screenshots/06-clipboard-phone-kde.webp">
          <img src="docs/assets/screenshots/06-clipboard-phone-kde.webp" width="230" alt="Smart clipboard phone actions and KDE Connect push">
        </a>
        <br><sub><b>Copied number &amp; PC bridge:</b><br>call, chat without saving contact, transfer, or send to PC</sub>
      </td>
      <td align="center" width="50%">
        <a href="docs/assets/screenshots/09-pull-search-voice.webp">
          <img src="docs/assets/screenshots/09-pull-search-voice.webp" width="230" alt="Pull-to-Search gesture with offline voice dictation">
        </a>
        <br><sub><b>Pull-to-Search:</b><br>layout-forgiving apps, offline dictation, AI prompt &amp; contacts</sub>
      </td>
    </tr>
  </table>
</div>

- **Dual Post-Call dynamic widgets (zero `READ_CALL_LOG` permission):** dedicated cards for *Unknown Incoming* (*Who called?*, *Copy*, *Telegram / WhatsApp / MAX*, *Add to Blacklist*) and *Missed Call* (`×N` repeat badge & 1-tap *Call Back*).
- **Clipboard & deep-link routing:** street addresses and coordinates open your installed maps (*Yandex Maps, 2GIS, Google Maps, Organic Maps, OsmAnd, MAPS.ME, Waze, Mapy.cz, Magic Earth, HERE WeGo*); URLs jump directly into their native app; *KDE Connect / Zorin Connect* pushes clipboard text or files to your PC.

### 3. Three Layouts, 2×2 Live Folders, 120Hz 3D Drum & Foldables

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <a href="docs/assets/screenshots/04-drum-3d-light.webp">
          <img src="docs/assets/screenshots/04-drum-3d-light.webp" width="230" alt="Light theme and 120Hz 3D Alphabet Drum">
        </a>
        <br><sub><b>Light Quartz &amp; 3D A–Z Drum:</b><br>inner folder scroll priority with seamless edge drum handoff</sub>
      </td>
      <td align="center" width="50%">
        <a href="docs/assets/screenshots/10-app-dzen-swipes.webp">
          <img src="docs/assets/screenshots/10-app-dzen-swipes.webp" width="230" alt="Per-app swipe bindings, popup widget, and 1.5s Mindful Pause">
        </a>
        <br><sub><b>Per-App Control Sheet:</b><br>swipe shortcuts, pop-up widget &amp; 1.5s Mindful Launch toggle</sub>
      </td>
    </tr>
  </table>
</div>

- **Switchable in 1 tap:** **Wave** (one-handed list + `A–Z` rail), **Glass** (multi-page grid, widgets & dock), and **Compact** (clock + essential card), plus `0 ms` **Dual-Wing Foldable** and *Tabletop Flex* adaptation.
- **`2×2` Live Folders & `✦ Volna Glass` icons:** tap the top-3 apps straight from a `2×2` folder tile, harmonize unthemed 3rd-party icons into frosted glass, and sync 24-hour circadian or 14 fixed studio tones (including `#000000` OLED) system-wide via Material You.

## Download & Install

| Channel | Best For |
| :--- | :--- |
| **[Google Play](https://play.google.com/store/apps/details?id=studio.alot.volna.launcher)** *(Recommended)* | Automatic updates and immediate notification access with zero Android 13–16 `Restricted settings` prompt. |
| **[GitHub Releases (APK)](https://github.com/Alot-Studio/volna-launcher/releases)** | Signed `volna-launcher-*-release.apk` (`arm64-v8a`, Android 8.0–16+) for de-Googled phones, **[Obtainium](https://github.com/ImranR98/Obtainium)** auto-updates, and `rc.*` previews. |

<details>
<summary><b>Sideloaded the APK on Android 13–16 and Notification Access is greyed out? 15-second unlock</b></summary>

<br>

<p align="center">
  <img src="docs/assets/restricted-settings-en.png" width="92%" alt="Unlocking Android 13–16 Restricted Settings">
</p>

1. **Tap the greyed-out "Volna Launcher" switch once** inside *Notification Access* to trigger Android's security popup, then close it. *(Required on Pixel, Nothing, Motorola & AOSP before Android reveals the unlock menu.)*
2. Open **Settings → Apps → Volna Launcher** (*App Info*) → tap the top-right **`⋮` menu** (or scroll to the very bottom on Xiaomi HyperOS / MIUI) → **Allow restricted settings**.
3. Return to *Notification Access* and enable **Volna Launcher**.

**Two-line ADB / Shizuku alternative:**
```bash
adb shell appops set studio.alot.volna.launcher ACCESS_RESTRICTED_SETTINGS allow
adb shell cmd notification allow_listener studio.alot.volna.launcher/studio.alot.volna.launcher.core.LauncherNotificationService
```

</details>

## Open Plugin & Theme Protocols, Build & Security Audit

- **`VolnaPluginContract v1` (`studio.alot.volna.launcher.action.PLUGIN_V1`):** zero-SDK manifest protocol (`checklist`, `timeline`, `metric`, `progress`, `sparkline`, `chips`, `parseQuery`, `commitCommand`, `ingestClip`) isolated behind a 2-thread pool, `32 KB` cap, `135–190 ms` timeout, and 3-strike Circuit Breaker (showcased by **[Zapomin.ai](https://zapomin.ai)**). Full schema in [`VolnaPluginContract.kt`](app/src/main/java/studio/alot/volna/launcher/plugins/VolnaPluginContract.kt).
- **`VolnaHostThemeContract v1` (`content://studio.alot.volna.launcher.theme`):** `~0.3 ms` live glass & accent tokens + `THEME_CHANGED` broadcast for companion widgets. Full guide in **[`docs/VOLNA_THEME_PROTOCOL.md`](docs/VOLNA_THEME_PROTOCOL.md)**.
- **Build & CI Gates** (requires **JDK 17+** and **Android SDK 37**):
  ```bash
  git clone https://github.com/Alot-Studio/volna-launcher.git
  cd volna-launcher
  ./tools/check.sh   # Unit tests, launcher.json check, strict permissions.allow gate & debug APK
  ./build.sh         # Build debug APK
  ```
- **Isolated `:safe` Recovery & `.txt` Diagnostics:** `SafeModeActivity` (pure Android Views in `:safe` process) and `Settings → Access & Backup` provide 1-tap **Save .txt** and **Share .txt** technical reports (version, health flags, Android 11+ `HistoricalProcessExitReasons`, and crash stacktraces) with zero personal messages or contacts.

## Credits & License

- Engineered by **[Alot Studio](https://alot.studio)** · [`github.com/Alot-Studio/volna-launcher`](https://github.com/Alot-Studio/volna-launcher) · **[4PDA](https://4pda.to/forum/index.php?showtopic=1132014)**.
- Acknowledges [`MedTahiri/ai-launcher-android`](https://github.com/MedTahiri/ai-launcher-android) (MIT) and [`k2-fsa/sherpa-onnx`](https://github.com/k2-fsa/sherpa-onnx) (Apache-2.0).
- Source code licensed under **[Apache License 2.0](LICENSE)** ([`NOTICE`](NOTICE)); brand names and visual identity protected under Section 6. Privacy Policy: **[`PRIVACY.md`](PRIVACY.md)** (100% on-device, zero data collection).
