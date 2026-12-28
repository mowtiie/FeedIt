# Changelog

All notable changes to FeedIt are listed here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.5] - 2026-12-29

### Added
- A privacy policy, linked from Settings

### Changed
- All and Starred are one article list, titled "Articles", with "Starred" as a filter
- The drawer has a compact title and holds Articles (with an unread badge), Feeds, Tags and Settings
- Filter and sort are one button that opens a sheet; Feeds and Tags sort the same way
- "Mark all as read" moved to the top bar
- Add buttons are round with just an icon, and the "New item" menu follows Material 3
- Simpler Settings, with a reordered About section and "Backup and restore" for OPML
- Contrast is turned off while dynamic colors are on, where it had no effect
- The license opens on its own screen
- Messages about OPML imports and unsaved tags show as short pop-ups

### Removed
- The startup page setting; if you started on Starred, the Starred filter is on
- The starred, feed and tag counts in the drawer

### Fixed
- A crash when a tag couldn't be created after leaving the article list

## [1.4] - 2026-12-13

### Changed
- The List and Card layouts use Material 3 lists
- Swipe indicators on articles are rounded and keep their icon centered
- "Mark all as read" hides while you scroll down
- "Mark all as read" has its own color, so it stands apart from "New item"

### Removed
- The Compact layout; if you used it, you now see Card

### Fixed
- Clipped shadow around the "New item" button
- Read articles not appearing faded in the List and Card layouts

## [1.3] - 2026-12-04

### Added
- Swipe sideways in the reader to move between articles
- Change the text size while reading
- Apply your default open mode to existing feeds

### Changed
- Redesigned reader with a cleaner layout and a bottom action bar
- Less jumping as article images load
- Reorganized, clearer settings

### Fixed
- OPML imports ignoring your default open mode
- Blank pages for articles with no text
- A single feed's screen not showing its name

## [1.2] - 2026-12-03

### Added
- Search, sort and swipe actions for feeds and tags

### Changed
- Much faster syncing, especially on networks with broken IPv6
- Smoother long article lists that load as you scroll
- Refreshed buttons, swipe gestures and list design, with fewer accidental pull-to-refreshes
- Filter and sort moved to the top bar
- About moved into Settings

### Fixed
- Opening articles from notifications

## [1.1] - 2026-10-27

### Added
- Swipe an article right to toggle read, left to toggle star
- Read and unread filters
- Inline images, previous and next article, and adjustable text size in the reader
- A default open mode (in app or browser) for new feeds and imports
- A setting for how long unstarred articles are kept
- "Mark read" and "Open" actions on notifications
- Sync a single feed from its article list
- Counters in the drawer for All, Starred, Feeds and Tags
- The last sync error of each feed, with a summary when a refresh fails
- Cancel while a feed is being added
- RSS 1.0 and JSON Feed support

### Changed
- Better handling of YouTube, Mastodon and other feeds with unusual structure
- Website addresses find their feed more often
- `http://` feed links are upgraded to `https://`
- Add actions on Feeds and Tags are floating buttons
- "Mark all read" applies to the articles in view only, with Undo
- One default article layout across the app

### Fixed
- Feeds with an RSS channel element failing to parse
- Feed sync not running
- Stuck swipe rows, drawer badge alignment and hidden star and share actions
- Backup rules, errors for cleartext connections and the battery optimization permission

## [1.0] - 2026-07-20

First release: an RSS and Atom reader with tags, starred articles, background sync and OPML import and export.

[Unreleased]: https://github.com/mowtiie/FeedIt/compare/v1.5...HEAD
[1.5]: https://github.com/mowtiie/FeedIt/compare/v1.4...v1.5
[1.4]: https://github.com/mowtiie/FeedIt/compare/v1.3...v1.4
[1.3]: https://github.com/mowtiie/FeedIt/compare/v1.2...v1.3
[1.2]: https://github.com/mowtiie/FeedIt/compare/v1.1...v1.2
[1.1]: https://github.com/mowtiie/FeedIt/compare/v1.0...v1.1
[1.0]: https://github.com/mowtiie/FeedIt/releases/tag/v1.0
