<div align="center">

<img src="metadata/en-US/images/icon.png" alt="FeedIt icon" width="160" height="160">

# FeedIt

**A simple, private place to follow your feeds.**

FeedIt is a free, open-source RSS reader for Android with a Material 3 interface. There is no account, server or analytics: feeds are fetched straight from their sources, and your reading stays on your device.

![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)

</div>

## Features

* **The formats you follow:** RSS, Atom and JSON Feed. Paste a website address and FeedIt looks for its feed.
* **Organized your way:** tags, search, sorting, read and unread filters, and starred articles.
* **Comfortable reading:** a built-in reader with adjustable text size, or open a feed's articles in your browser.
* **Three layouts:** a text-only list, cards with thumbnails, or a magazine view with large images.
* **Quick actions:** swipe an article to mark it read or star it, or mark everything in view as read.
* **Background sync:** choose how often feeds refresh, and get notifications for the ones you pick.
* **Tidy storage:** old articles are cleared after the period you set. Starred ones are kept.
* **OPML:** import your subscriptions from another reader, or export them.
* **Themes and privacy:** light and dark, three contrast levels and optional dynamic color. Crash reports are never sent automatically.

## Screenshots

<div align="center">
  <img src="metadata/en-US/images/screenshots/screenshot_1.jpg" alt="The article list" width="30%" />
  <img src="metadata/en-US/images/screenshots/screenshot_2.jpg" alt="The article list in dark theme" width="30%" />
  <img src="metadata/en-US/images/screenshots/screenshot_7.jpg" alt="Reading an article" width="30%" />
</div>

## Getting started

You need Android 10 or later.

1. Tap **Add Feed** and enter a feed or website address.
2. Or choose **Import OPML** to bring in your subscriptions.
3. Tap an article to start reading.

To build the app yourself, see [docs/BUILDING.md](docs/BUILDING.md).

## Download

Get the `.apk` from the [Releases](https://github.com/mowtiie/FeedIt/releases) page.

To verify a download:

```
apksigner verify --print-certs feedit.apk
gpg --verify feedit-vX.X.apk.asc feedit-vX.X.apk
```

APK certificate SHA-256:

```
8B:67:51:F3:C3:31:85:63:5F:98:95:30:B6:C0:73:A1:39:7B:3D:41:2B:EF:AE:69:06:A2:EB:58:45:D2:DE:63
```

[PGP key](https://mowtiie.cc/PGP_PUBLIC_KEY.asc) fingerprint:

```
9EA2 8F46 7802 5092 7643 1B69 42B5 FA42 AA63 90E1
```

## License

This project is licensed under the GNU General Public License v3.0. See the [LICENSE](LICENSE) file for details. Issues and pull requests are welcome.
