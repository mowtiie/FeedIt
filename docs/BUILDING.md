# Building FeedIt

You need Android SDK 37 and a recent JDK. Use the included Gradle wrapper (`.\gradlew.bat` on Windows).

```
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
```

The debug build installs as `com.mowtiie.feedit.debug`, next to a release install.

## Release builds

Add a `keystore.properties` file to the repository root. It is gitignored; don't commit it.

```
storeFile=/path/to/keystore.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Then run:

```
./gradlew assembleRelease
```

Without that file, release signing is skipped.
