# MTV

A standalone, native Android TV live-channel browser. The interface is an original,
minimal, remote-first design; it does not use Apple branding or assets.

## Build and run

Open this directory in Android Studio, or install JDK 17, Android SDK Platform 35
and build tools, then run `./gradlew :app:assembleDebug :app:testDebugUnitTest`.
Install `app/build/outputs/apk/debug/app-debug.apk` on an Android TV device or
emulator running Android 8.0 (API 26) or later. A working Internet connection is
required. The Gradle wrapper downloads Gradle on first use.
Run `./gradlew :app:connectedDebugAndroidTest` for the player navigation tests
on a disposable TV emulator; the test runner may uninstall the app and its data.

Use the remote to choose a country. The choice is saved locally and can be changed
under Settings. Browse vertically through categories and horizontally through
channels; press Select to play. Media3's TV-operable on-screen controls support
play/pause and seeking when the stream permits it. Controls remain hidden while
playing. Press Select or the remote Pause button to pause and reveal them; use Play
or the on-screen play control to resume. Press Back to return and release playback.
There is no separate on-screen exit button.
Starting with 1.1, MTV checks GitHub for updates when the main screen launches
and downloads a newer APK in the background. **Settings → Check for updates**
checks again. MTV verifies the download before offering it; Android still asks
you to confirm installation and may first ask you to allow installs from MTV.
When guide data is available, the current program appears under the channel name
and in the player while its controls are visible.
Hold Select on a channel and choose Move. Use the directional buttons to preview
a position within or between rows; Select saves it and Back cancels the move.
Moving into Favorites adds a favorite without removing it from its category;
moving out of Favorites removes the favorite and places it in the chosen row.
The menu also offers Add to Favorites or Remove from Favorites directly.
Favorites, placements and channel order are stored separately per country.
Favorites always stays first. The default category order is News, Movies,
Entertainment, General, Music, then other categories.
For Israel, News contains the six requested channels when the catalog provides
eligible sources. Other news channels remain accessible under "Other news".
If a requested entry is unavailable, its name is shown above the News row.
When Israel is selected, known channel names and catalog-provided Hebrew alternatives
are shown in Hebrew. New channels without a known Hebrew name retain their original
name until a translation is available. Other countries retain their catalog names.
Streams can be offline, geoblocked, incompatible, or unavailable; playback tries
up to five listed sources before showing retry and a remote Back hint.

## Publishing updates

Increment `versionCode` and `versionName` in `app/build.gradle`. Run
`./gradlew :app:assembleRelease`, then sign the release APK with Android SDK
`apksigner` using the same release keystore and key as previous versions.
Verify it with `apksigner verify` before publishing. Keep the keystore and its
credentials outside this repository; a debug APK is not a release APK.

Publish the signed APK on [MaorS/MTV Releases](https://github.com/MaorS/MTV/releases)
as a stable release tagged `v<versionName>` and marked latest. Name the asset
`MTV-<versionCode>.apk` (for example, `MTV-2.apk` for `v1.1`); the updater uses
the asset name to compare versions and the GitHub-provided SHA-256 digest to
verify the download. The first installation of an updater-enabled version must
be done manually.

## Catalog and rights

Channel metadata and stream references are retrieved from the public
[IPTV-org API](https://github.com/iptv-org/api), which draws on the
[IPTV-org database](https://github.com/iptv-org/database) and
[IPTV-org IPTV](https://github.com/iptv-org/iptv). The app filters closed and
adult channels and accepts HTTPS `.m3u8` HLS sources only. Consequently, some
countries or channels may have no playable entries. Stream data is maintained
by third parties, not this application; availability and accuracy are not assured.
The directory may contain links without distribution rights. Public availability
does not establish a license: operators must independently verify rights,
geographic restrictions and applicable terms before using or distributing this
app and its catalog. No streams or third-party logos are bundled.

Current-program information comes from the
[Broadcast Atlas XMLTV guide](https://broadcastatlas.com/developers#players).
Its sources include [TVmaze](https://www.tvmaze.com/api#licensing), licensed
CC BY-SA 4.0, and other providers listed in the
[source credits](https://broadcastatlas.com/about#sources). Atlas offers its
guide for player use, but rights for individual third-party listings have not
been verified; operators must independently check those rights and terms.
Only exact IPTV-org channel IDs and their `@SD` entries are matched. Coverage
varies: for example, the guide included Keshet 12 but not Kan 11 when checked.
Unmatched or unavailable programs are omitted. Schedules can be delayed or
inaccurate; their stated start and end times determine what is shown.

## Design and operational notes

`domain` defines catalog entities, grouping and the repository contract; `data`
streams and filters the remote JSON without retaining the entire global catalog;
`ui` uses recycled TV-focusable lists; `player` owns the Media3 player and
releases it when the screen stops. Preferences store the selected country,
favorites, and custom row and channel ordering locally. The package ID remains
`com.mtv.tv` to preserve settings on upgrade.
The launcher uses an original adaptive MTV icon and matching 16:9 Android TV banner;
all artwork is lightweight vector graphics, without Apple logos or bundled fonts.
Catalog and playback requests contact third-party servers directly; their operators
can see the device IP and any catalog-provided user-agent or referrer. No analytics
are included. Guide requests contact Broadcast Atlas directly every 30 minutes
while the app is visible, retrying failures after five minutes. Playback supports
the formats and redirects supported by Media3 and
the device; cleartext traffic is disabled. See the upstream projects for their
own licenses and terms. This project has no affiliation with IPTV-org, Apple,
or the television network of the same name.
