<div align="center">

<img src="metadata/en-US/images/icon.png" width="128" alt="FeedIt icon">

# FeedIt

A simple, private RSS reader for Android. No account, no tracking; everything stays on your device.

<img src="metadata/en-US/images/screenshots/screenshot_1.jpg" width="30%"> <img src="metadata/en-US/images/screenshots/screenshot_2.jpg" width="30%"> <img src="metadata/en-US/images/screenshots/screenshot_7.jpg" width="30%">

</div>

## Features

- RSS, Atom and JSON Feed, with feed auto-discovery
- Tags, search, filters and starred articles
- Built-in reader and four list layouts
- Background sync with per-feed notifications
- OPML import and export
- Light, dark and Material You themes

Requires Android 10 or newer.

## Verify a download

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

## Build

With Android SDK 37:

```
./gradlew assembleDebug
```

## License

[GPL-3.0](LICENSE). Issues and pull requests are welcome.
