# FTMS Indoor Bike Health Connect Bridge

FTMS Bike Bridge is an Android app that records workouts from an FTMS-compatible indoor bike over Bluetooth Low Energy. Workouts are saved in the app, exported to Android Health Connect, and can then appear in Google Health.

See [PRIVACY.md](PRIVACY.md) for how the app handles data, [CONTRIBUTING.md](CONTRIBUTING.md) to contribute, and [SECURITY.md](SECURITY.md) to report a vulnerability privately.

## Features

- Records duration, distance, speed, cycling cadence, and power.
- Shows and records your heart rate from a Bluetooth heart rate monitor, such as a chest strap or a Fitbit that shares it.
- Keeps a local, paginated workout history with summary statistics and Health Connect sync status.
- Protects local workout history with encrypted Android cloud backup and configurable retention.
- Supports one-session duration or distance targets with live progress.
- Turns each ride into Night Courier, a pixel-art game that races you against your usual ride.
- Supports manual recording or automatic background monitoring and recording.
- Restores background monitoring after a phone restart.
- Continues recording with the screen off, reconnects to the remembered bike, and finishes inactive rides automatically.
- Writes completed stationary-cycling sessions and available metric samples to Health Connect.
- Uses a Material 3 Expressive ride dashboard with the phone's dynamic light or dark color palette and a cycling-green fallback.
- Checks GitHub Releases for signed updates and verifies downloaded APKs before installation.

The app does not control resistance, estimate calories, or use the deprecated Google Fit API.

## Requirements

- An Android 14 or newer phone with Bluetooth Low Energy and Health Connect.
- An indoor bike exposing the Fitness Machine Service (`0x1826`) and Indoor Bike Data characteristic (`0x2AD2`).
- No other app, such as Zwift or Kinomap, connected to the bike at the same time.

