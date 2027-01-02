<img src="docs/images/icon.png" width="96" height="96" align="right" alt="">

# Stubenrad

[![CodeQL](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/actions/workflows/codeql.yml/badge.svg?branch=main)](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/actions/workflows/codeql.yml)
[![Latest release](https://img.shields.io/github/v/release/Mahagon/ftsm-indoorbike-googlefit-bridge)](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/releases/latest)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)

An Android app that records rides from a Bluetooth indoor bike, turns them into
a pixel-art game, and saves them to Health Connect, where Google Health can read
them. Until version 0.11 it was called FTMS Bike Bridge.

The name joins the German words *Stube* (living room) and *Rad* (bike).

![Night Courier in motion: a cyclist passes a pale ghost rider in a moonlit forest, delivers a letter in a cherry garden, then rides past a volcano and floating islands](docs/images/night-courier.gif)

**[Website with guides](https://mahagon.github.io/ftsm-indoorbike-googlefit-bridge/)**

## What it does

- Records time, distance, speed, cadence and power from any bike that supports
  the FTMS standard.
- Shows your heart rate live from a chest strap or a tracker that shares it,
  such as the Fitbit Air.
- Starts recording by itself when you pedal and stops when you are done, even
  with the screen off.
- Turns every ride into [Night Courier](docs/night-courier.md), a race against
  your own usual ride through twelve landscapes.
- Can speak your distance, time and average speed at every kilometre or mile.
- Shows kilometres or miles, depending on your phone's region or your choice.
- Keeps your history on the phone. It has no account, no ads and no tracking;
  see the [privacy policy](PRIVACY.md).

| Live data | Game, held upright |
| --- | --- |
| <img src="docs/images/live-data.png" width="300" alt="Live data screen with charts for speed and heart rate and tiles for cadence, power, heart rate, duration and distance"> | <img src="docs/images/game-upright.png" width="300" alt="Night Courier in the upper half of the screen with the live data tiles below it"> |

## Get started

You need a phone with Android 14 or newer and an indoor bike that supports FTMS
(Fitness Machine Service). Many bikes that work with Zwift or Kinomap do.

1. Download the `.apk` file from the [latest release](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/releases/latest)
   and open it on your phone.
2. Close other bike apps and pedal to wake the bike.
3. Tap **Connect last bike**, allow access to nearby devices and notifications,
   and pick your bike from the list.
4. Tap **Start workout**, or turn on **Background monitoring** to have rides
   recorded automatically.

[Get started](docs/get-started.md) shows these steps with pictures. To see your
rides in Google Health, [connect it to Health Connect](docs/google-health.md).

## Documentation

| Guide | Contents |
| --- | --- |
| [Does my bike work?](docs/bikes.md) | Tested bikes and how to check yours |
| [Get started](docs/get-started.md) | Installing the app, connecting a bike and the first ride |
| [Heart rate monitor](docs/heart-rate.md) | Connecting a chest strap or a Fitbit Air |
| [Using the app](docs/usage.md) | Targets, spoken updates, automatic recording, history, storage and updates |
| [Night Courier](docs/night-courier.md) | How the game, the ghost and the landscapes work |
| [Google Health](docs/google-health.md) | Setup, and what Google Health does and does not show |
| [Troubleshooting](docs/troubleshooting.md) | Bike not found, missing data, failed updates |
| [Changelog](CHANGELOG.md) | What changed in each version |
| [Development](docs/development.md) | Building from source, tests and checks |
| [Releasing](docs/releasing.md) | Versions, signing and the release workflow |

## Contributing

Bug reports, ideas and pull requests are welcome, and so are reports about bikes
that work or don't. [CONTRIBUTING.md](CONTRIBUTING.md) explains how, and the
[code of conduct](CODE_OF_CONDUCT.md) applies. Please report security problems
privately, as described in [SECURITY.md](SECURITY.md).

## License

[GNU General Public License v3.0](LICENSE). The project
[frakw/BLE_FTMS_IndoorBike](https://github.com/frakw/BLE_FTMS_IndoorBike) was
useful for comparing how real bikes behave; none of its code is included here.
