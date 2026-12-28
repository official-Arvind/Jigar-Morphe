<h1 align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/readme/banner-dark.svg">
    <img src=".github/readme/banner-light.svg" alt="Jigar Morphe" width="760">
  </picture>
</h1>

<p align="center">
  Open-source Morphe patch bundle for Android apps. Removes ads and trackers, cleans up UI clutter, unlocks client-gated features, and injects a consistent in-app settings menu into every patched app.
</p>

<p align="center">
<!-- BADGES_START -->
[![apps](https://img.shields.io/badge/apps-18-2563eb?style=for-the-badge&labelColor=0d1117)](#apps) [![patches](https://img.shields.io/badge/patches-100-14b8a6?style=for-the-badge&labelColor=0d1117)](#apps)
<!-- BADGES_END -->
  <a href="https://github.com/official-Arvind/Jigar-Morphe/releases/latest"><img src="https://img.shields.io/github/v/release/official-Arvind/Jigar-Morphe?sort=semver&style=for-the-badge&label=release&labelColor=0d1117&color=22d3ee" alt="Latest release"></a>
  <a href="https://github.com/official-Arvind/Jigar-Morphe/releases"><img src="https://img.shields.io/github/downloads/official-Arvind/Jigar-Morphe/total?style=for-the-badge&logo=github&labelColor=0d1117&color=0ea5e9" alt="Downloads"></a>
  <a href="#license"><img src="https://img.shields.io/badge/license-GPL--3.0-22c55e?style=for-the-badge&labelColor=0d1117" alt="GPL-3.0"></a>
</p>

<p align="center">
  <a href="https://morphe.software/add-source?github=official-Arvind/Jigar-Morphe&name=Jigar%20Morphe" title="Add Jigar Morphe to Morphe Manager">
    <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="46"/>
  </a>
</p>

## Preview

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/readme/showcase-dark.svg">
    <img src=".github/readme/showcase-light.svg" width="820" alt="Gemini thinking levels and native settings alongside Chess.com Stockfish 19 HUD">
  </picture>
</p>

## About this bundle

Every patch in this repository modifies bytecode or resources at patch time through [Morphe](https://morphe.software) — no pre-patched APKs are hosted here. Patches stay surgical and fingerprint by stable strings, protobuf wire numbers, or structural signatures rather than brittle obfuscated names.

- **Gemini (7 patches):** Injects a native `Jigar Morphe` row into Gemini's real `SettingsItemsProvider` `PreferenceGroup`, launches hidden native routes (`Gemini Labs`, `Remote Execution`, `Gems Manager`, `Daily Brief`, `Debug Options`), adds a web shortcut for custom MCP servers, unlocks client-gated capability flags, and rewrites `ModePickerConfig` on the wire so **Normal (Chat)** and **Task** modes expose all five thinking levels (`Minimal`, `Low`, `Medium`, `High`, `XHigh`).
- **Chess.com:** In-process Stockfish 19 overlay with live eval bar, best-move arrows, threat warnings, opening names, and one-tap PGN copy.
- **LinkedIn (25 patches), ChatGPT (9), IMO HD (9), Google Photos (8), Gboard (7), Splitwise (6), Truecaller (6):** Ad/tracker removal, privacy toggles, AMOLED themes, clone/sign-in support, and clutter cleanup — all controllable from one shared **Jigar Morphe** menu inside each app.

> [!NOTE]
> Client-side patches cannot bypass checks enforced strictly on a developer's backend (server-side paid quotas, cloud rendering, remote billing entitlements). Every patch page under `docs/apps/` states clearly what runs locally and what depends on the server.

## Requirements

- Android 8+ (Android 10+ for LinkedIn; exact target version listed per app below)
- [Morphe Manager](https://morphe.software) or `morphe-desktop` CLI (JDK 21)
- For non-root Google sign-in on supported apps: [MicroG-RE](https://github.com/MorpheApp/microg-RE)
- For root mount installs: Magisk, KernelSU, or APatch (plus `zygisk-detach` to block Play Store overwrites)

## Install

### Morphe Manager

1. Install **[Morphe Manager](https://morphe.software)** and tap **[Add to Morphe](https://morphe.software/add-source?github=official-Arvind/Jigar-Morphe&name=Jigar%20Morphe)**, or add `https://github.com/official-Arvind/Jigar-Morphe` under **Sources**.
2. Download the exact version listed in the [Apps](#apps) table from APKMirror — match the **File** column (`APK` = single file, `APKM` = split bundle).
3. Select the patches you want and tap **Patch**.
4. Disable **Auto-update** for that package in the Play Store so background updates do not replace your patched build.

> [!WARNING]
> Use **one** patch source per package. Stacking patches from two bundles on the same APK causes conflicting hooks, `VerifyError` crashes, or install failures.

<details>
<summary><b>Command line (<code>morphe-desktop</code>) &amp; Root Mount</b></summary>

Download the latest `.mpp` from [Releases](https://github.com/official-Arvind/Jigar-Morphe/releases/latest):

```bash
# Inspect available patches for a package
java -jar morphe-desktop.jar list-patches \
  --patches=patches-1.15.0.mpp -f com.google.android.googlequicksearchbox -p -v

# Patch a clean stock base.apk
java -Xmx2g -jar morphe-desktop.jar patch \
  --patches=patches-1.15.0.mpp \
  -e "Native Jigar Morphe settings (Gemini)" \
  -e "Unlock Gemini thinking levels (Normal & Task)" \
  --exclusive --unsigned \
  -o patched.apk base.apk
```

On root-mounted APKs, Android's `PackageManager` still reads the stock `AndroidManifest.xml`, so newly declared activities are not resolvable through `startActivity`. Patches that target root-mounted apps (such as Gemini) use native in-process dialogs and host-app routers to avoid `ActivityNotFoundException`.

</details>

## Apps

<!-- APPS_START -->
> **[v1.15.0](https://github.com/official-Arvind/Jigar-Morphe/releases/tag/v1.15.0)**&nbsp;&nbsp;•&nbsp;&nbsp;`main`&nbsp;&nbsp;•&nbsp;&nbsp;**18** apps&nbsp;&nbsp;•&nbsp;&nbsp;**100** patches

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

<sub>💎&nbsp;premium&nbsp;&nbsp;🚫&nbsp;ads&nbsp;&nbsp;🛡️&nbsp;tracking&nbsp;&nbsp;🎨&nbsp;look&nbsp;&nbsp;⬇️&nbsp;downloads&nbsp;&nbsp;🧹&nbsp;clutter&nbsp;&nbsp;📵&nbsp;call screens&nbsp;&nbsp;👯&nbsp;clone&nbsp;&nbsp;🔑&nbsp;Google sign-in&nbsp;&nbsp;🎞️&nbsp;codecs&nbsp;&nbsp;💾&nbsp;backup&nbsp;&nbsp;♟️&nbsp;chess HUD&nbsp;&nbsp;⚡&nbsp;engine&nbsp;&nbsp;✨&nbsp;Pixel features&nbsp;&nbsp;📋&nbsp;clipboard&nbsp;&nbsp;📸&nbsp;screenshots&nbsp;&nbsp;🕵️&nbsp;privacy</sub>

| App | Highlights | Patches | Version | File | Jigar Morphe menu |
|---|---|:---:|---|---|---|
| <img src="assets/icons/idm.internet.download.manager.png" width="20" height="20" align="top" alt=""> [**1DM**](docs/apps/1dm.md) | 🚫 🎨 | 3 | `20.0` | **APKM** | Navigation drawer |
| <img src="assets/icons/com.dv.adm.png" width="20" height="20" align="top" alt=""> [**ADM**](docs/apps/adm.md) | 🚫 | 1 | `14.0.43` | **APKM** | Overflow menu |
| <img src="assets/icons/com.openai.chatgpt.png" width="20" height="20" align="top" alt=""> [**ChatGPT**](docs/apps/chatgpt.md) | 🚫 🕵️ 🧹 | 9 | `1.2026.342` | **APKM** | Settings |
| <img src="assets/icons/com.chess.png" width="20" height="20" align="top" alt=""> [**Chess**](docs/apps/chess.md) | ♟️ ⚡ 🎨 | 2 | `4.10.36-googleplay` | **APKM** | HUD gear · App shortcut |
| <img src="assets/icons/com.cricbuzz.android.png" width="20" height="20" align="top" alt=""> [**Cricbuzz**](docs/apps/cricbuzz.md) | 🚫 | 1 | `16.13.00` | **APK** | More tab |
| <img src="assets/icons/com.cv.docscanner.png" width="20" height="20" align="top" alt=""> [**Doc Scanner**](docs/apps/doc-scanner.md) | 💎 🧹 👯 🔑 | 5 | `6.9.16` | **APKM** | Side menu |
| <img src="assets/icons/com.google.android.inputmethod.latin.png" width="20" height="20" align="top" alt=""> [**Gboard**](docs/apps/gboard.md) | ✨ 🎨 📋 | 7 | `18.8.4.1022711984-release-arm64-v8a` | **APKM** | Jigar Morphe in the app list |
| <img src="assets/icons/com.google.android.googlequicksearchbox.png" width="20" height="20" align="top" alt=""> [**Gemini**](docs/apps/gemini.md) | ✨ 🌍 🎬 | 7 | `17.83.19.ve.arm64` | **APK** | Gemini Settings |
| <img src="assets/icons/com.google.android.apps.photos.png" width="20" height="20" align="top" alt=""> [**Google Photos**](docs/apps/google-photos.md) | 💾 🔑 👯 | 8 | `8.4.0.1038368332` | **APKM (Android 8+)** | Account menu |
| <img src="assets/icons/com.imo.android.imoimhd.png" width="20" height="20" align="top" alt=""> [**IMO HD**](docs/apps/imo-hd.md) | 🚫 📸 🔑 | 9 | `2026.10.1048` | **APKM** | Settings page |
| <img src="assets/icons/com.linkedin.android.svg" width="20" height="20" align="top" alt=""> [**LinkedIn**](docs/apps/linkedin.md) | 🚫 🛡️ 🎨 ⬇️ 🔑 | 25 | `4.1.1283` | **APK (Android 10+)** | Me panel |
| <img src="assets/icons/com.mxtech.videoplayer.pro.png" width="20" height="20" align="top" alt=""> [**MX Player Pro**](docs/apps/mx-player-pro.md) | 💎 🎞️ | 3 | `1.93.4` | **APK** | Settings |
| <img src="assets/icons/com.Splitwise.SplitwiseMobile.png" width="20" height="20" align="top" alt=""> [**Splitwise**](docs/apps/splitwise.md) | 💎 🚫 🛡️ 🎨 🔑 | 6 | `26.12.1` | **APK** | Account tab |
| <img src="assets/icons/net.dinglisch.android.taskerm.png" width="20" height="20" align="top" alt=""> [**Tasker**](docs/apps/tasker.md) | 💎 | 1 | `6.7.8` | **APK** | Overflow menu |
| <img src="assets/icons/io.gh.reisxd.tizentube.cobalt.png" width="20" height="20" align="top" alt=""> [**TizenTube Cobalt**](docs/apps/tizentube-cobalt.md) | 🎞️ | 1 | `2.0.3` | **APK** | Always on |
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

## Jigar Morphe menu

Open the menu from the entry shown in the **Jigar Morphe menu** column above, or long-press the app icon on your home screen.

| Page | What it does |
|---|---|
| *App settings* | Toggle individual patches, themes, and per-app overrides |
| Patch status | Lists every patch compiled into the installed build |
| Backup &amp; restore | Export and restore preferences across reinstalls |
| Diagnostics | Toggle diagnostic logging and copy a scrubbed report (personal data is stripped before export) |
| General | Optional launcher shortcut in your app drawer |
| About | Installed version, update check, and license notices |

## Troubleshooting

- **Menu entry not showing:** Launch the patched app once so dynamic shortcuts register. If your launcher hides shortcuts, use the in-app entry from the table above or enable **General → Show in the app drawer**.
- **Google sign-in fails (non-root):** Enable the app's **GmsCore support** patch and install [MicroG-RE](https://github.com/MorpheApp/microg-RE).
- **Patched app reverted to stock:** The Play Store auto-updated it. Turn off auto-update for that package and re-patch; on root mounts, detach the package with `zygisk-detach`.
- **Patch stopped working after an update:** Only the exact versions in the [Apps](#apps) table are verified. Check your installed build with:
  ```bash
  adb shell dumpsys package <package.name> | grep -E 'versionName|versionCode'
  ```

## Reporting issues

Open **Jigar Morphe → Diagnostics**, enable **Diagnostic logging**, reproduce the issue, tap **Copy report**, and attach it to a [bug report](https://github.com/official-Arvind/Jigar-Morphe/issues/new/choose). Only this bundle's own log lines are exported, so reports are safe to attach publicly.

For new app or feature requests, check [open issues](https://github.com/official-Arvind/Jigar-Morphe/issues) first and include the Play Store link.

## Build

Requires **JDK 21**, the Android SDK, and a GitHub token with `read:packages`:

```bash
git clone https://github.com/official-Arvind/Jigar-Morphe.git
cd Jigar-Morphe
./gradlew spotlessCheck :patches:buildAndroid
```

Run `python3 tools/audit.py` before opening a pull request — CI runs it on every push to catch missing menu flags, silent catch blocks, or out-of-sync docs. See [CONTRIBUTING.md](CONTRIBUTING.md) for architecture and PR rules.

## Disclaimer &amp; License

Provided as is, without warranty, for educational and personal use only. No APKs are hosted here; this project is free and non-commercial; modifying apps is at your own risk; independent project not affiliated with Google, Morphe, ReVanced, or any app developer. Rights holders can [open an issue](https://github.com/official-Arvind/Jigar-Morphe/issues) naming the exact file for prompt review.

Licensed under **[GPL-3.0](LICENSE)** with Section 7 additional terms ([`NOTICE`](NOTICE)): keep derivative works open-source under GPL-3.0, preserve copyright headers and `NOTICE` (7b), and do not rebrand or pass these patches off as your own work (7c, 7e).

---

<p align="center">
  <b>Arvind Ji</b> (<a href="https://github.com/official-Arvind">@official-Arvind</a>) ·
  <a href="https://github.com/official-Arvind/Jigar-Morphe/issues">Issues</a> ·
  <a href="CONTRIBUTING.md">Contributing</a> ·
  <a href="SECURITY.md">Security</a> ·
  <a href="CODE_OF_CONDUCT.md">Code of Conduct</a> ·
  <a href="CHANGELOG.md">Changelog</a>
</p>
