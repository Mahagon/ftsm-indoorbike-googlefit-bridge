# See your rides in Google Health

The app saves each ride to Health Connect, Android's store for health data.
Google Health reads it from there. You need to allow both steps once, and the app
never needs your Google password.

## 1. Let the app write to Health Connect

1. In Stubenrad, open the menu at the top right and tap **Health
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
4. Choose the data to sync. Include at least exercise and distance, heart rate if
   you use a monitor, and total calories if your bike reports them. Tap
   **Continue**.
5. Android asks which data Google Health may read. Allow the same types.
6. Android then asks about past data and access in the background. Allow both.
   Background access lets rides arrive while Google Health is closed.
7. Tap **Done**.

If they are already connected, check the permissions instead: open **Connections
→ Partner apps → Manage Health Connect → Manage data and access**, select
**Health** and allow it to read exercise, distance and heart rate.

Google changes these screens now and then. The current steps are in
[Health Connect with Google Health](https://support.google.com/googlehealth/answer/14506680).

## 3. Check that it works

1. Record a short ride of at least ten seconds and save it.
2. In Stubenrad, tap **History** and open the ride. It should say **Saved
   to Health Connect**. Tap that line, then **Verify Health Connect** to compare
   the saved data with the ride.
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
| Speed, cadence, power | Yes | Only an average speed |
| Heart rate, if a monitor or the bike sends it | Yes | Average, maximum, zones and cardio load |

## Get the cardio load

Google Health shows a cardio load on a ride only if the ride brings its own heart
rate. The heart rate your tracker records at the same time is not enough.

1. Set up a [heart rate monitor](heart-rate.md). A Fitbit Air works too.
2. In Stubenrad, open the menu, tap **Health permissions** and allow heart rate.
   If you used the app before it could save heart rate, you have to do this once.

Rides that are still in the app with their heart rate are then saved again and get
their cardio load as well. If you don't allow heart rate, rides are saved without
it.

A ride of one or two minutes may show a cardio load of 0 or 1. In the weekly cardio
load, rides with heart rate count as recorded workouts.

## Distance is missing or too low

Google Health has two separate distances:

- On a single ride, it shows the distance only if the ride contains a lap with a
  length. The app has added one since version 0.4.1. Rides that were still in the
  app's history got it with that update; rides already removed did not.
- The daily total leaves rides out while you wear a tracker. Google Health then
  uses only the tracker's distance, even if it is zero, and the app cannot change
  that. A new ride may be counted at first and drop out again once the tracker has
  synced. To see the bike alone, open the **Distance** chart, choose **Show
  sources** from its menu and select **Stubenrad**. The distance of your workouts
  is under **Fitness → All activities → Distance**.

If a ride is missing altogether, see [Troubleshooting](troubleshooting.md).
Developers can compare the data at each step with the
[validation procedure](google-health-validation.md).
