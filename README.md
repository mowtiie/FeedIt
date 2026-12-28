<div align="center">

<img src="metadata/en-US/images/icon.png" alt="FeedIt icon" width="160" height="160">

# FeedIt

**A simple, private place to follow your feeds.**

FeedIt is a free, open-source feed reader for Android with a Material 3 interface. There is no account, server or analytics: feeds and their images are downloaded straight from their publishers, and your subscriptions and reading history stay on your device.

![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)

</div>

## Features

**Feeds**

* RSS, Atom and JSON Feed. Paste a website address and FeedIt looks for its feed.
* Tags to group your subscriptions.
* OPML import and export, to move to or from another reader.

**Reading**

* One article list you can search, sort, and filter by unread, read or starred.
* A built-in reader with adjustable text size, or open a feed's articles in your browser.
* List, card and magazine layouts.
* Swipe an article to mark it read or star it, or mark everything in view as read.

**Sync and storage**

* Background sync from every 15 minutes to every 12 hours, on Wi-Fi only if you like.
* Notifications for just the feeds you pick.
* Old articles are cleared after the period you set. Starred ones are kept.

**Appearance and privacy**

* Light and dark themes, three contrast levels and optional dynamic color.
* Crash reports are never sent automatically.
* See the [privacy policy](PRIVACY.md) for what stays on your device and what is sent.

## Screenshots

### Phone

<p align="center">
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-1.jpg"><img src="metadata/en-US/images/phoneScreenshots/screenshot-1.jpg" width="200" alt="The article list"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-2.jpg"><img src="metadata/en-US/images/phoneScreenshots/screenshot-2.jpg" width="200" alt="Reading an article"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-3.jpg"><img src="metadata/en-US/images/phoneScreenshots/screenshot-3.jpg" width="200" alt="Sorting and filtering"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-4.jpg"><img src="metadata/en-US/images/phoneScreenshots/screenshot-4.jpg" width="200" alt="The magazine layout"></a>
</p>
<p align="center">
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-5.jpg"><img src="metadata/en-US/images/phoneScreenshots/screenshot-5.jpg" width="200" alt="Feeds and their tags"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-6.jpg"><img src="metadata/en-US/images/phoneScreenshots/screenshot-6.jpg" width="200" alt="Adding a website"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-7.jpg"><img src="metadata/en-US/images/phoneScreenshots/screenshot-7.jpg" width="200" alt="Dark theme"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-8.jpg"><img src="metadata/en-US/images/phoneScreenshots/screenshot-8.jpg" width="200" alt="Sync and notification settings"></a>
</p>

## Getting started

You need Android 10 or later.

1. Tap **+**, then **Feed**, and enter a feed or website address.
2. Or open **Settings** and choose **Import OPML** to bring in your subscriptions.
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
