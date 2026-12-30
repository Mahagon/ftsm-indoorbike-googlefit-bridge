---
description: Which indoor bikes work with FTMS Bike Bridge, and how to check yours.
---

# Does my bike work?

The app works with indoor bikes that send their data over Bluetooth with FTMS,
short for Fitness Machine Service. It is an open standard, so the brand does not
matter.

## Bikes people have tried

| Bike | Works | Notes |
| --- | --- | --- |
| JC303 | Yes | The app is developed with this bike |

The list is short because it only has bikes that somebody has really used with
the app. A bike that is missing here may work just as well.

[Report your bike](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/issues/new?template=bike_compatibility.yml),
whether it works or not. You need a free GitHub account. The report is public, so
leave out Bluetooth addresses.

## Check your bike

The quickest test is the app itself: it is free, and its scan lists only devices
that offer FTMS. [Get started](get-started.md) shows how.

Before you buy a bike, look for "FTMS" or "Bluetooth FTMS" in its description or
manual. Support for Zwift or Kinomap is a good sign, but no proof, because these
apps also know other connections.

To be certain, use a Bluetooth scanner such as nRF Connect next to the bike:

1. Pedal to wake the bike and close other bike apps.
2. Scan and connect to the bike.
3. Look for the service **Fitness Machine**, `0x1826`, and in it **Indoor Bike
   Data**, `0x2AD2`. The app needs both.

## What does not work

- Bikes without Bluetooth, and bikes that only talk to the manufacturer's own app.
- Separate speed, cadence or power sensors.
- Treadmills, rowers and cross trainers. They can use FTMS too, but send
  different data.

## What you will see

The bike decides what it sends. Speed is almost always there. Without cadence,
power or calories, these values stay empty, and the rest works as usual. If the
bike sends no distance, the app calculates it from the speed. If it sends your
heart rate, the app shows that too, although nobody has confirmed this with a
real bike yet.

If your bike should work but doesn't, see
[Troubleshooting](troubleshooting.md).
