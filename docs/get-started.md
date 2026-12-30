# Get started

This guide takes you from the download to your first recorded ride.

## What you need

- A phone with Android 14 or newer.
- An indoor bike that supports FTMS, the Bluetooth standard for fitness
  machines. Many bikes that work with Zwift or Kinomap do.
  [Does my bike work?](bikes.md) shows how to check.

The app is not on Google Play. You download it from GitHub, and it then tells you
about new versions itself.

## 1. Install the app

1. On your phone, open the
   [latest release](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/releases/latest)
   and download the file that ends in `.apk`.
2. Open the download. The first time, Android asks you to allow installs from
   your browser. Allow it and go back.
3. Tap **Install**, then open FTMS Bike Bridge.

## 2. Connect your bike

1. Close other apps that use the bike, such as Zwift or Kinomap. A bike usually
   accepts only one connection.
2. Pedal for a moment to wake the bike.
3. Tap **Connect last bike**. Android asks for access to nearby devices and for
   permission to send notifications. Allow both.
4. The app knows no bike yet, so it starts scanning. Tap your bike when it
   appears under **Nearby FTMS bikes**.
5. Wait until the app shows **Ready**.

![Start screen with the buttons Connect last bike and Scan](images/screens/start-screen.png)
![Android asks whether the app may find and connect to nearby devices](images/screens/permission-nearby.png)

The app remembers the bike, so next time **Connect last bike** connects right
away. To pick another one, tap **Scan**.

## 3. Ride

Tap **Start workout** and pedal. The first time, Android asks what the app may
save to Health Connect. Tap **Allow all**, then **Allow**.

The ride opens in [Night Courier](night-courier.md). If you prefer plain numbers,
tap the speedometer button. When you are done, tap **Stop and save**.

## 4. Let rides record themselves

Turn on **Background monitoring** on the start screen. The app then looks for the
bike, starts recording when you pedal and saves the ride when you stop. Your
phone can stay in your pocket.

## What next

- [See your rides in Google Health](google-health.md)
- [Add a heart rate monitor](heart-rate.md)
- [Learn the other features](usage.md), such as targets and spoken updates
- [Fix a problem](troubleshooting.md), for example if the bike is not found
