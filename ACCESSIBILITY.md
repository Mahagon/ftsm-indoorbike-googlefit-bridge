# Accessibility

FTMS Bike Bridge should be usable by people who rely on assistive technology.
This page says what is in place and what has not been checked.

## What is in place

- **Screen readers:** each measurement is read as one sentence, with the unit
  written out: "Speed: 24.1 kilometers per hour". Buttons that show only an icon
  have a label, and changes of the bike's connection are announced.
- **Charts:** screen readers say how the value developed: at first, in the
  middle and at the end. The average and maximum are written next to the chart.
- **Spoken updates:** a voice can tell the distance, time and average speed at
  every kilometre or mile, also with the screen off. It is off by default.
- **Large text:** the screens follow the system font size up to 200%. With large
  text, the tiles move below each other and the screen scrolls.
- **Less motion:** if animations are turned off in Android's accessibility
  settings, Night Courier shows a still picture that changes every ten seconds.
  The numbers stay current.
- **More time:** the buttons in the sideways game stay visible longer if you set
  a longer time to take action in Android.
- The app supports light and dark mode, and shows the Health Connect status as
  text as well as by color.
- Automatic recording means a ride needs no tapping at all.
- The app is available in English and German.

Automated tests check the main screens at 200% text size and run Google's
Accessibility Test Framework on them.

## Known limitations

- Night Courier is a visual game. Screen readers get the distance and the gap to
  the ghost, but not the scenery. Its pixel text does not follow the system font
  size. The speedometer button switches to the live data as normal text.
- The app has not been tested with TalkBack or Switch Access, or by anyone who
  uses them every day. Reports are very welcome.

## Report a barrier

Open an [accessibility report](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/issues/new?template=accessibility.yml) and
describe what blocks you, along with the assistive technology and Android version
you use.
