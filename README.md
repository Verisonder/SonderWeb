<p align="center">
  <img src="docs/assets/banner.svg" alt="SonderWeb" width="100%">
</p>

<p align="center">
  <a href="https://github.com/Verisonder/SonderWeb/releases"><img alt="Releases" src="https://img.shields.io/badge/download-APK-8AB4F8?style=flat-square"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-8AB4F8?style=flat-square">
  <img alt="Engine" src="https://img.shields.io/badge/engine-GeckoView-8AB4F8?style=flat-square">
  <img alt="uBlock Origin built in" src="https://img.shields.io/badge/uBlock_Origin-built_in-8AB4F8?style=flat-square">
  <a href="LICENSE"><img alt="Apache-2.0" src="https://img.shields.io/badge/license-Apache--2.0-8AB4F8?style=flat-square"></a>
</p>

<p align="center">
  <b>A private, minimal web browser for Android.</b><br>
  Firefox's engine underneath, uBlock Origin built in, the whole screen for the page. No account needed, no telemetry.
</p>

<p align="center">
  <a href="https://github.com/Verisonder/SonderWeb/releases"><b>⬇ Download the APK</b></a> · <a href="#sondercircle--circle-to-search"><b>◯ SonderCircle: circle to search</b></a>
</p>

---

## What it is

SonderWeb is a calm, quiet browser in the spirit of Helium on the desktop: almost no interface, the page edge to edge, and privacy switched on from the first launch. It's built on GeckoView, the engine of Firefox for Android, so add-ons from addons.mozilla.org work too.

Nothing is sent to any SonderWeb server, because there isn't one.

## Themes

<p align="center">
  <img src="docs/assets/themes.png" alt="The five themes that come with SonderWeb: Thumbline, Thumbline Glass, Cartridge, Sidecar and Null" width="100%">
</p>

A theme changes the whole browser. This is Thumbline:

<p align="center">
  <img src="docs/assets/theme-parts.png" alt="Thumbline's start page, menu, tab list, search page and settings" width="100%">
</p>

## SonderCircle — circle to search

**A more private circle to search.** The screenshot stays on your phone; only what you circle or pick is sent, and only to the search engine you choose. No Google account needed.

**SonderCircle** is a small companion app that brings *circle to search* to any Android phone, with SonderWeb doing the searching. It comes in every release as `SonderCircle-x.y.z.apk`, or install it from SonderWeb's Settings › SonderCircle.

- **Open it from anywhere:** its Quick Settings tile, its app icon, or as your phone's assistant (hold home or power, where the phone lets you choose one).
- **The screen glows and settles into a card.** Draw around anything to search it by picture, or tap a word to pick text (drag the handles for more), then **Copy** or **Translate**.
- **Results slide up in a sheet, inside SonderWeb,** with your own sign-ins and uBlock Origin. Open them in a full tab with one tap.
- **Translate the screen:** the translation is painted over the text on the screenshot. Hold the button to pick the language.
- **Zoom in** with two fingers to circle something small.
- **Your choice of engines:** text with SonderWeb's own search engine or another (!bangs work), pictures with Google Lens, Bing or Yandex. The length of the opening animation is yours to set too.
- **Updates itself** from its own settings, like SonderWeb.

It needs one switch under Accessibility, used only to take the screenshot when you open it: it reads no screens, sees no typing and listens to no events. Android 11 or newer.

## Features

