<div align="center">

<img width="" src="metadata/en-US/images/icon.png"  width=160 height=160  align="center">

# FeedIt

**Your feeds. Read your way.**

FeedIt is a simple, open-source RSS and Atom feed reader for Android. No account, no server of ours, no tracking. Feeds are fetched directly from their own source, and everything stays on your device.

</div>

## Features

* **Free and Open Source:** Enjoy complete transparency and community-driven development.
* **No Account, No Tracking:** There's no login, no analytics, and nothing phoning home beyond fetching the feeds you actually subscribed to. Everything you read, star, and organize stays in a local database on your device.
* **Feed Management:** Add a feed by URL, with auto-discovery so pasting a site's homepage usually finds its feed for you. Organize with freeform tags, set each feed to open articles in-app or in your browser, and cancel a slow add at any time.
* **Feeds & Tags Screens:** Search and sort both lists. Swipe a feed right to delete or left to edit; swipe a tag right to delete, or tap it to rename. Deleting always asks first.
* **Broad Format Support:** RSS 2.0, RSS 1.0, Atom, and JSON Feed, including YouTube and Mastodon feeds. Insecure `http://` feed links are upgraded to `https://`.
* **Multiple Article Layouts:** List, Compact, Card, or Magazine. Pick the density and style that actually fits how you read, from a quick headline scan to a full-image-forward view.
* **Search, Filter & Sort:** Full-text search, an Unread/Read filter that remembers your choice, a Starred view, and sorting by newest, oldest, unread-first, or by feed, all from the top bar.
* **Swipe Gestures:** Swipe an article right to toggle read, or left to toggle its star. "Mark all read" covers everything in the current view and comes with an Undo.
* **Built to Stay Quick:** Long article lists load a page at a time, and feed requests race IPv4 against IPv6, so a network with broken IPv6 doesn't stall a sync.
* **Background Sync, On Your Terms:** Choose a sync interval from 15 minutes to 12 hours, restrict it to Wi-Fi, or just pull to refresh. Feeds are fetched concurrently, so one slow server doesn't hold up the rest. Feeds checked moments ago are skipped, and feeds that fail to sync show their last error.
* **Notifications:** Per-feed toggles for new-article alerts, with their own searchable and sortable management screen. Each alert can mark the article read or open it, new articles are grouped under a summary, and a single master switch silences everything.
* **Reader:** Read articles in-app with previous/next navigation and an adjustable text size.
* **Storage Control:** Choose how long to keep unstarred articles (30 days to forever). Starred articles are never pruned.
* **Quick Actions:** Long-press an article for a bottom sheet context menu to mark read/unread, star, share, or open in your browser without leaving the list.
* **Appearance:** Choose System, Light, or Dark theme; boost contrast for readability; and opt into Material You dynamic color that matches your device's wallpaper.
* **OPML Import & Export:** Bring your subscriptions in from another reader, straight from the first-launch screen or from Settings, or take them with you if you ever want to leave.
* **Crash Reports:** If the app encounters an unexpected error, a dialog on the next launch lets you copy the technical details to your clipboard or save them to a file. Nothing from your feeds or reading history is ever included, and nothing is sent automatically.

## Requirements

Android 10 (API 29) or newer.

## Screenshots

<div align="center">
	<div>
	  <img src="metadata/en-US/images/screenshots/screenshot_1.jpg" width="30%" />
    <img src="metadata/en-US/images/screenshots/screenshot_2.jpg" width="30%" />
    <img src="metadata/en-US/images/screenshots/screenshot_3.jpg" width="30%" />
	  <img src="metadata/en-US/images/screenshots/screenshot_4.jpg" width="30%" />
    <img src="metadata/en-US/images/screenshots/screenshot_5.jpg" width="30%" />
    <img src="metadata/en-US/images/screenshots/screenshot_6.jpg" width="30%" />
	</div>
</div>

## Verification

APK releases on GitHub are signed using my key. They can
be verified using
[apksigner](https://developer.android.com/studio/command-line/apksigner.html#options-verify):

```
apksigner verify --print-certs --verbose feedit.apk
```

The output should look like:

```
Verifies
Verified using v1 scheme (JAR signing): false
Verified using v2 scheme (APK Signature Scheme v2): true
Verified using v3 scheme (APK Signature Scheme v3): false
Verified using v3.1 scheme (APK Signature Scheme v3.1): false
Verified using v3.2 scheme (APK Signature Scheme v3.2): false
Verified using v4 scheme (APK Signature Scheme v4): false
```

The certificate fingerprints should correspond to the ones listed below:

```
Owner: CN=Mowtiie
Issuer: CN=Mowtiie
Serial number: 8a256fdcdde50069
Valid from: Wed Jun 10 22:57:23 PST 2026 until: Sun Oct 26 22:57:23 PST 2053
Certificate fingerprints:
         SHA1: 56:4E:2C:DB:E4:06:C9:EC:15:E6:BC:D9:0A:88:38:72:8B:FB:13:20
         SHA256: 8B:67:51:F3:C3:31:85:63:5F:98:95:30:B6:C0:73:A1:39:7B:3D:41:2B:EF:AE:69:06:A2:EB:58:45:D2:DE:63
```

**Warning:** Only install FeedIt APKs signed with the key above. Verifying the signature confirms you're running a genuine, unmodified build.

### PGP Signing

As an additional layer on top of the Android signature above, each release is also signed with my PGP key. While `apksigner` confirms the APK itself is intact, a PGP signature confirms that *I* am the one who published this specific file to GitHub. It is an independent check that doesn't rely on GitHub's account security alone.

**Public key fingerprint:**
```
9EA2 8F46 7802 5092 7643 1B69 42B5 FA42 AA63 90E1
```

Download and import the key from my website, or directly from this repo:

```
curl -O https://mowtiie.cc/PGP_PUBLIC_KEY.asc
gpg --import PGP_PUBLIC_KEY.asc
```

After importing, confirm the fingerprint printed by GPG matches the one listed above. That match is what actually establishes trust, not the import step itself. Fetching the key over HTTPS from a domain you already trust is arguably a stronger anchor than a keyserver, since keyservers accept uploads from anyone and don't vouch for identity.

Each release includes a detached `.asc` signature alongside the APK. Verify a downloaded release with:

```
gpg --verify feedit-vX.X.apk.asc feedit-vX.X.apk
```

A valid signature looks like:

```
Good signature from "Mowtiie <mowtiie.dev@gmail.com>"
```

**Note:** PGP signing is a supplementary trust measure, not a substitute for the `apksigner` check above. Verify both if you want the highest confidence that a release is genuine and unmodified.

## Mapping Files

Each release on GitHub includes a `mapping-<version>.txt` file alongside the APK. This file is needed to deobfuscate stack traces from crash reports. Match the file to the version shown in the crash report header and use it with `retrace` from the Android SDK.

## Building from Source

FeedIt is written in Java with XML layouts. You need the Android SDK with API 37 installed (the app still targets API 36) and a JDK that your Android Gradle Plugin version supports.

```
git clone https://github.com/mowtiie/feedit.git
cd feedit
./gradlew assembleDebug
```

Run the unit tests with `./gradlew testDebugUnitTest`. A signed release build additionally needs your own `keystore.properties` in the project root.

## Contributing

Issues and pull requests are welcome. If you're filing a bug, please include your Android version and the steps to reproduce.

## License

This project is licensed under the GNU General Public License v3.0. See the
[LICENSE](LICENSE) file for details.
