# Privacy Policy

## Last updated: January 2, 2027

Stubenrad is an open-source Android application that records workout data from compatible indoor bikes and can save that data to Android Health Connect. This policy explains what data the app handles, where it goes, and how you can remove it.

## Summary

Stubenrad has no user accounts, advertising, analytics, data sales, or developer-operated data server. The app does not automatically send workout data, Bluetooth device information, or diagnostic logs to the project maintainer. Data is handled on your device, by services you choose to use, or by an app you explicitly select when sharing a workout file or diagnostics.

## Bluetooth and bike data

The app scans for nearby devices that advertise the Bluetooth Fitness Machine Service. During a scan it temporarily handles the device name, Bluetooth address, and signal strength reported by Android. When you choose a bike, its Bluetooth address is stored in the app's private preferences so the app can reconnect to it. Those preferences are not included in the app's cloud-backup rules.

While connected, the app handles FTMS measurements supplied by the bike. Depending on the bike, these can include timestamps, elapsed time, speed, cadence, power, distance, energy or calorie values, and heart rate. The app does not use Bluetooth scans to determine your location.

## Heart rate monitor

This feature is optional. If you set up a heart rate monitor, the app scans for devices that advertise the Bluetooth Heart Rate Service, and also lists paired Bluetooth Low Energy devices already connected to the phone. The name and address of the monitor you choose are stored in the app's private preferences until you remove it. The app receives your heart rate while the bike is connected or the setup is open, and stores it with the workout while one is being recorded. It does not write heart rate to Health Connect.

## Workout history

Recorded workouts are stored in an Android Room database in the app's private storage. A workout can contain an internal identifier, start and end times, target duration or distance, calculated distance and calories, Health Connect synchronization state or error text, average and maximum values, and timestamped samples for speed, cadence, power, distance, energy, and heart rate.

Android's application sandbox protects this local data from ordinary access by other apps. The local database is not separately encrypted by Stubenrad.

## Spoken updates

This feature is optional and off by default. If you turn it on, the app passes the text of each announcement (distance, time and average speed) to the text-to-speech engine selected on your phone. The app prefers a voice that works offline when one is installed. How the engine handles the text is up to its provider.

## Health Connect

With your permission, completed workouts are written to the on-device Health Connect store as stationary cycling exercise sessions. Available data can include exercise time, distance, speed, cycling cadence, power, total calories, and heart rate. Heart rate has its own permission; without it, workouts are saved without heart rate. The app also reads its own exercise-session and distance records from Health Connect when you ask it to verify a saved workout.

You can grant or revoke access in Android's Health Connect settings. Revoking access stops future access but does not automatically remove records already written to Health Connect. Delete the workout in the app's history, or the records in Health Connect, if you no longer want them there. Other apps can access these records only when you grant those apps the corresponding Health Connect permissions.

## Exported rides

When you tap **Share file** on a workout, the app writes a TCX file with its times and measurements, including heart rate, and gives it only to the app you select. The latest shared file stays in the app's private cache until the next one replaces it or Android clears the cache. **Save file** stores the file where you choose. From then on, the selected app or storage location is responsible for it.

## Android backup and device transfer

The workout database is eligible for Android cloud backup only when the device provides the required encryption capabilities. Android stores an eligible backup in the private backup area of your Google account and controls when backup and restoration occur. The workout database is also eligible for Android's device-to-device transfer. Stubenrad and its maintainer cannot inspect or initiate these operations.

The remembered bike address, heart rate monitor, monitoring preference, pending target, retention setting, and update preferences are not included by the app's backup rules.

## GitHub update requests

Signed release builds contact GitHub automatically each time the app starts and once every 24 hours while it stays open, and whenever you manually check for an update. The request asks for metadata about the latest release. If it is newer than the installed version, a second request loads the release notes of the versions in between. If you choose to update, Android downloads the selected APK and checksum from GitHub's download infrastructure.

Stubenrad does not attach workout data, bike information, or diagnostic logs to these requests. As with any internet connection, GitHub and its infrastructure receive normal network information such as your IP address and may process it under the [GitHub General Privacy Statement](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement).

## Diagnostic sharing

Connection diagnostics and the most recent raw FTMS packet are kept in memory for troubleshooting. They are not uploaded automatically. When you tap **Share diagnostic log**, the app opens Android's share chooser and sends the report only to the app or recipient you select.

A diagnostic report can contain timestamps, connection status and errors, the bike name, Bluetooth address, signal strength, discovered service characteristics, and raw FTMS packet data. Review the destination before sharing. After you share a report, the selected recipient handles it under that recipient's own privacy practices.

## Retention and deletion

Workouts stay in the app's history with their times, totals, averages and maximums until you delete them or remove the app's data. Deleting a workout in the app also deletes the records the app wrote for it to Health Connect, unless you choose to delete it only in the app. The configured retention deletes the timestamped samples of the oldest completed workouts after they have been saved to Health Connect. Active workouts, workouts not yet saved to Health Connect, and the newest completed workout keep their samples even when they exceed the configured limit. The Night Courier game separately keeps the total distance and number of completed rides.

You can remove the app's local data immediately by clearing its storage in Android settings or uninstalling it. Android may later restore an eligible cloud backup unless you also manage or remove that backup through your device or Google backup settings. Clearing or uninstalling the app does not delete records already stored in Health Connect; manage those records separately in Health Connect.

## Security

The app uses Android private storage, disallows cleartext network traffic, and uses HTTPS for GitHub requests. Downloaded updates are checked against the published SHA-256 checksum, package identity, version, and installed-app signing certificate before installation. No method of storage or transmission can be guaranteed to be completely secure.

## Changes to this policy

Material changes will be published in this repository and included in a later app release. The date at the top identifies the latest revision.

## Contact

For an ordinary privacy question, open a [GitHub issue](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/issues) without including personal or sensitive information. For a sensitive privacy or security report, use GitHub's [private vulnerability reporting form](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/security/advisories/new).
