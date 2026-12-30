# See your rides in Google Health

The app saves each ride to Health Connect, Android's store for health data.
Google Health reads it from there. You need to allow both steps once, and the app
never needs your Google password.

## 1. Let the app write to Health Connect

1. In FTMS Bike Bridge, open the menu at the top right and tap **Health
   permissions**.
2. Turn on **Allow all**, then tap **Allow**.

![Menu of the app with the entry Health permissions](images/screens/menu.png)
![Health Connect asks what the app may write, with Allow all turned on](images/screens/health-connect-allow.png)

Do this even if you only use background monitoring. Rides that start by
themselves cannot show you this question, so they would stay on **Waiting to
save** or show **Save failed**.

## 2. Connect Google Health to Health Connect

If you have never connected the two:

1. In Google Health, tap **Connections** at the top left, then **Partner apps**.
2. Under **Add connections**, tap **Sync your favorite health apps**, then **Set
   up**.
3. Read the information and tap **Accept**.
4. Choose the data to sync. Include at least exercise and distance, and total
   calories if your bike reports them. Tap **Continue**.
5. Android asks which data Google Health may read. Allow the same types.
6. Android then asks about past data and access in the background. Allow both.
   Background access lets rides arrive while Google Health is closed.
7. Tap **Done**.

If they are already connected, check the permissions instead: open **Connections
→ Partner apps → Manage Health Connect → Manage data and access**, select
**Health** and allow it to read exercise and distance.

Google changes these screens now and then. The current steps are in
[Health Connect with Google Health](https://support.google.com/googlehealth/answer/14506680).

## 3. Check that it works

1. Record a short ride of at least ten seconds and save it.
2. In FTMS Bike Bridge, tap **History** and open the ride. It should say **Saved
   to Health Connect**. **Verify Health Connect** compares the saved data with
   the ride.
3. In Google Health, open **Connections → Partner apps → Manage Health Connect**
   and tap the sync icon at the top right.
4. Look for the ride in Google Health. If you don't see it yet, close the app and
   open it again.

Later rides arrive without the sync icon, but they can take a while.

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
