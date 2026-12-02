<div align="center">

<img src="assets/readme/logo.png" alt="ColdLauncher" width="140">

# ColdLauncher

**Minecraft: Java Edition on Android — fast, modern, and dual-engine.**

<sub>by <strong>StackPulse Devs</strong></sub>

<br>

<a href="https://github.com/craftstudioteam/CS-LAUNCHER-PLUS/releases/latest"><img src="https://img.shields.io/github/v/release/craftstudioteam/CS-LAUNCHER-PLUS?style=for-the-badge&label=Latest&color=C6C6CE" alt="Latest release"></a>
&nbsp;
<a href="https://github.com/craftstudioteam/CS-LAUNCHER-PLUS/releases"><img src="https://img.shields.io/github/downloads/craftstudioteam/CS-LAUNCHER-PLUS/total?style=for-the-badge&color=2ea043" alt="Downloads"></a>
&nbsp;
<img src="https://img.shields.io/badge/Android-5.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 5.0+">
&nbsp;
<img src="https://img.shields.io/badge/License-LGPL--3.0%20%2B%20MIT-6e7681?style=for-the-badge" alt="License">

<br><br>

<a href="https://github.com/craftstudioteam/CS-LAUNCHER-PLUS/releases/latest"><img src="https://img.shields.io/badge/Download%20APK-Latest%20Release-1f6feb?style=for-the-badge&logo=github&logoColor=white" alt="Download APK"></a>
&nbsp;
<a href="https://discord.gg/dmteYqZZyY"><img src="https://img.shields.io/badge/Discord-Join%20the%20community-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="Discord"></a>
&nbsp;
<a href="https://youtube.com/@craft-studio-official"><img src="https://img.shields.io/badge/YouTube-StackPulse%20Devs-FF0000?style=for-the-badge&logo=youtube&logoColor=white" alt="YouTube"></a>
&nbsp;
<a href="https://official.craftstudios.site"><img src="https://img.shields.io/badge/Website-stackpulsedevs.site-16161A?style=for-the-badge" alt="Website"></a>

<br><br>

<img src="assets/readme/screenshots/home.png" alt="ColdLauncher — home" width="100%">

</div>

---

## Overview

**ColdLauncher** brings **Minecraft: Java Edition** to Android phones and tablets — supporting every version from early alphas to the latest **26.x** snapshots, complete with Forge, Fabric, NeoForge, Quilt, OptiFine, shaders, resource packs, and modpacks from Modrinth and CurseForge.

Version **1.6** introduces a major leap forward: a second game engine written in Rust, a built-in friends system, one-tap multiplayer hosting, and integrated voice chat — all inside one streamlined launcher.

> **Disclaimer:** You need a valid Minecraft: Java Edition account to play online. ColdLauncher is not affiliated with Mojang Studios or Microsoft and does not bundle their proprietary code or assets.

---

## What's New in 1.6

### Cold Rust Edition — Second Game Engine

<img src="assets/readme/screenshots/cs-rust-edition.png" alt="Cold Rust Edition" width="100%">

**Cold Rust Edition** (displayed in-app as **Cold Engine — Powered by StackPulse Devs**) is a complete Minecraft Java 26.3 client rewritten in Rust and rendered via Vulkan. Without a Java runtime or heavy translation layers, it uses far less memory, boots in seconds, and runs smoothly on lower-spec devices.

