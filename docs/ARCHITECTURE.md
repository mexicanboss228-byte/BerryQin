# QinBerry architecture

## Runtime modules

- `MainActivity` owns the current shell screen and routes physical-key commands.
- `KeyController` converts Android key codes into platform-independent QinBerry actions.
- `AppGridNavigator` moves the selection through the three-column launcher grid.
- `AppRepository` loads launcher activities and their icons.
- `HomeScreenView`, `PhoneScreenView`, and `ContactsScreenView` render independent shell screens.
- `ContactsRepository` reads contact names and phone numbers only after the user grants Contacts access.
- `LockOverlayService` keeps screen on/off monitoring alive in a foreground service.
- `LockScreenActivity` is launched on wake and uses Android's `showWhenLocked` / `turnScreenOn` support.
- `LockStateStore` persists the custom lock state and whether the lock service was enabled.

## Physical controls

| Key | QinBerry action |
|---|---|
| D-pad | Move through the app grid or contacts |
| Center / Enter | Open selected item |
| Call | Open phone screen / place call |
| Back | Delete a digit on phone screen; go back in contacts |
| 0–9 | Enter a phone number |
| * | Unlock QinBerry lock screen; enter star while dialing |
| # | Open contacts from the home screen; enter pound while dialing |

## Lock screen permission

The launcher checks the Android **Home** role and prompts the user to make QinBerry the default HOME handler when needed. MainActivity uses `singleTask` so HOME intents reuse one launcher instance.

The launcher asks the user to grant **Display over other apps** through Android's special-app-access screen. QinBerry uses this permission for the documented background-activity-launch exemption needed to bring its lock activity to the foreground after a screen wake. A foreground service registers for screen-off and screen-on events and posts an ongoing notification.

The custom lock activity uses `showWhenLocked` and `turnScreenOn`. Pressing `*` asks Android to dismiss the system keyguard through `KeyguardManager.requestDismissKeyguard`. If the device has a secure PIN, pattern, password, or biometric requirement, Android still requires that authentication; QinBerry does not bypass device security.

The service is restarted after reboot only when the user has previously enabled it and the overlay permission is still granted. Some manufacturers may impose extra background-service or battery restrictions.

## Automated checks

GitHub Actions runs `testDebugUnitTest` before `assembleDebug`. Unit tests cover key-code mapping, grid navigation (including the incomplete final row and selection boundaries), and BACK routing so the launcher root cannot finish and reveal the stock Home screen.
