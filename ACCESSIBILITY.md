# Accessibility

FTMS Bike Bridge should be usable by people who rely on assistive technology.
This page says what is in place and what has not been checked.

## What is in place

- The buttons that show only an icon have a text label for screen readers.
- Changes of the bike's connection state are announced by screen readers.
- The app's screens use Android's standard text styles, so they follow the
  system font size, and they support light and dark mode.
- Health Connect status is shown as text as well as by color.
- Automatic recording means a ride needs no tapping at all.
- The app is available in English and German.

## Known limitations

- Night Courier is a visual game. Screen readers get only a short description of
  it, and its pixel text does not follow the system font size. The live data view
  shows the ride as normal text; the speedometer button switches to it.
- The game has constant motion and no setting to reduce it. Use the live data
  view instead.
- The charts have no text version. The average and maximum are written next to
  them.
- The app has not been tested systematically with TalkBack, Switch Access or very
  large font sizes.

## Report a barrier

Open an [accessibility report](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/issues/new?template=accessibility.yml) and
describe what blocks you, along with the assistive technology and Android version
you use.
