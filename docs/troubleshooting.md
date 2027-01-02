# Troubleshooting

| Problem | What to do |
| --- | --- |
| The app closes when you tap **Scan** | Versions up to 0.9.1 do this until Bluetooth access is allowed. Tap **Connect last bike** and allow it, or install the latest version. |
| The bike is not found | Pedal to wake it, close other bike apps and scan again. |
| The bike connects but shows no data | It may use an unusual data format. [Report it](#report-a-bike-problem) with the diagnostic log. |
| The heart rate monitor is not found | Turn on heart rate sharing on the tracker, wear it, and disconnect it from other apps and gym machines. |
| A ride stays on "Waiting to save" or "Save failed" | Open **Health permissions** in the menu, allow everything, then open the ride and tap **Retry save**. |
| **Share file** is missing on a ride | Its measurements were removed to save space. See [Storage and backup](usage.md#storage-and-backup). |
| A ride is missing in Google Health | Open the ride and tap **Verify Health Connect**. If that succeeds, check the [Google Health setup](google-health.md). |
| Google Health shows no cardio load for a ride | The ride needs its own heart rate. See [Get the cardio load](google-health.md#get-the-cardio-load). |
| Google Health shows no distance or too little | See [Distance is missing or too low](google-health.md#distance-is-missing-or-too-low). |
| An old ride has no detailed data | Some early versions deleted it. It cannot be restored. |
| The update check fails | Check the internet connection and tap **Check updates** again. |
| Android refuses an update | The installed app was signed with a different key, for example because it is a debug build. Uninstall it first. This deletes the history stored in the app. |

## Report a bike problem

1. Connect the bike and pedal for a few seconds.
2. Open the menu, tap **Diagnostics**, then **Share diagnostic log**.
3. Remove the Bluetooth address from the log. Issues are public.
4. Open a [bike compatibility report](https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge/issues/new?template=bike_compatibility.yml).
