# Install Gundil Planner in a car

Find your car type first. Then use the APK for that type.

| Car type | How to know | What to install |
|---|---|---|
| Android head unit (aftermarket, or a car screen that runs normal Android apps) | It has the normal Android settings, a file manager, or the Play Store app for phones. | **Phone APK** (`gundil-planner-phone-*.apk`) on the head unit. |
| Android Auto | You connect your phone by USB or wireless. The car screen shows "Android Auto". | **Phone APK** on your **phone**. Nothing on the car. |
| Android Automotive OS with Google built-in | The car has Google Maps, Google Assistant and Google Play built in, with no phone. | Not possible by APK. These cars install apps only from Google Play. |

## Why the automotive APK does not install

- The automotive APK needs Android Automotive OS. Normal Android head units do not have it, so Android refuses the APK.
- Cars with Google built-in block APK installs. They install apps only from Google Play.

## Install the phone APK on a head unit

1. Download `gundil-planner-phone-<version>.apk` from the GitHub releases page.
2. Copy it to a USB drive, or download it on the head unit.
3. Open it with the head unit's file manager.
4. Allow "Install unknown apps" (or "Unknown sources") when Android asks.
5. Open Gundil Planner. The wide layout shows the calendar and the day list side by side.

The phone APK needs Android 6.0 or later.

## Use Android Auto

1. Install the phone APK on your phone.
2. Sideloaded apps are hidden in Android Auto by default. To show them, open Android Auto settings on the phone. Tap "Version" 10 times to turn on developer mode.
3. In the menu (⋮), open "Developer settings". Turn on "Unknown sources".
4. Connect the phone to the car. Gundil Planner shows in the app list.
