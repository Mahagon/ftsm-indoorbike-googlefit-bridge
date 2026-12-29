# Using the app

## Connect a bike

1. Pedal to wake the bike, and close other apps that are connected to it, such
   as Zwift or Kinomap.
2. Tap **Scan** and select the bike.
3. Wait until the app shows **Ready**.

The app remembers the bike. Next time, tap **Connect last bike**.

## Add a heart rate monitor

This is optional. The app reads any sensor with the standard Bluetooth Heart
Rate Service (`0x180D`).

1. Put on the chest strap, or turn on heart rate sharing on the tracker. For a
   Fitbit Air, open Google Health, tap **Connections**, select the device and
   tap **Share heart rate**.
2. In the app, open the menu, tap **Heart rate monitor** and select the sensor.

The app connects to the sensor only while the bike is connected or this screen
is open. That saves the tracker's battery and leaves it free for other devices.

Your heart rate appears in the live data, in Night Courier and in the workout
details. It is not written to Health Connect, because the tracker's own app
usually does that already.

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

Open a ride for its averages, maximums and charts, and for whether you reached
the target.

## Storage and backup

The app keeps the last 36 hours of riding time by default, about 20 MiB. You can
change this under **Storage** in the menu. The oldest rides are removed first,
and only after they have been saved to Health Connect. The newest ride is always
kept.

Android can back up the history to your Google account if the phone supports
encrypted backups. Android decides when that happens, and restores the data when
you reinstall the app or set up a new phone. It limits the backup to 25 MB per
app, so the app warns you above 20 MiB.

## Updates

The app checks GitHub for a new release at most once a day. **Check updates** in
the menu checks right away.

1. Tap **Update** to download the release.
2. The app verifies the checksum, package, version and signing certificate.
3. Tap **Install** and confirm in Android. The first time, Android asks you to
   allow installs from this app.

You cannot install an update during a ride. **Later** hides it for 24 hours.
