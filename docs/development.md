# Development

## Requirements

- JDK 17 or newer. CI uses 17.
- Android SDK Platform 37.1 and Build-Tools 37.0.0.
- Android Studio, or the command line alone.

The app supports Android 14 (API 34) and newer and targets API 37.

## Build and install

```shell
./gradlew assembleDebug
./gradlew installDebug
```

A debug build does not check for updates. It is signed with a different key than
the releases, so it cannot be installed over one.

## Checks

```shell
./gradlew spotlessApply
./gradlew spotlessCheck testDebugUnitTest lintDebug
```

The first command fixes the formatting; the second runs the same checks as CI.
CI also runs the UI tests on an API 37 emulator. To run them yourself, connect an
emulator:

```shell
./gradlew connectedDebugAndroidTest
```

Use an emulator rather than your own phone: this command uninstalls the app
afterwards, including its history.

Changes to the workflows in `.github` have their own tests:

```shell
python -m unittest discover -s .github/scripts -p "*_test.py"
```

### On a real bike

An emulator cannot replace a ride. Before a release that touches Bluetooth,
recording or Health Connect, check:

- a ride of at least 30 minutes with the screen off
- a dropped and restored Bluetooth connection
- the averages and charts in the workout details
- that the ride appears exactly once in Health Connect and Google Health
- an update from the previous release

## Code overview

Everything is in `app/src/main/java/dev/frakw/ftmsbridge`.

| Package | Contents |
| --- | --- |
| `ftms` | Bluetooth connection to the bike and the FTMS packet parser |
| `heartrate` | Heart rate sensor and its setup screen |
| `recording` | Recorder and the foreground service |
| `data` | Room database and its migrations |
| `health` | Export to Health Connect |
| `game` | Night Courier |
| `history`, `metrics`, `retention`, `update` | Workout history, statistics, storage limit and app updates |

`BridgeController` connects these parts and holds the state the screens show.

### Add a landscape

Implement the `Landscape` interface in `game/landscape`, append the object to
`LANDSCAPES` in `Landscape.kt`, and add its name to both `strings.xml` files.
`CourierRendererTest` then draws it to `app/build/reports/night-courier`, so you
can look at it without a phone.

### Add a game character

Append an entry to `Rider` in `Rider.kt` with its colours and a head drawn in
letters, and add its name to both `strings.xml` files. `RiderTest` checks that it
fits into the picture of the selection. Update `docs/images/riders.png` as well.

## Website

The [website](https://mahagon.github.io/ftsm-indoorbike-googlefit-bridge/) is
built from this `docs` folder with [Zensical](https://zensical.org/). Merging a
change to `main` publishes it. To see it while you write:

```shell
python -m venv ~/.venvs/ftms-docs
~/.venvs/ftms-docs/bin/pip install --require-hashes -r .github/docs/requirements.txt
~/.venvs/ftms-docs/bin/zensical serve
```

The pages are also read on GitHub, so use plain Markdown. A new page needs an
entry under `nav` in `zensical.toml`. CI checks all internal links:

```shell
~/.venvs/ftms-docs/bin/zensical build --clean --strict
python .github/scripts/check_site.py site
```

## Setup on Bazzite

Bazzite has an immutable base system, so install the tools without `rpm-ostree`:

```shell
flatpak install flathub com.google.AndroidStudio
brew install openjdk@25
```

In Android Studio, open **Tools → SDK Manager** and install the platform and
build tools listed above, plus the platform tools and command-line tools. Then
add this to `~/.bashrc` and open a new terminal:

```shell
export JAVA_HOME="$(brew --prefix openjdk@25)"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
```

For a phone, wireless debugging avoids having to set up USB rules. An emulator
needs CPU virtualization turned on in the UEFI and access to `/dev/kvm`.
