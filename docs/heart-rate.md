# Add a heart rate monitor

This is optional. The app reads any sensor with the standard Bluetooth Heart
Rate Service (`0x180D`), such as a chest strap or a Fitbit Air.

Some bikes measure your heart rate themselves, usually through the grips, and
send it along. The app then shows it without any setup. If you also add a
monitor, the app uses the monitor and falls back to the bike when it is silent.

## 1. Turn on the sensor

For a chest strap, put it on. Most straps only switch on while you wear them.

For a Fitbit Air:

1. Open Google Health and tap **Connections**.
2. Select the device.
3. Tap **Share heart rate**.

## 2. Select it in the app

1. In Stubenrad, open the menu and tap **Heart rate monitor**.
2. Select the sensor. If it is not listed, wear it and disconnect it from other
   apps and gym machines.

The app connects to the sensor only while the bike is connected or this screen
is open. That saves the tracker's battery and leaves it free for other devices.

## Where you see it

Your heart rate appears in the live data, in Night Courier and in the workout
details.

The app also saves it to Health Connect together with the ride, if you allow it.
Google Health needs it there to [calculate the cardio load](google-health.md#get-the-cardio-load)
of the ride. This also goes for the heart rate from a bike.
