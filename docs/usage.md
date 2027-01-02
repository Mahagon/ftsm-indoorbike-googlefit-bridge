# Using the app

## Connect a bike

1. Pedal to wake the bike, and close other apps that are connected to it, such
   as Zwift or Kinomap.
2. Tap **Scan** and select the bike. If the app is new on your phone, follow
   [Get started](get-started.md) instead.
3. Wait until the app shows **Ready**.

The app remembers the bike. Next time, tap **Connect last bike**.

## Add a heart rate monitor

The app can show and record your heart rate from a chest strap or a tracker that
shares it, such as the Fitbit Air. [Add a heart rate monitor](heart-rate.md)
explains the setup.

## Record a ride

Tap **Start workout** when the bike is ready, and **Stop and save** when you are
done. Recording continues with the screen off. Rides shorter than ten seconds
are discarded.

### Automatic recording

With **Background monitoring** turned on, the app looks for the bike every ten
seconds and starts recording when you pedal. A notification shows that it is
running, and it starts again after the phone restarts.

The ride is saved when the bike disconnects, or when speed, cadence, power and
distance have not changed for 30 seconds. Tap **Finish now** to end it sooner.

### Targets

Tap **Session target** to set a duration in whole minutes or a distance, for
example `12.5`. The matching tile then shows your progress.
Reaching the target does not stop the recording.

A target counts for the next ride only, including one that starts automatically.

## Spoken updates

A voice can tell you the distance, the time and your average speed at every full
kilometre or mile. Open the menu, tap **Spoken updates** and turn on **Speak
during the ride**. **Play example** lets you hear it first.

It also works with the screen off. Music gets quieter while the voice speaks,
and the voice stays silent during phone calls. The volume is the one for media.

After the phone restarts, open the app once. Until then, Android 17 does not let
the app turn the music down.

If the app says that there is no voice for your language, add one in Android's
text-to-speech settings.

## Kilometres or miles

The app follows the region set on your phone. To choose yourself, open the menu,
tap **Units** and select **Kilometers** or **Miles**. This changes only what you
see: rides are stored and exported the same way, so older rides switch too.

## Workout history

Tap **History** to see finished rides, newest first. Each one shows whether it
has reached Health Connect:

| Status | Meaning |
| --- | --- |
| Waiting to save | Not exported yet |
| Saved to Health Connect | Exported |
| Save failed | Open the ride to see the error, then tap **Retry save** |

Open a ride for its duration and distance, its averages and maximums, and whether
you reached the target. The upper chart shows power, speed or cadence, whichever
you select, and the lower one your heart rate. Tap or drag on a chart to see all
values at that moment. Tap the Health Connect line at the bottom to check what was
saved.

### Progress

Tap **Progress** at the top of the history for your totals of this week, month
and year, and bars for the last twelve weeks and months. Below them are your
personal bests: the longest distance and duration, and the highest average speed
and power. Averages count from five minutes of riding. Tap a record to open the
ride.

Rides you delete no longer count, and neither do rides that versions before
0.10.0 removed.

### Export a ride

Open the ride and tap the share icon at the top right. **Share file** sends it to
another app, and **Save file** keeps it on the phone. With large text, **Export**
is in the menu instead. You get a TCX file with the time, distance, speed,
cadence, power and heart rate of every second.

- Strava: sign in on the website and
  [upload the file](https://www.strava.com/upload/select). Mark the ride as an
  indoor ride there, because TCX files cannot say so.
- Garmin Connect: sign in on the website and
  [import the file](https://connect.garmin.com/modern/import-data).

If the charts of a ride were [removed to save space](#storage-and-backup), it can
no longer be exported.

### Delete a ride

Open the ride, choose **Delete workout** from the menu at the top right and
confirm. The app removes it from its history and from Health Connect. If Health
Connect refuses, nothing is deleted, and you can choose to delete the ride only
in the app.

Apps that have already read the ride from Health Connect, such as Google Health,
may keep their own copy. The Night Courier journey keeps its distance.

## Storage and backup

Your rides stay in the history with their totals, averages and maximums. The
measurements behind the charts need far more space, so the app keeps them for the
last 36 hours of riding time by default, about 20 MiB. You can change this under
**Storage** in the menu. The oldest ones are removed first, and only after the
ride has been saved to Health Connect. The newest ride always keeps its charts.

Versions before 0.10.0 removed old rides completely. Those cannot be restored.

Android can back up the history to your Google account if the phone supports
encrypted backups. Android decides when that happens, and restores the data when
you reinstall the app or set up a new phone. It limits the backup to 25 MB per
app, so the app warns you above 20 MiB.

## Updates

The app checks GitHub for a new release each time it starts, and once a day while
it stays open. **Check updates** in the menu checks right away. The update card
lists what is new in every version since yours, the newest first. The
[changelog](changelog.md) has all versions.

1. Tap **Update** to download the release.
2. The app verifies the checksum, package, version and signing certificate.
3. Tap **Install** and confirm in Android. The first time, Android asks you to
   allow installs from this app.

You cannot install an update during a ride. **Later** hides it for 24 hours.

Version 0.12.0 changed the name of the app from FTMS Bike Bridge to Stubenrad.
Your rides and settings stay as they are.