| | |
|---|---|
| **uBlock Origin, built in** | Ads, trackers and malware blocked from the first page. Tap the shield in the bar for the count, the element picker or to switch it off for a site — in a panel restyled to match the browser. |
| **Other extensions** | Add more from addons.mozilla.org: ⋮ › Extensions › Get more extensions. |
| **Hardened engine** | Strict tracking protection, fingerprinting protection, cookies kept apart per site and trackers' cookies purged, bounce-tracking protection, tracking parameters stripped from links, tracking redirects (Google, Facebook, YouTube, Reddit…) skipped straight to the real page, AMP pages swapped for the real site, WebRTC kept from revealing your local IP, HTTPS only, sites kept from probing your home network, Global Privacy Control. |
| **Shred site data** | ⋮ › Shred site data: confirm, watch the page get clawed apart, and the site's tabs, cookies and stored data are gone. Your history and bookmarks stay. |
| **Picture-in-picture** | Leave the app while a video plays and it keeps going in the phone's small window, without the pauses YouTube adds. Switch tabs or open Settings and it plays on in a floating window inside the app: drag it, throw it to a side, pinch it bigger or smaller. |
| **Really private tabs** | Pure black and kept apart from your history, bookmarks and shortcuts. Locked behind your fingerprint every time you go in, no screenshots, no tab previews, incognito keyboard, encrypted DNS (Quad9), nothing kept once closed. |
| **The page gets the screen** | The bar floats, then shrinks into a small round button as you scroll, or slides away. Swipe the bar sideways to put it away, long-press the button to tuck it out of sight. The status bar can stay, hide while you scroll, come back on a small scroll up, or stay off the start page. |
| **Quick gestures** | Hold the address and slide onto the + for a new tab. Hold your profile picture and slide onto Home for the start page. Hold the tabs button and slide onto any open tab to switch. Swipe the bar up for your tabs (optional), down or sideways to put it away. Pull down at the top of a page to reload. |
| **Tabs your way** | A grid of cards or a list of rows, at the top or near your thumb, with an optional grid/list switch. Swipe a tab sideways to close it, and Undo brings it back with its history. Tabs you haven't used in a while, or older copies of an open page, gather in one row and close themselves after a few days if you like. |
| **Profiles** | Separate profiles, each with its own sign-ins and site data, and if you like its own history, bookmarks, tabs and shortcuts. A profile takes its name and picture from the Google account you sign in with. Off until you turn it on. |
| **Firefox Sync, if you want it** | In **SonderWeb Sync**, a second app built from the same code (the normal SonderWeb doesn't carry Mozilla's sync libraries at all). Off until you turn it on in Settings › Firefox Sync. Sign in with your Mozilla account and your bookmarks (with their folders), history, open tabs, passwords, addresses and payment cards sync both ways with Firefox on your other devices (pick which in Choose what to sync). See your other devices' tabs in the tab switcher, and send a page to another device from the menu. SonderWeb also saves the passwords, addresses and cards you choose and fills them in. Everything is encrypted on the phone before it leaves it. Settings › About › Copy everything moves your settings, start page, history, bookmarks and open tabs between SonderWeb and SonderWeb Sync. |
| **Works with your password manager** | Sign-in fields bring up Proton Pass, Bitwarden or whichever manager you use, and passkeys work too. |
| **A start page** | The time, a greeting, the weather (Open-Meteo; only the place you pick is sent) and the shortcuts you add, with the sites' own icons. Star a site in the menu to pin it there; hold and drag a shortcut to move it. Under the shortcuts, add rows of your own collections, bookmarks, most and recently visited sites, or recently closed tabs. Hold the time for a few seconds to change its font. |
| **A home screen widget** | A search bar for your home screen, styled your way: dark, light, following the phone or your wallpaper's colours, with a mic, picture search and up to four apps or animated icons of your choice. |
| **Translate pages** | ⋮ › Translate page, with the engine's own on-device models, like Firefox: the page's text never goes to a translation service. |
| **!bangs and your search engine** | `!w Tangier`, `!yt lofi`, `!gh sonder` search a site directly. DuckDuckGo by default, restyled to match the browser; Brave, Startpage, Qwant, Ecosia, Kagi, Google, Bing or your own. |
| **Asks before opening apps** | A link an app could open asks first: open the app, or stay in the browser. |
| **Encrypted DNS** | Off by default so a VPN or DNS blocker keeps working; Quad9, Mullvad or Cloudflare when you want it. |
| **Themes** | Change how the whole browser looks, or only parts of it: colours, bar, menu, tabs, start page, settings, search page and widget. Five come with it. Make your own with simple controls, piece by piece or in code, share it in Community themes, and rate other people's. |
| **Yours to shape** | Light, dark or system theme, with pure black (OLED) for the dark side; bar on top or bottom, floating or docked, at the size you like; the small button in any corner or anywhere you set; a plain menu or one grouped like Firefox's; a round or squircle app icon. |
| **Import / Export** | Save your settings, start page and bookmarks to a file and bring them back (or to another phone). Bookmarks come and go as the HTML file Chrome, Firefox, Edge, Brave and Safari use. |
| **Tabs that remember** | The tab list shows a picture of each page and keeps it when the app restarts. A page that comes back blank after you've been away is redrawn by itself. |
| **Updates inside the app** | A blue dot when a new version is out, with what's new; one tap downloads and installs it. By itself on Wi-Fi, while you're not using it (Android 12 and newer; can be turned off, mobile data only if you say so). A cut-off download carries on where it stopped, and the file is deleted once installed. |
| **On your phone only** | History, bookmarks and downloads stay on the device. Downloads keep going when you leave the app. |

## Install

