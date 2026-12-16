<p align="center">
  <img src="assets/logo.svg" width="108" alt="Volna Launcher emblem">
</p>

<h1 align="center">Volna Launcher · Волна Лаунчер</h1>

<p align="center">
  <strong>A calm 120Hz single-handed Android home screen — frosted Specular Glass, living circadian AGSL sky &amp; battery tide, smart clipboard &amp; direct deep-link cards, offline on-device voice dictation, and an open App Plugin Protocol.</strong>
</p>

<p align="center">
  <a href="README.md"><strong>🇷🇺 Читать на русском (основной) →</strong></a> &nbsp;·&nbsp; <strong>🇬🇧 English</strong>
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=studio.alot.volna.launcher">
    <img src="docs/assets/google-play-badge-en.svg" height="58" alt="Get it on Google Play">
  </a>
  <br>
  <sub><strong>Recommended install:</strong> automatic updates &amp; instant notification access with zero Android 13–16 Restricted Settings quarantine &nbsp;·&nbsp; <a href="https://github.com/Alot-Studio/volna-launcher/releases">Direct APK on GitHub →</a></sub>
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=studio.alot.volna.launcher"><img src="https://img.shields.io/badge/Google_Play-Install-34A853?style=flat-square&logo=google-play&logoColor=white" alt="Google Play"></a>
  <a href="https://github.com/Alot-Studio/volna-launcher/releases"><img src="https://img.shields.io/github/v/release/Alot-Studio/volna-launcher?label=Release&color=0EA5E9&style=flat-square" alt="Releases"></a>
  <a href="https://github.com/Alot-Studio/volna-launcher/actions/workflows/check.yml"><img src="https://img.shields.io/github/actions/workflow/status/Alot-Studio/volna-launcher/check.yml?branch=main&label=CI%20Check&color=10B981&style=flat-square" alt="CI Gate"></a>
  <img src="https://img.shields.io/badge/Android-8.0%E2%80%9316%2B%20(API%2026%E2%80%9337)-3B82F6?style=flat-square" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/UI-120Hz%20Compose%20%2B%20AGSL-7C3AED?style=flat-square" alt="120Hz Compose + AGSL">
  <img src="https://img.shields.io/badge/Voice-100%25%20Offline%20ONNX-06B6D4?style=flat-square" alt="Offline Speech">
  <img src="https://img.shields.io/badge/Privacy-Zero%20Ads%20%C2%B7%20Zero%20Telemetry-1E293B?style=flat-square" alt="Zero Ads & Telemetry">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache_2.0-D97706?style=flat-square" alt="Apache-2.0"></a>
</p>

<p align="center">
  <a href="#why-volna">Why Volna</a> ·
  <a href="#three-home-screen-personalities">Three Modes</a> ·
  <a href="#flagship-features">Features</a> ·
  <a href="#download--install">Google Play &amp; APK</a> ·
  <a href="#unlocking-notifications-on-sideloaded-apks-android-1316">Sideload Notification Unlock</a> ·
  <a href="#volna-plugin-contract-v1">Plugin Contract v1</a> ·
  <a href="#building-from-source--cicd">Build &amp; CI/CD</a>
</p>

<p align="center">
  <img src="docs/assets/hero-en.png" width="100%" alt="Volna Launcher — 120Hz Specular Glass Android Home Screen">
</p>

## Why Volna

You unlock your smartphone over a hundred times a day. Most Android launchers treat that space either as a rigid grid of unreachable top-row icons or as a noisy feed packed with ads, subscriptions, and clunky opaque widgets.