Health Connect is built into Android 14 and newer. See the [Android Health Connect documentation](https://developer.android.com/health-and-fitness/health-connect/availability) for platform details.

## Install

1. Open the [latest GitHub release](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/releases/latest).
2. Download the `ftms-bridge-vX.Y.Z.apk` asset, not the source archives or `.sha256` file.
3. Open the APK on the phone and approve installation from the browser or file manager if Android asks.
4. Launch **FTMS Bike Bridge** and grant Nearby devices, notification, and Health Connect permissions when requested.

The Android package name is `dev.frakw.ftmsbridge`. Updates must be signed with the same release key as the installed version.

## Connect a bike

1. Wake the bike by pedaling.
2. Ensure other fitness apps are disconnected from it.
3. Tap **Scan** in FTMS Bike Bridge.
4. Select the bike and wait for the app to show **Ready**.

The selected bike is remembered for future reconnections.

## Add a heart rate monitor

This step is optional. The app reads any sensor with the standard Bluetooth Heart Rate Service (`0x180D`).

1. Put on the chest strap, or turn on heart rate sharing on the tracker. For a Fitbit Air, open Google Health, tap **Connections**, select the device, and tap **Share heart rate**.
2. Open the menu in FTMS Bike Bridge, tap **Heart rate monitor**, and select the sensor.

The app connects to the monitor only while the bike is connected or this setup is open. The heart rate appears in the live data, in Night Courier, and in the workout details. It is not written to Health Connect, because the tracker's own app usually does that already.

## Record workouts

### Set a session target

Before a workout starts, use **Session target** to select either **Duration** or **Distance**. Enter positive whole minutes or a kilometer value such as `12.5`, then tap **Set target**.

The target applies to the next workout only, including a workout started automatically by background monitoring. Once that workout starts, the pending target is cleared. Use **Clear** before starting if you no longer want it.

During the workout, the targeted duration or distance card fills from left to right while continuing to show the current value. At 100% it displays **Target reached** and remains full; recording continues until you finish the workout.

### Night Courier

A ride opens the game when recording starts. You deliver letters by bike: your speed moves the world, and your power brightens the lantern. Hold the phone sideways to fill the display, or upright to keep the live data below the game. Sideways, tap the picture to show the buttons.

- The pale ghost rides at the pace of your usual ride and stops where you usually stop. Glowing scenery starts behind that point.
- The ghost uses the median of your last ten rides of at least 30 seconds. It then goes 8% further or 5% faster, alternating with each ride. After four or more days without a ride it gets easier.
- A letter is delivered every 250 metres, and the landscape changes every kilometre. There are twelve, from the moonlit forest to the cloud islands, and then the route starts over. The journey continues from ride to ride and does not shrink when old workouts are deleted.

Use the speedometer button to switch to the live data, and the gamepad button to return. The app remembers your choice.

### Manual recording

1. Connect the bike and wait for **Ready**.
2. Tap **Start workout** and ride.
3. Tap **Stop and save** when finished.

The workout is saved locally before a background task exports it to Health Connect. Recording continues while the screen is off.

### Background monitoring

Enable **Background monitoring** to let the app reconnect to the remembered bike and begin recording automatically when bike measurements arrive. Monitoring runs through a foreground notification and resumes after the phone restarts.

While monitoring is enabled, the foreground service retries a direct connection to the remembered bike every ten seconds until it is ready. A workout is finalized and queued for Health Connect sync immediately if the bike disconnects, or after speed, cadence, power, and distance remain unchanged for 30 seconds. Timestamp and elapsed-time updates alone do not keep a workout active. Use **Finish now** to end an automatically started workout immediately.

## Workout history

Tap **History** to view completed workouts, newest first. The app loads history in batches of 20; use **Load more** to retrieve older entries.

Each entry shows its date, duration, distance, and Health Connect state:

- **Pending:** waiting to be exported.
- **Synced:** successfully written to Health Connect.
- **Failed:** export failed; open the workout to see the error and tap **Retry sync**.

Workout details include average and maximum speed, cadence, and power when the bike supplied those measurements.

If the workout had a target, its details also show the planned value and whether it was reached.

Workouts recorded by affected older releases may show that detailed metrics are unavailable. Those releases deleted their local sample rows while updating the workout, so the missing historical samples cannot be reconstructed. Workouts recorded after the fix retain their samples.

## Backup and storage retention

Android Auto Backup stores the workout database in the private backup area of the phone's Google account when Android backup and client-side encryption are available. The backup is not a visible Google Drive file. Android schedules backups and restores eligible data during app installation or device setup; the app cannot trigger an immediate backup or restore.

Tap **Storage** to configure how many cumulative training hours remain in local history. The default is 36 hours, which is approximately 20 MiB with one sample stored per second. Cleanup removes the oldest workouts only after they have synced to Health Connect. Active, unsynced, and the newest completed workout are protected, so storage can temporarily exceed the configured retention value.

The Storage screen shows the measured database size. A warning also appears on the main screen when the database exceeds the recommended 20 MiB target or protected workouts prevent cleanup. Android limits Auto Backup to 25 MB per app, so grant Health Connect permissions or reduce retention if the warning persists.

## Health Connect and Google Health

FTMS Bike Bridge stores workouts locally and exports completed records to Health Connect. Google Health can read the shared workouts from Health Connect, so the bridge does not need Google sign-in or a direct Google Health API connection.

To display the shared workouts in Google Health:

1. Open Google Health.
2. Open **Connections → Partner apps**.
3. Under **Settings**, tap **Manage Health Connect** and complete setup if requested.
4. Allow Google Health to read the relevant fitness and wellness data, including exercise and distance.
5. Grant historical and background access when prompted so older and newly recorded workouts can remain synchronized.

Google maintains the current instructions in [Health Connect with Google Health](https://support.google.com/googlehealth/answer/14506680). Google Health currently reads exercise sessions and distance from Health Connect, but its published read list does not include speed, cycling cadence, or power. Those detailed samples remain available in Health Connect and compatible reader apps even when Google Health does not display them.

Google Health shows the distance of a cycling workout only when the exercise session contains a lap with a length, so the bridge exports each ride with one lap covering the whole ride. The daily distance total is separate: if a watch or tracker also reports distance, Google Health can prefer that source and leave rides out. To see the distance from the bridge alone, open the **Distance** chart, choose **Show sources** from its menu, and select **FTMS Bike Bridge**.

## App updates

Signed release builds check for a newer stable GitHub release at most once every 24 hours when the app opens or resumes. Tap **Check updates** to check immediately.

When an update is available:

1. Tap **Update** to download the release APK and its published SHA-256 checksum over the current network connection.
2. Wait while the app verifies the checksum, Android package ID, and version.
3. Tap **Install** and follow Android's confirmation flow.

Android may first open the **Install unknown apps** setting so FTMS Bike Bridge can request the update. Installation is disabled while a workout is recording or being finalized. Choosing **Later** hides that release for 24 hours.

Debug builds do not check for or install releases. A version installed before the updater was introduced must be upgraded manually once; updater-enabled releases can handle later upgrades.

## Diagnostics and troubleshooting

Open **Diagnostics** to inspect the latest raw FTMS packet and discovered GATT characteristics. Use **Share diagnostic log** when reporting a bike compatibility problem.

- **Bike not found:** pedal to wake it, disconnect other bike apps, and scan again.
- **Bike connects but metrics remain empty:** inspect and share the diagnostic log; the firmware may use a non-standard FTMS packet layout.
- **Old workout has no detailed metrics:** samples lost by an affected older release cannot be recovered. New rides recorded after the fix should contain them.
- **Workout remains pending or failed:** open **Health permissions**, grant all requested write permissions, then retry from the workout details.
- **Workout is absent in Google Health:** confirm it exists in Health Connect, then open **Connections → Partner apps → Manage Health Connect** in Google Health and review synchronization and fitness permissions.
- **Update check fails:** verify internet access and retry with **Check updates**. Releases must contain both the expected APK and matching `.sha256` asset.
- **Android rejects an update:** install the APK signed by the same key as the existing app, or uninstall the old app first. Uninstalling removes local app data.

## Build from source

Development requires:

- Android Studio and JDK 25 (JDK 17 is the minimum supported runtime).
- Android SDK Platform 37.1 and Android SDK Build-Tools 37.0.0.

Clone the repository, open it in Android Studio, and allow Gradle sync to finish. Run the `app` configuration on an Android 14+ phone, or install a debug build from the command line:

```shell
./gradlew installDebug
```

The project compiles and targets API 37 and has a minimum SDK of API 34.

### Bazzite setup

Bazzite has an immutable Fedora base, so avoid layering development packages with `rpm-ostree`. Install the graphical IDE through Bazzite's preferred Flatpak path and the command-line JDK through Homebrew:

```shell
flatpak install flathub com.google.AndroidStudio
brew install openjdk@25
```

In Android Studio, open **Tools → SDK Manager** and install:

- Android SDK Platform 37.1 (shown as Android 17 / Cinnamon Bun Preview).
- Android SDK Build-Tools 37.0.0.
- Android SDK Platform-Tools.
- Android SDK Command-line Tools (latest).
- Android Emulator and an API 37 system image only if you want a virtual device.

For command-line builds, add the JDK and the SDK installed by Android Studio to Bash. Put these lines in `~/.bashrc`, then open a new terminal:

```shell
export JAVA_HOME="$(brew --prefix openjdk@25)"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
```

Confirm the setup from the repository root:

```shell
java -version
adb version
./gradlew --version
./gradlew assembleDebug
```

For a physical phone, enable Developer options and USB or wireless debugging. Wireless debugging avoids host USB-rule configuration. For an emulator, enable CPU virtualization in UEFI and verify KVM access with `test -r /dev/kvm && test -w /dev/kvm`.

## Verification and CI

Run the local quality checks with:

```shell
./gradlew spotlessCheck testDebugUnitTest lintDebug
```

Use `./gradlew spotlessApply` to apply Kotlin and repository formatting. Pull requests and pushes to `main` run the same checks in GitHub Actions.

Hardware acceptance should cover:

- A screen-off ride of at least 30 minutes.
- A forced Bluetooth disconnect and reconnect.
- Workout details containing the recorded metric summaries.
- One non-duplicated session in Health Connect and Google Health.
- A signed update from one release version to the next.

## Publishing signed releases

The release workflow runs for tags matching `vMAJOR.MINOR.PATCH`. It derives Android's version name and version code from the tag, runs the quality checks, builds a signed APK, and publishes the APK plus its SHA-256 checksum to GitHub Releases.

Create a protected GitHub Actions environment named `release` with these secrets:

- `ANDROID_RELEASE_KEYSTORE_BASE64`
- `ANDROID_RELEASE_STORE_PASSWORD`
- `ANDROID_RELEASE_KEY_ALIAS`
- `ANDROID_RELEASE_KEY_PASSWORD`

Create and back up the release key outside this repository:

```shell
keytool -genkeypair -v -keystore ftms-bridge-release.jks -alias ftms-bridge -keyalg RSA -keysize 4096 -validity 10000
base64 --wrap=0 ftms-bridge-release.jks | wl-copy
```

Store the Base64 value and matching credentials in the release environment. The clipboard command requires `wl-copy` from `wl-clipboard`; alternatively redirect the Base64 output to a temporary file outside the repository. Keep the original keystore and passwords in a secure backup: losing the key prevents future APKs from updating existing installations.

Human pull-request branches use the next semantic version without a `v` prefix, such as `0.2.0`. The version check requires that branch version to be greater than the latest release. After the pull request is merged into `main`, automation creates the matching `v0.2.0` tag and starts this release workflow. Dependabot pull requests are exempt and do not create releases.

## Protocol and license

The FTMS parser follows the Bluetooth Fitness Machine Service flag layout. The Windows/Unity project [frakw/BLE_FTMS_IndoorBike](https://github.com/frakw/BLE_FTMS_IndoorBike) is useful for comparing real-bike behavior, but none of its WinRT binaries or source are included here.

FTMS Bike Bridge is licensed under the [GNU General Public License v3.0](LICENSE).
