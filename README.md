<p align="center">
  <img src=".github/assets/header.jpg" alt="Jigar Morphe: No Ads. No Clutter. Open-source Morphe patches" width="100%">
</p>

<div align="center">

### Your apps. Your rules. One Jigar Morphe experience.

A growing collection of open-source Android patches for use with Morphe. Remove ads and clutter, unlock pro tools,
take control of your privacy, and make everyday apps work the way you want.

**Every patched app gets the same Jigar Morphe menu — on both Standard and Root Mount installs.**

<br/>

[![Latest release](https://img.shields.io/github/v/release/official-Arvind/Jigar-Morphe?sort=semver&style=for-the-badge&label=release&labelColor=0d1117&color=22d3ee)](https://github.com/official-Arvind/Jigar-Morphe/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/official-Arvind/Jigar-Morphe/total?style=for-the-badge&labelColor=0d1117&color=0ea5e9)](https://github.com/official-Arvind/Jigar-Morphe/releases)
[![Stars](https://img.shields.io/github/stars/official-Arvind/Jigar-Morphe?style=for-the-badge&labelColor=0d1117&color=eab308)](https://github.com/official-Arvind/Jigar-Morphe/stargazers)
<!-- BADGES_START -->
[![apps](https://img.shields.io/badge/apps-16-2563eb?style=for-the-badge&labelColor=0d1117)](#apps) [![patches](https://img.shields.io/badge/patches-92-14b8a6?style=for-the-badge&labelColor=0d1117)](#apps)
<!-- BADGES_END -->
[![Morphe](https://img.shields.io/badge/patches%20for-Morphe-06b6d4?style=for-the-badge&labelColor=0d1117)](https://morphe.software)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0%20%2B%20NOTICE-22c55e?style=for-the-badge&labelColor=0d1117)](#license)

<br/>

[**Apps**](#apps) · [**Highlights**](#highlights) · [**Install**](#install) · [**Menu**](#jigar-morphe-menu) · [**FAQ**](#faq) · [**Building**](#building-from-source) · [**Contributing**](CONTRIBUTING.md) · [**License**](#license)

<br/>

<a href="https://morphe.software/add-source?github=official-Arvind/Jigar-Morphe&name=Jigar%20Morphe"><img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="55"/></a>

<sub>Stable releases with signed GitHub build provenance. Turn off Play Store auto-update for every app you patch, or it replaces the patched one.</sub>

</div>

> [!NOTE]
> Built and maintained by **Arvind Ji**. You patch apps locally on your own device using Morphe Manager or Morphe
> Desktop—no APKs are hosted here and nothing is sent to external servers. Not affiliated with Google, Morphe, or
> any app developer listed below.

---

## Highlights

Recent major additions across the bundle:

- **♟️ [Chess.com](docs/apps/chess.md) — Live Stockfish 19 HUD:** Hooks `ChessBoardView` directly for instant FEN detection (zero OCR, zero overlay permissions) with MultiPV arrows, WDL bar, Good/Best/Beast presets, ECO opening book, move quality alerts, live PGN/FEN export, and on-demand **Bundle Stockfish 19 (arm64-v8a)** with SHA-256 verification (plus Termux TCP bridge, Root exec, and built-in PeSTO fallback).
- **💎 [Voidcaller](docs/apps/voidcaller.md) — Premium & Play Check Bypass:** Unlocks `AppPreferences` lifetime premium tier, blocks `PremiumManager` auto-restore revocation, and neutralizes PairIP Play Store license checks with installer spoofing.
- **⌨️ [Gboard](docs/apps/gboard.md) — Power Clipboard & Pixel Upgrades:** Expands clipboard history up to 1,000 clips, adds clipboard search, hides proactive suggestions, exposes developer option toggles, and brings Pixel features/look side-by-side with stock Gboard.
- **💾 [Google Photos](docs/apps/google-photos.md) — Storage-Aware Move Queue:** Adds a storage-aware dynamic queue with live persistent progress notifications and Stop controls for *Move to free storage*, alongside fake dedup-key resolution and unlimited original-quality backup.
- **🧩 Root Mount Support Everywhere:** Automatic Dialog-mode menu fallback and binary `AndroidManifest.xml` flag reader ensure root-mounted installs get the full Jigar Morphe menu and accurate patch status without breaking stock manifests.

---

## Apps

Every app with its highlights, the version it is built for, and which file format to download from APKMirror. Open any
app page for full feature breakdowns, patch tables, and app-specific FAQ.

<!-- APPS_START -->
> **[v1.10.6](https://github.com/official-Arvind/Jigar-Morphe/releases/tag/v1.10.6)**&nbsp;&nbsp;•&nbsp;&nbsp;`main`&nbsp;&nbsp;•&nbsp;&nbsp;**16** apps&nbsp;&nbsp;•&nbsp;&nbsp;**92** patches

### Featured

<table>
<tr>
<td align="center" width="170"><a href="docs/apps/linkedin.md"><img src="assets/icons/com.linkedin.android.svg" width="44" height="44" alt=""><br><b>LinkedIn</b></a><br><sub>25 patches</sub><br><sub>Copy text, downloads, ad-free feed, ghost chat</sub></td>
<td align="center" width="170"><a href="docs/apps/splitwise.md"><img src="assets/icons/com.Splitwise.SplitwiseMobile.png" width="44" height="44" alt=""><br><b>Splitwise</b></a><br><sub>6 patches</sub><br><sub>Pro features, no upsells, AMOLED black</sub></td>
<td align="center" width="170"><a href="docs/apps/truecaller.md"><img src="assets/icons/com.truecaller.png" width="44" height="44" alt=""><br><b>Truecaller</b></a><br><sub>6 patches</sub><br><sub>Premium features, no after-call screen</sub></td>
<td align="center" width="170"><a href="docs/apps/doc-scanner.md"><img src="assets/icons/com.cv.docscanner.png" width="44" height="44" alt=""><br><b>Doc Scanner</b></a><br><sub>5 patches</sub><br><sub>Full version, no clutter, clone</sub></td>
<td align="center" width="170"><a href="docs/apps/mx-player-pro.md"><img src="assets/icons/com.mxtech.videoplayer.pro.png" width="44" height="44" alt=""><br><b>MX Player Pro</b></a><br><sub>3 patches</sub><br><sub>Pro unlocked, every audio codec built in</sub></td>
</tr>
</table>

### All apps

<sub>💎&nbsp;premium&nbsp;&nbsp;🚫&nbsp;ads&nbsp;&nbsp;🛡️&nbsp;tracking&nbsp;&nbsp;🎨&nbsp;look&nbsp;&nbsp;⬇️&nbsp;downloads&nbsp;&nbsp;🧹&nbsp;clutter&nbsp;&nbsp;📵&nbsp;call screens&nbsp;&nbsp;👯&nbsp;clone&nbsp;&nbsp;🔑&nbsp;Google sign-in&nbsp;&nbsp;🎞️&nbsp;codecs&nbsp;&nbsp;💾&nbsp;backup</sub>

| App | Highlights | Patches | Version | File | Jigar Morphe menu |
|---|---|:---:|---|---|---|
| <img src="assets/icons/idm.internet.download.manager.png" width="20" height="20" align="top" alt=""> [**1DM**](docs/apps/1dm.md) | 🚫 🎨 | 3 | `20.0` | **APKM** | Navigation drawer |
| <img src="assets/icons/com.dv.adm.png" width="20" height="20" align="top" alt=""> [**ADM**](docs/apps/adm.md) | 🚫 | 1 | `14.0.43` | **APKM** | Overflow menu |
| <img src="assets/icons/com.openai.chatgpt.png" width="20" height="20" align="top" alt=""> [**ChatGPT**](docs/apps/chatgpt.md) | 🚫🕵️🧹 | 9 | `1.2026.342` | **APKM** | Settings |
| <img src="assets/icons/com.chess.png" width="20" height="20" align="top" alt=""> [**Chess**](docs/apps/chess.md) | ♟️ ⚡ 🎨 | 2 | `4.10.36-googleplay` | **APKM** | HUD gear · App shortcut |
| <img src="assets/icons/com.cricbuzz.android.png" width="20" height="20" align="top" alt=""> [**Cricbuzz**](docs/apps/cricbuzz.md) | 🏏 🚫 | 1 | `16.13.00` | **APK** | More tab |
| <img src="assets/icons/com.cv.docscanner.png" width="20" height="20" align="top" alt=""> [**Doc Scanner**](docs/apps/doc-scanner.md) | 💎 🧹 👯 🔑 | 5 | `6.9.16` | **APKM** | Side menu |
| <img src="assets/icons/com.google.android.inputmethod.latin.png" width="20" height="20" align="top" alt=""> [**Gboard**](docs/apps/gboard.md) | ✨🎨📋 | 7 | `18.8.4.1022711984-release-arm64-v8a` | **APKM** | Jigar Morphe in the app list |
| <img src="assets/icons/com.google.android.apps.photos.png" width="20" height="20" align="top" alt=""> [**Google Photos**](docs/apps/google-photos.md) | 💾 🔑 👯 | 8 | `8.4.0.1038368332` | **APKM (Android 8+)** | Account menu |
| <img src="assets/icons/com.imo.android.imoimhd.png" width="20" height="20" align="top" alt=""> [**IMO HD**](docs/apps/imo-hd.md) | 🚫📸🔑 | 9 | `2026.10.1048` | **APKM** | Settings page |
| <img src="assets/icons/com.linkedin.android.svg" width="20" height="20" align="top" alt=""> [**LinkedIn**](docs/apps/linkedin.md) | 🚫 🛡️ 🎨 ⬇️ 🔑 | 25 | `4.1.1283` | **APK (Android 10+)** | Me panel |
| <img src="assets/icons/com.mxtech.videoplayer.pro.png" width="20" height="20" align="top" alt=""> [**MX Player Pro**](docs/apps/mx-player-pro.md) | 💎 🎞️ | 3 | `1.93.4` | **APK** | Settings |
| <img src="assets/icons/com.Splitwise.SplitwiseMobile.png" width="20" height="20" align="top" alt=""> [**Splitwise**](docs/apps/splitwise.md) | 💎 🚫 🛡️ 🎨 🔑 | 6 | `26.12.1` | **APK** | Account tab |
| <img src="assets/icons/net.dinglisch.android.taskerm.png" width="20" height="20" align="top" alt=""> [**Tasker**](docs/apps/tasker.md) | 💎 | 1 | `6.7.8` | **APK** | Overflow menu |
| <img src="assets/icons/com.metalsoft.trackchecker_mobile.png" width="20" height="20" align="top" alt=""> [**TrackChecker**](docs/apps/trackchecker.md) | 🚫 | 1 | `2.30.7` | **APK** | Overflow menu |
| <img src="assets/icons/com.truecaller.png" width="20" height="20" align="top" alt=""> [**Truecaller**](docs/apps/truecaller.md) | 💎 📵 🔑 | 6 | `26.46.7` | **APKM** | Profile menu · Settings |
| <img src="assets/icons/com.voidware.voidcaller.png" width="20" height="20" align="top" alt=""> [**Voidcaller**](docs/apps/voidcaller.md) | 💎 | 3 | `3.1.1.031226` | **APKM** | Settings · Premium |

### For any app

Off by default; tick them in Manager for any app.

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|---|---|---|
| **Change package name** | Adds a suffix (".jigar" by default) to the package name, so the app installs next to the original. Some apps need an extra patch to run. | • Package suffix |
| **Remove ads and trackers** | Removes ads, analytics and crash reporting, and the advertising ID. Does nothing on apps that have their own ad removal. | • Ads<br>• Analytics and crash reporting<br>• Advertising ID |

<!-- APPS_END -->

## Install

1. Install [Morphe Manager](https://morphe.software), then tap **[Add to Morphe](https://morphe.software/add-source?github=official-Arvind/Jigar-Morphe&name=Jigar%20Morphe)**
   (or add `https://github.com/official-Arvind/Jigar-Morphe` manually under Sources).
2. Pick an app and download the exact version Manager recommends from APKMirror, matching the **File** column in
   [Apps](#apps) (**APK** = single APK, **APKM** = split bundle).
3. Select your patches, then choose **Standard** or **Root Mount** install.
4. Disable Play Store auto-update for each patched app so updates do not overwrite your patched build.

> [!IMPORTANT]
> Use **one** patch source per app. Applying two patch sources to the same app patches hooks twice and can cause
> install failures or crashes. Please share this source link instead of redistributing patched APKs.

Every `.mpp` release published from this repository includes a signed **GitHub Actions Build Provenance** attestation
so you can verify it was built directly from this source tree.

## Jigar Morphe menu

Every patched app includes the unified **Jigar Morphe** menu. Open it from the entry listed in [Apps](#apps), or
long-press the app icon on your home screen.

| Page | What it does |
|---|---|
| *App-specific pages* | Live toggles, presets, themes, and tools for that app's patches |
| Patch status | Shows which patches are active in this install (works on Standard & Root Mount) |
| Backup & restore | Export your settings to a file and restore them after reinstalling |
| Diagnostics | Diagnostic logging, **Copy report**, and **Share report** (auto-redacts personal data) |
| General | Optional standalone icon in the app drawer |
| About | Bundle version, update checker, links, and legal notices |

## FAQ

**I can't find the Jigar Morphe menu.**
The home screen shortcut appears after launching the app at least once, and some launchers hide app shortcuts.
Use the in-app entry listed in [Apps](#apps), or enable **General → Show in the app drawer**.

**I can't sign in with Google.**
Google verifies app signatures on non-root installs. Enable the app's **GmsCore support** patch and install
[MicroG-RE](https://github.com/MorpheApp/microg-RE) signed in to your Google account.

**The patched app was replaced by a Play Store update.**
Turn off auto-update for that app in the Play Store, then re-patch and reinstall.

**A patch stopped working after an app update.**
Use the exact version listed in [Apps](#apps). Newer or older builds may work, but only the listed targets are tested.

App-specific questions are answered on each app's page under `docs/apps/`.

## Requests & Bug Reports

- **Bug reports:** Open **Jigar Morphe → Diagnostics**, enable **Diagnostic logging**, reproduce the issue, tap
  **Copy report** (or **Share report**), and submit a [bug report](https://github.com/official-Arvind/Jigar-Morphe/issues/new/choose).
  Links, IDs, and email addresses are automatically scrubbed before copying.
- **App & feature requests:** Check [existing issues](https://github.com/official-Arvind/Jigar-Morphe/issues) first,
  then open a [feature request](https://github.com/official-Arvind/Jigar-Morphe/issues/new/choose) with the Play Store
  link and exact features you want. Server-enforced paywalls and cloud-only quotas cannot be bypassed client-side.

## Building from source

You need **JDK 21**, the Android SDK (`ANDROID_HOME` or `sdk.dir` in `local.properties`), Python 3, and a GitHub
token with `read:packages` in `GITHUB_ACTOR` and `GITHUB_TOKEN` (Morphe's build artifacts are hosted on GitHub Packages).

```bash
# Run repository integrity & bundle checks
python3 tools/audit.py

# Build the Morphe patch bundle (.mpp)
./gradlew :patches:buildAndroid
```

The compiled bundle is written to `patches/build/libs/patches-*.mpp` and can be applied using
[Morphe Desktop](https://github.com/MorpheApp/morphe-desktop) or Morphe Manager.

## Contributing

Contributions are welcome! Please read **[CONTRIBUTING.md](CONTRIBUTING.md)** before opening a pull request—it covers
architecture, fingerprint standards, `tools/audit.py` checks, Morphe Desktop CLI validation, Conventional Commits, and
contributor licensing.

## Disclaimer

These patches are provided **as is**, without warranty of any kind, for **educational and personal use only**.

- **No APKs hosted:** This repository contains only open-source patch code and build scripts—never modified binaries or copyrighted apps.
- **Non-commercial project:** Jigar Morphe is free with no paid tiers. Do not sell these patches or patched APKs, and beware of anyone who does.
- **Use at your own risk:** Modifying apps may conflict with their terms of service and can lead to account restrictions, bans, or unexpected behavior. The author accepts no liability for any consequence of using these patches.
- **No affiliation:** Independent project not affiliated with, endorsed by, or connected to Google, Morphe, ReVanced, or any app developer. All trademarks belong to their respective owners.
- **Takedown requests:** If you are a rights holder with a concern about any file or patch, please [open an issue](https://github.com/official-Arvind/Jigar-Morphe/issues) identifying the exact file and concern for prompt, good-faith review.

## License

**Jigar Morphe** is licensed under the **[GNU General Public License v3.0](LICENSE)** with **Additional Terms under
GPLv3 Section 7** (see **[`NOTICE`](NOTICE)**):

- **Copyleft (GPL-3.0):** Any redistribution, fork, or derivative work must remain open-source under GPL-3.0. Closed-source repackaging or commercial resale is prohibited.
- **Mandatory Attribution — Section 7(b):** All forks, derivative works, and compiled bundles must preserve original file headers, [`LICENSE`](LICENSE), and [`NOTICE`](NOTICE). Interactive UIs must prominently retain `"Copyright (C) Arvind Ji — Jigar Morphe"` or `"Contains material by Arvind Ji (Jigar Morphe)"`.
- **No Misrepresentation or Rebranding — Sections 7(c) & 7(e):** You may **not** copy, rebrand, or publish these patches as your own original work, nor use the **"Jigar Morphe"** name or logo for forks or derivative bundles. Modified versions must be clearly marked as distinct from the official project.
- **Morphe & Third-Party Credits:** Morphe's Section 7 notices and third-party open-source credits (including Stockfish under GPL-3.0) are preserved in [`NOTICE`](NOTICE).

---

<p align="center">
  Built and maintained by <b>Arvind Ji</b> (<a href="https://github.com/official-Arvind">@official-Arvind</a>) —
  <a href="https://github.com/official-Arvind/Jigar-Morphe/issues">Issues</a> ·
  <a href="CONTRIBUTING.md">Contributing</a> ·
  <a href="CHANGELOG.md">Changelog</a>
</p>