- **Side-by-side engines:** Choose between the **Java engine** and **Cold Rust Edition** directly during profile creation.
- **Unified controls & UX:** Consistent controls, custom cursor, keyboard layout, and settings across both engines.
- **Native mod support:** Sandboxed `.hmod` mods, shaders, resource packs, and a built-in mod browser.
- **Custom identity:** StackPulse Devs title screen, loading screen, and in-game menu featuring your 3D skin.
- **Target platform:** Android 9+ · 64-bit (`arm64`). Source: [craftstudioteam/cs-rust-edition-](https://github.com/craftstudioteam/cs-rust-edition-) (MIT).

### Cold Friends

<img src="assets/readme/screenshots/friends.png" alt="Cold Friends" width="100%">

A seamless friends system built into both the launcher and the game.

- **Easy account setup:** Create a free Cold username and password just for social features (a local account still works for solo play).
- **Social & live alerts:** Send friend requests, check online status, send direct messages, and track alerts via the notification bell.
- **Instant world invites:** Tap a friend's 🟢 *Join World* card to automatically install the required version, launch the game, and connect.
- **In-world extras:** Share skins with friends and see chat bubbles above players in Cold Rust Edition.
- **Dual access:** Available inside both the launcher and the game engine with matching features.

### Cold Multiplayer — Host From Your Phone

<img src="assets/readme/screenshots/multiplayer.png" alt="Cold Multiplayer" width="100%">

- **One-tap hosting:** Turn a singleplayer world into a public session via the free **e4mc** relay — no port forwarding, VPN, or PC required.
- **Cross-engine support:** Works across engines, with a guest list and kick controls for the host.
- **Easy joining:** Join friends directly through invites or share your server address with others.
- **Rich status:** Custom server icon support and Discord Rich Presence showing your active server or world.

### Built-In Voice Chat

- **In-game audio:** Push-to-talk or open-mic voice chat directly inside the game with no third-party apps needed.
- **Voice groups:** Create password-protected voice groups with invites and per-player mute controls, modeled after Simple Voice Chat.

### More Highlights in 1.6

| Category | Key Improvements |
|:--|:--|
| **Renderers** | Added **ColdGE** (Cold Graphics Engine, a MobileGlues build with 26.3 shader fixes) alongside Holy GL4ES, LTW, MobileGlues, Zink, and Virgl, with per-renderer icons and a refreshed picker. |
| **Cursor** | Custom in-game pointer supporting custom images, click points, and sizing across both engines. |
| **Controls** | Unified control system on both engines, dedicated keybinds screen, and familiar launcher cursor behavior. |
| **Accounts** | Local accounts by default, plus Microsoft, Ely.by, and custom Yggdrasil servers (`authlib-injector`) via one-field auth server setup, animated creation, default Steve skin, and skin editor. |
| **Profiles** | Streamlined profile creation (engine selection, full loader version list, inline Horizon setup), profile editor with **Open folder**, custom icons, and direct home launch shortcuts. |
| **Content** | Integrated browser for mods, modpacks, shaders, and resource packs (Modrinth + CurseForge), OptiFine profiles, Thorium recommended-mod card, and native `.hmod` support for Cold Rust Edition. |
| **Launch Flow** | Accurate "Downloading" indicator only when files are actually fetched, rocket "Launching" animation, automatic download + launch, and crash diagnostics with actionable fixes. |
| **Play Time & RPC** | Redesigned Play Time tracker covering both engines, plus optional Discord Rich Presence for home, launching, menu, world, LAN, or server with profile icons. |
| **Settings** | Unified Settings hub with consistent cards, updated sub-pages, prominent Storage management (scoped or default), and **Update to Pro** under Updates. |
| **Languages** | Supports English, Hinglish, Hindi, and ten additional languages. |
| **Polish** | Dark UI system, smooth animations, first-launch terms and onboarding guide, and an About screen with full credits and licenses. |

---

## Screenshots

| Home | Create Profile |
|:--:|:--:|
| <img src="assets/readme/screenshots/home.png" alt="Home screen" width="100%"> | <img src="assets/readme/screenshots/create-profile.png" alt="Create profile screen" width="100%"> |

| Friends | Host a World |
|:--:|:--:|
| <img src="assets/readme/screenshots/friends.png" alt="Friends screen" width="100%"> | <img src="assets/readme/screenshots/multiplayer.png" alt="Multiplayer hosting screen" width="100%"> |

| Cold Rust Edition In-Game | Settings |
|:--:|:--:|
| <img src="assets/readme/screenshots/cs-rust-edition.png" alt="Cold Rust Edition gameplay" width="100%"> | <img src="assets/readme/screenshots/settings.png" alt="Settings screen" width="100%"> |

---

## Installation

1. Download `ColdLauncher-release.apk` from the [latest release](https://github.com/craftstudioteam/CS-LAUNCHER-PLUS/releases/latest).
2. Enable app installations from your browser or file manager if prompted by Android.
3. Launch **ColdLauncher**, accept the terms, add an account (a local account works right away), and tap **PLAY**.

### System Requirements

| Requirement | Java Engine | Cold Rust Edition |
|:--|:--|:--|
| **Android** | 5.0+ | 9.0+ |
| **Architecture** | `arm64`, `arm32`, `x86_64` | `arm64` |
| **RAM** | 2 GB (4 GB recommended for mods / 1.17+) | 2 GB |
| **Storage** | ~1 GB + game data | ~300 MB + game data |

---

## Compatibility

- **Minecraft Versions:** `rd-132211` through `26.x` snapshots on the Java engine; `26.3` on Cold Rust Edition.
- **Mod Loaders (Java Engine):** Forge, NeoForge, Fabric, Quilt, and OptiFine.
- **Cold Rust Edition Mods:** Runs sandboxed `.hmod` mods only — Fabric, Forge, and NeoForge Java mods are not supported on this engine.
- **Multiplayer Servers:** Compatible with standard Java Edition servers and `e4mc` hosted worlds. Always check individual server rules regarding custom or third-party clients before joining.

---

## Community & Links

- **Discord:** <https://discord.gg/dmteYqZZyY> — support, Pro upgrades, and announcements
- **YouTube:** <https://youtube.com/@craft-studio-official> — guides, updates, and showcases
- **Website:** <https://official.craftstudios.site>
- **Bug Reports:** Open an issue in the repository and attach logs using the in-app **Share log** button.

---

## License & Credits

**ColdLauncher** is free software licensed under **GNU LGPL v3**, forked from the [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher) ecosystem ([Amethyst](https://github.com/AngelAuraMC/Amethyst-Android)).
**Cold Rust Edition** is **MIT** licensed, derived from [Horizon](https://github.com/horizon-rust/horizon) by Ludovic Marie and contributors and [Horizon Android](https://github.com/Vasysik/horizon-android) by Vasysik, with modifications published at [craftstudioteam/cs-rust-edition-](https://github.com/craftstudioteam/cs-rust-edition-).

Full component attributions and licenses are available in-app under **About › Legal › Open source notices**, as well as in `NOTICE` and `assets/licenses`. Key dependencies include OpenJDK (`GPL-2.0+CE`), LWJGL (`BSD-3`), GLFW / SDL3 (`zlib`), Holy GL4ES, Mesa/Zink (`MIT`), LTW (`LGPL-3`), MobileGlues / ColdGE (`LGPL-2.1`), `wgpu`, `winit`, `e4mc` (`MIT`/`Apache-2.0`), and `authlib-injector` (`AGPL-3`, separate program).

Minecraft is a trademark of Mojang Synergies AB / Microsoft. "StackPulse Devs", "ColdLauncher", "Cold Engine", and "Cold Rust Edition" belong to **StackPulse Devs**. Privacy policies are available in-app (**About › Privacy policy**) and in `PRIVACY_POLICY_en` / `PRIVACY_POLICY_hi`.

<div align="center">
<br>
<sub>Crafted with ❤ by <strong>StackPulse Devs</strong> and the open-source community.</sub>
</div>