1. Download `SonderWeb-x.y.z.apk` from the [releases](https://github.com/Verisonder/SonderWeb/releases) and open it. Want Firefox Sync? Take `SonderWeb-Sync-x.y.z.apk` instead (or as well: they're separate apps and can be installed side by side).
2. Allow installing from your browser or file manager if Android asks.
3. Optional: Settings › Default browser, so links from other apps open in SonderWeb.
4. Optional: `SonderCircle-x.y.z.apk` for circle to search (or Settings › SonderCircle). Open it once and turn on its switch under Accessibility; if Android greys it out, App info › ⋮ › Allow restricted settings.

Android 8.0 or newer, 64-bit phones. SonderCircle: Android 11 or newer.

## How it is built

```
app/src/main/java/com/verisonder/sonderweb/
  browser/   the engine, tabs, extensions, downloads, private-tab locking, shredding
  core/      address bar logic, !bangs, search engines (plain Kotlin, tested)
  data/      settings, history and bookmarks (SQLite), weather
  sync/      Firefox Sync's shared parts
app/src/sync/       SonderWeb Sync only: Firefox Sync (Mozilla account; syncing bookmarks, history, open tabs, passwords, addresses and cards)
app/src/standard/   stand-ins, so the normal SonderWeb builds without Mozilla's sync libraries
  ui/        Jetpack Compose: bar, start page, tabs, menu, settings, shred animation
  circle/    SonderCircle's circle screen: drawing, text picking, results sheet, screen translation
app/src/main/assets/extensions/style/     the built-in DuckDuckGo look
app/src/main/assets/extensions/shields/   WebRTC protection, de-AMP, tracking-redirect skipping
app/src/sync/assets/extensions/fxa/       the sign-in channel for Firefox Sync
app/ublock-look/                          the look added to uBlock Origin's panel
circle/                                   SonderCircle: the screenshot (accessibility), Quick Settings tile, assistant, its settings
```

Kotlin and Jetpack Compose on GeckoView. Firefox Sync uses Mozilla's own account and sync libraries (application-services). The build downloads GeckoView and those libraries from Mozilla's Maven repository and the signed uBlock Origin release named in `gradle/libs.versions.toml`, and ships it as a built-in extension.

### Building

Needs JDK 17 and the Android SDK.

```sh
gradle assembleStandardDebug   # SonderWeb
gradle assembleSyncDebug       # SonderWeb Sync
gradle :circle:assembleDebug   # SonderCircle
```

## Privacy

No account needed to browse, no analytics, no crash reports, no SonderWeb servers. The only requests SonderWeb makes on its own are the weather for the place you choose (Open-Meteo), site icons for your shortcuts and tabs (from the site itself, or DuckDuckGo's icon service), and a look at this repository's latest release to tell you about updates and download them (GitHub). Opening Community themes gets the list of shared themes, their pictures and those of their makers from GitHub. To share or rate one you sign in to GitHub: SonderWeb can then only write on the themes page there, and your GitHub name and what you send are public. If you turn on Firefox Sync in SonderWeb Sync, it also talks to Mozilla's account and sync servers, signing in as Firefox for Android; what it syncs is encrypted on the phone first, so Mozilla can't read it. Everything else is the pages you open.

SonderCircle takes a screenshot only when you open it, and keeps it only on the phone. Reading the words on it happens on the phone too (Google ML Kit, offline). What leaves the phone is what you ask for: the part you circle goes to the picture search you chose (Google Lens by default), the words you pick to your search engine, and **Translate** sends the screen's words to Google Translate. It also asks GitHub whether a new SonderCircle is out.

## Using SonderWeb

You're welcome to use it, change it and share it — just:

- ✅ **Keep the credit** — leave the copyright and `NOTICE` in place
- 🚫 **Don't claim it as your own** — don't pass SonderWeb off as something you created; if you build on it, say it's based on SonderWeb by Verisonder
- 🚫 **Don't imply endorsement** — the SonderWeb name and logo are the author's; name them only to credit the origin

Want to do something beyond that? Just ask first. 🌐

## License

Apache License 2.0 — see [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE).

GeckoView is under the Mozilla Public License 2.0 and is used unmodified. uBlock Origin is under the GPL-3.0; it is used unmodified apart from a stylesheet and a small script added to its panel at build time (`app/ublock-look/`, under the same GPL-3.0). Fonts: Inter, and the start page clock's fonts (Unbounded, Philosopher, Doto, Space Grotesk, Fraunces, Cinzel, Michroma, Major Mono Display, Zen Dots, Bungee, Silkscreen), all SIL Open Font License. Text recognition in SonderCircle: Google ML Kit, under its own terms.

<p align="center"><sub>By <a href="https://github.com/Verisonder">Verisonder</a></sub></p>