**Volna Launcher** (`studio.alot.volna.launcher`), crafted by **[Alot Studio](https://alot.studio)**, is **100% free and open-source** around three core convictions:

1. **Tactile 120Hz Calm Under One Thumb**: Unified critically-damped spring physics (`dampingRatio = 1.0f` backdrop continuums with zero layer flicker), crisp hardware haptics, and an interactive Specular-Glass onboarding studio where you can play with wave ripples and preview your live home layout before entering.
2. **Anticipatory Everyday Care**: Copy an address to jump straight into your installed maps, call or message a copied phone number without cluttering your contacts, open copied deep-links directly inside their native app without browser bounces, and dictate multiline queries 100% offline with cursor-aware continuation.
3. **An Open Ecosystem Beyond `RemoteViews`**: System widgets sit cleanly on glass without double borders, while **`VolnaPluginContract v1`** and **`VolnaHostThemeContract v1`** let companion apps (showcased by **[Zapomin.ai](https://zapomin.ai)**) blend into Volna's translucent glass and capture voice reminders straight from Volna's search bar.

## Three Home Screen Personalities

<p align="center">
  <img src="docs/assets/modes-en.png" width="100%" alt="Three Home Screen Modes — Volna, Glass, and Compact">
</p>

Switch modes in a single tap anytime — all folders, favorites, widgets, and Focus rules stay intact:

| Mode | What You Get |
| :--- | :--- |
| **Volna (`wave`)** | Favorite apps right under your right or left thumb, a tactile side **A–Z scrubber** for sub-second jumps to any app, and inline message previews right beside app icons. |
| **Glass (`glass`)** | Familiar multi-page icon grids, frosted quartz folders, system widgets, and a floating Specular Glass bottom dock. |
| **Compact (`simple`)** | Just the clock, open breathing room over the living sky, and a clean glass card of your essential daily apps. |

## Flagship Features

<p align="center">
  <img src="docs/assets/features-bento-en.png" width="100%" alt="Volna Launcher Flagship Features">
</p>

- **24-Hour Circadian Sky & 14 Studio Color Tones**: `GeminiLivingHorizon` smoothly interpolates across 8 circadian sky chapters, tracks live Android Dark/Light mode switches, hints battery charge via lower wave tide, and offers 14 curated dark & light fixed studio presets (including pure `#000000` OLED). Freezes 100% of shader & sensor ticks outside `RESUMED` (`0.0%` background battery drain).
- **Smart Clipboard & Direct App Deep-Links**: Recognizes street addresses & coordinates for your installed navigation apps (*Yandex Maps, 2GIS, Google Maps, Organic Maps, MAPS.ME, OsmAnd, Waze, Mapy.cz, Magic Earth, HERE WeGo*), offers 1-tap *Call / SMS / Telegram / WhatsApp / MAX / Bank Transfer* for phone numbers without saving contacts, and routes copied deep-links straight into their native app.
- **`0.2 ms` Layout-Forgiving Search & 120Hz Offline Voice Dictation**: Resolves forgotten `RU ↔ EN` keyboard layouts (`ntktuhfv → Telegram`) and inline math (`(1450 + 380) * 12`). Built-in `sherpa-onnx` neural speech transcribes up to 40s completely offline with live word-addition/refinement animations, a single clean **Stop (`■`)** button, and cursor-aware dictation continuation anywhere in the text.
- **Android Calendar Agenda & 1-Tap Webinar Join**: Opt-in local `CalendarContract` integration displays upcoming meetings on a Specular-Glass card with automatic 1-tap join buttons for *Zoom, Google Meet, Microsoft Teams, Yandex Telemost, Kontur.Talk, MTS Link*, and online webinars.
- **Live Orbit Chips & `0 ms` Foldable Spatial Continuum**: Displays turn-by-turn routes, calendar agenda, downloads, and media playback with 1-swipe folding into compact **Orbit Micro-Chips**, and adapts across foldable hinges (*Dual-Wing Cockpit* & *Tabletop Flex*) without recreating `HomeActivity`.

## Download & Install

### 1. Google Play (Recommended)

<p>
  <a href="https://play.google.com/store/apps/details?id=studio.alot.volna.launcher">
    <img src="docs/assets/google-play-badge-en.svg" height="56" alt="Get it on Google Play">
  </a>
</p>

For everyday use, installing Volna from **[Google Play](https://play.google.com/store/apps/details?id=studio.alot.volna.launcher)** gives the smoothest experience:
- **Zero Android 13–16 `Restricted settings` quarantine** — live notification previews, turn-by-turn route cards, and media controls can be toggled on immediately in one tap;
- **Automatic background updates** verified by Google Play Protect;
- **Smaller ~20 MB download** tailored to your device configuration.

### 2. Direct APK from GitHub Releases (De-Googled Devices, Obtainium & Previews)

Standalone signed builds are published on **[GitHub Releases](https://github.com/Alot-Studio/volna-launcher/releases)**:

- **`volna-launcher-<version>-release.apk`** — Signed R8 Release APK (`arm64-v8a`, Android 8.0 – Android 16+) for Huawei / AOSP / de-Googled devices or automated updates via Obtainium.
- **Release Candidates (`vX.Y.Z-rc.N`, tagged `Pre-release`)** — Early preview builds that upgrade seamlessly over prior GitHub APK installs. *(Note: switching between the Google Play channel and direct GitHub APKs requires uninstalling the previous channel first due to Google Play App Signing key separation.)*

## Unlocking Notifications on Sideloaded APKs (Android 13–16)

> 💡 **Tip:** Installing Volna from **[Google Play](https://play.google.com/store/apps/details?id=studio.alot.volna.launcher)** completely avoids Android's sideload quarantine — everything works out of the box. You only need the steps below if you manually sideloaded an `.apk` from a browser, GitHub, or file manager.

<p align="center">
  <img src="docs/assets/restricted-settings-en.png" width="100%" alt="Unlocking Android 13–16 Restricted Settings on sideloaded APKs">
</p>

Starting with **Android 13 (through Android 16)**, Android applies **Restricted Settings** to any APK installed directly from a browser, GitHub, Telegram, or file manager rather than an app store. As a result, **Notification Access** (inline notifications, route cards & media player) initially appears greyed out.

Here is how to unlock them in **15 seconds** across every major phone brand — plus two power-user shortcuts:

### Method 1: Directly on Your Phone (No PC, No Root)

1. **First, tap the greyed-out "Volna Launcher" toggle once** inside *Notification Access* so Android displays the *"Restricted setting"* security popup, then dismiss it. *(Crucial on Google Pixel, Nothing, Motorola & AOSP: Android hides the unlock menu in App Info until you trigger this popup at least once!)*
2. Open **Settings → Apps → Volna Launcher** (*App Info*).
3. Enable **Allow restricted settings** for your device's UI:
   - **Samsung (One UI 5 / 6 / 7)**: Tap the **`⋮` (three-dot)** menu in the top-right corner → **Allow restricted settings** → confirm with fingerprint/PIN. *(If One UI 6.1+ blocks APK install itself, temporarily toggle off `Settings → Security and privacy → Auto Blocker`.)*
   - **Xiaomi / Redmi / POCO (HyperOS & MIUI 14)**: Scroll to the **very bottom** of Volna's *App Info* page → toggle on **Allow restricted settings** and confirm the 10-second prompt. Also enable **Autostart** and **Battery saver → No restrictions** so HyperOS keeps live notifications connected.
   - **Pixel / Nothing / Motorola / Stock Android**: After tapping the greyed-out switch once (Step 1), open *App Info* → top-right **`⋮` menu** → **Allow restricted settings**.
   - **HONOR / Huawei (MagicOS)** & **OnePlus / Realme / OPPO (OxygenOS / ColorOS)**: Open *App Info* → top-right **`⋮` menu** → **Allow restricted settings**, and allow background activity under Battery settings.
4. Return to **Notification Access** and flip **Volna Launcher** on!

### Method 2: Install & Auto-Update via Obtainium or SAI (Avoids Quarantine Upfront)

Android primarily flags APKs installed via standard file/browser intents. Adding `https://github.com/Alot-Studio/volna-launcher` to **[Obtainium](https://github.com/ImranR98/Obtainium)** (or installing via **SAI / Split APKs Installer**) uses Android's `PackageInstaller` session store API — giving you one-tap GitHub updates while avoiding Restricted Settings quarantine on most ROMs.

### Method 3: One-Line ADB / Shizuku Unlock

If you have USB debugging (`adb`) or on-device **Shizuku + aShell**, unlock Restricted Settings and enable Volna's notification listener instantaneously:

```bash
adb shell appops set studio.alot.volna.launcher ACCESS_RESTRICTED_SETTINGS allow
adb shell cmd notification allow_listener studio.alot.volna.launcher/studio.alot.volna.launcher.core.LauncherNotificationService
```

## Volna Plugin Contract v1

**`VolnaPluginContract v1`** (`studio.alot.volna.launcher.action.PLUGIN_V1`) is an open, zero-SDK manifest protocol discovered via targeted `<queries>` (zero `QUERY_ALL_PACKAGES` permission) and guarded by an isolated 2-thread pool, `32 KB` payload cap, `UnstableContentProviderClient` crash isolation, and a 3-strike Circuit Breaker.

| RPC `method` | `arg` | Key Request `extras` | Expected Response `Bundle` |
| :--- | :--- | :--- | :--- |
| `volna.v1.getCards` | `null` | `theme_tokens_json`, `host_context_json` | `payload_json` → `{"cards": [...]}` (up to 3 cards, max 8 blocks each) |
| `volna.v1.onCardAction` | `actionId` | `card_id`, `item_id`, `action_value` | Optional `toast_text`, optional `launch_uri` |
| `volna.v1.parseQuery` | `rawQuery` | `input_source` (`"text"` \| `"voice"`) | `payload_json` → `VolnaCommandPreview` (`matched`, `confidence >= 0.6`) |
| `volna.v1.commitCommand` | `commitToken` | `raw_query`, `command_payload` | `result_ok` (`Boolean`), optional `toast_text`, `launch_uri` |
| `volna.v1.ingestClip` | `actionId` | `clip_text`, `clip_semantic_type`, `clip_latitude`, `clip_longitude` | `result_ok` (`Boolean`), optional `toast_text`, `launch_uri` |
| `volna.v1.getAmbientSignal` | `null` | `theme_tokens_json`, `host_context_json` | `payload_json` → `VolnaAmbientSignal` |
| `volna.v1.onContextChanged` | `activeProfileId` | `theme_tokens_json`, `host_context_json` | `Bundle.EMPTY` |

Apps with existing `AppWidgetProvider`s or assistant overlays (such as **[Zapomin.ai](https://zapomin.ai)**) can also read live light/dark frosted glass tokens in `~0.3 ms` from **`VolnaHostThemeContract v1`** (`content://studio.alot.volna.launcher.theme`, method `"get_theme_tokens"`, broadcast `studio.alot.volna.launcher.action.THEME_CHANGED`).

## Building from Source & CI/CD

Requirements: **JDK 17+** (Temurin 21 recommended) and **Android SDK Platform 37** (`build-tools;36.0.0`).

```bash
git clone https://github.com/Alot-Studio/volna-launcher.git
cd volna-launcher

./tools/check.sh   # Unit tests, launcher.json validation, strict permissions.allow gate & debug build
./build.sh         # Build debug APK
```

- **Automated CI & Release Pipelines**: [`.github/workflows/check.yml`](.github/workflows/check.yml) validates every PR and push against `tools/check.sh`. Pushing a `vX.Y.Z-rc.N` tag triggers [`.github/workflows/release.yml`](.github/workflows/release.yml) to publish a signed **Release Candidate (`Pre-release`)** with both **R8 Release APK** and **Google Play AAB** + `mapping.txt` + `SHA256SUMS.txt`; pushing `vX.Y.Z` publishes the **Latest Stable Release**.

## Credits & License

- Engineered by **[Alot Studio](https://alot.studio)** — [`github.com/Alot-Studio/volna-launcher`](https://github.com/Alot-Studio/volna-launcher).
- Gratefully acknowledges [`MedTahiri/ai-launcher-android`](https://github.com/MedTahiri/ai-launcher-android) (MIT) and [`k2-fsa/sherpa-onnx`](https://github.com/k2-fsa/sherpa-onnx) (Apache-2.0).
- Licensed under the **[Apache License, Version 2.0](LICENSE)** (see [`NOTICE`](NOTICE)). Product names (**Volna Launcher**, **Волна Лаунчер**, **Alot Studio**) and brand assets are protected under Section 6 of the Apache License 2.0.
- Privacy Policy (Google Play / APK): **[`PRIVACY.md`](PRIVACY.md)** — zero data collection, 100% on-device processing.

## System-Wide Visual Harmony & Open Theme Protocol (`VolnaHostThemeContract v1`)

- **Material You (`Monet`) System Orchestration:** Volna's Living Aurora Live Wallpaper exports your active Volna accent and circadian palette via `WallpaperColors`, automatically harmonizing Dynamic Color apps across Android 12–16.
- **Built-in `✦ Volna Glass` Adaptive Icon Engine & Themed Custom Tabs:** Harmonizes unthemed 3rd-party app icons (even apps lacking an Android 13 `<monochrome>` layer) into frosted glass + accent duotone, and tints Custom Tabs browser chrome.
- **Open Host Theme SDK for Companion Apps & Widgets:** Full `ContentProvider` + `Broadcast` specification and zero-dependency Kotlin snippet in **[`docs/VOLNA_THEME_PROTOCOL.md`](docs/VOLNA_THEME_PROTOCOL.md)**.

