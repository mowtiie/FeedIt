# FeedIt: product and architecture spec

Open-source (GPLv3) RSS, Atom and JSON Feed reader for Android with a Material 3 interface.
Package: `com.mowtiie.feedit` · minSdk 29 (Android 10) · target SDK 36 · compile SDK 37 · one app module (`:app`).

## Decisions

| Topic | Decision |
|---|---|
| Language | Java 11 |
| UI | XML layouts with ViewBinding, Material 3 (DayNight), Navigation component, one host activity |
| Architecture | MVVM with `AndroidViewModel` and `LiveData` |
| Storage | SQLite with hand-written DAOs; settings in SharedPreferences |
| Networking | OkHttp, HTTPS only |
| Images | Glide |
| Background work | WorkManager |
| Data | On the device only: no account, backend or analytics |
| Crash reports | Saved to a local file and shown on next launch; never sent automatically |
| License | GPLv3 |

## Out of scope

Accounts, a sync server, analytics, ads, podcast audio playback and xml:base-relative links.

## Architecture

```
UI (Activities, Fragments, adapters)
  │
ViewModel (LiveData)
  │
FeedRepository (single-thread executor) · SettingsRepository
  │
ArticleDao, FeedDao, TagDao → DatabaseHelper (SQLite)

SyncWorker → SafeHttp → parser → ArticleMapper → DAOs → notifications
```

| Package | Contents |
|---|---|
| `data` | database helper, DAOs, repositories, the paged `ArticleList`, OPML import and export |
| `model` | `Article`, `Feed`, `Tag`, `FeedTags` |
| `net` | shared OkHttp clients, redirect handling, fetching, feed discovery |
| `parser` | RSS and Atom, JSON Feed, OPML, dates |
| `sync` | worker, scheduling, article mapping, retention, notifications |
| `ui` | `activities`, `fragments`, `adapters`, `viewmodel` |
| `util` | bottom sheet, dialogs, insets, theming, custom views and gestures |
| `crash` | crash handler and report dialog |

## Data model (SQLite, version 4)

- `feeds`: `id`, `url` (unique), `title`, `site_url`, `description`, `favicon_url`, `image_url`, `etag`, `last_modified`, `last_fetched`, `notify_new`, `open_mode`, `created_at`, `last_error`
- `tags`: `id`, `name` (unique), `color` (unused by the UI), `created_at`
- `feed_tags`: `feed_id`, `tag_id`, both cascading on delete
- `articles`: `id`, `feed_id` (cascading), `guid`, `title`, `link`, `author`, `summary`, `content`, `image_url`, `published_at`, `fetched_at`, `is_read`, `is_starred`; unique on (`feed_id`, `guid`)

Upgrades: 2 added `feeds.last_error`; 3 replaced single-column article indexes with composite ones; 4 made the publication date index descending. Foreign keys are enforced and write-ahead logging is on.

## Sync and retention

- A periodic run, a manual refresh and a per-feed refresh, each under its own unique work name.
- The interval is 15 minutes to 12 hours (default 1 hour), optionally on unmetered networks only.
- Up to four feeds are fetched at a time, using `ETag` and `Last-Modified`. Recently fetched feeds are skipped.
- Unstarred articles older than the retention period (30, 90, 180 or 365 days, or forever; default 90) are removed and not imported again.
- Feeds with notifications on post one notification per new article, with Mark read and Open actions.

## Navigation

- `MainActivity` hosts the app bar, the drawer and the `NavHostFragment`.
- The article list is the start screen. It, Feeds, Tags and Settings have the drawer, which shows those four with the current one selected and an unread badge on Articles; Back from the other three returns to the list. Screens opened from them have an up arrow.
- Starred is a filter on the list, chosen in the sort and filter sheet and remembered.
- Other destinations: one feed's articles, Add or edit feed, Feed notifications, License.
- `ArticleDetailActivity` is the reader; `NotificationOpenActivity` opens an article from a notification.

## Settings

Theme (system, light, dark), contrast (standard, medium, high), dynamic color, article layout (list, card, magazine), default open mode (in app or browser), reader text size, notifications, Wi-Fi only, sync frequency, retention, backup and restore (OPML import and export), and about, including the license screen.

## Backup

Android backup includes the database and shared preferences only.

## Roadmap

Released up to 1.4. The current cycle is 1.5; its scope is not decided yet.

## Known gaps

No tests cover a full `SyncWorker` run, `MainViewModel` or the UI; `ExampleInstrumentedTest` is still the template.
