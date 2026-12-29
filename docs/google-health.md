# Google Health

The app saves each ride to Health Connect, Android's store for health data.
Google Health reads it from there, so the app needs no Google sign-in.

## Set it up

1. In FTMS Bike Bridge, open the menu, tap **Health permissions** and allow
   everything.
2. In Google Health, open **Connections → Partner apps**.
3. Under **Settings**, tap **Manage Health Connect**. If it is not set up yet,
   tap **Set up** first.
4. Allow Google Health to read at least exercise and distance. Allow access to
   past data and in the background if it asks.

Google describes the current steps in
[Health Connect with Google Health](https://support.google.com/googlehealth/answer/14506680).

New rides can take a while to appear. To speed that up, tap the sync icon at the
top right of the **Manage Health Connect** screen.

## What appears where

| Data | Health Connect | Google Health |
| --- | --- | --- |
| Ride with duration | Yes | Yes |
| Distance | Yes | Yes |
| Calories, if the bike sends them | Yes | Can be read |
| Speed, cadence, power | Yes | Not read from Health Connect |
| Heart rate | Not written by this app | From your tracker |

## Distance is missing or too low

Google Health has two separate distances:

- On a single ride, it shows the distance only if the ride contains a lap with a
  length. The app has added one since version 0.4.1. Older rides that are still
  in the app's history get it after the update; rides already removed from the
  history do not.
- The daily total can leave rides out. If a tracker also reports distance,
  Google Health may use only the tracker's. To see the bike alone, open the
  **Distance** chart, choose **Show sources** from its menu and select **FTMS
  Bike Bridge**.

If a ride is missing altogether, see [Troubleshooting](troubleshooting.md).
Developers can compare the data at each step with the
[validation procedure](google-health-validation.md).
