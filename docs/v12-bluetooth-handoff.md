# Reviewed Bluetooth Settings handoff

A request such as “Open Bluetooth settings” offers a single review in the shared chat agent. Approving hands off to the Android Connected devices/Bluetooth page; it does not toggle anything, start pairing, inspect device lists, or request Bluetooth permissions. A denied review does not try to open it. The saved reply reports the Android launch request, not a verified settings change.

Reference: [AOSP Settings Android 15 release manifest](https://android.googlesource.com/platform/packages/apps/Settings/+/refs/tags/android-15.0.0_r1/AndroidManifest.xml) (Apache-2.0) and [Android SDK contract](https://developer.android.com/reference/android/provider/Settings#ACTION_BLUETOOTH_SETTINGS). The tag identifies the Connected devices handler for the documented action; no AOSP source, dependencies, or assets are copied. Reuses the app’s native action and existing foreground review.

Android 35 acceptance checks the actual device screen, the receipt, and the same radio setting before and after. It does not exercise a real phone or external Bluetooth hardware.
