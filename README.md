<p align="center"><img src="docs/img/banner.jpg" alt="Isola, the Android Home with a pill that comes alive"></p>

<p align="center">
  <b>An Android Home that is nice to look at and easy to use.</b><br>
  Android 10 or later · No ads · No account · Your data stays on your phone
</p>

<p align="center"><img src="docs/img/pillola.gif" width="560" alt="A message arrives: the pill opens its eyes, shows two hearts and opens with a tap"></p>

A message arrives and the space around the camera wakes up: two eyes, a heart if you deserve it, and with one tap you read it all.

**[Website](https://narvacorp.org/isola/)** · **[The story behind it](https://narvacorp.org/narvalog/isola/)** · **[Download the beta](https://github.com/narvacorp/isola/releases)**

<sub>[Leggi in italiano](README.it.md)</sub>

## What it does

- **The pill** shows messages, calls, music and timers while you are on the Home screen. One tap opens it. Its two eyes react to what happens: they fill up while a file downloads, follow along when you move an icon, and make room for cover and time when you play music. It adapts to punch holes, notches and full screens, and you can move and resize it.
- **The Home fills itself** with the apps you use most. If you prefer, you choose: icons, folders, dock and pages.
- **Widgets** from Isola and from other apps on the same page, in the order you want.
- **Search** finds apps, opens settings ("wifi"), starts timers ("timer 10") and does sums.
- **Quick controls**: flashlight, silent, timer, notes, focus, breathing.
- **Works with [AutoDusk](https://github.com/narvacorp/autodusk)**, our app for people who fall asleep in front of a video: its countdown and its alarm show in the pill, with nothing to set up.
- **Light**: when the Home is still, it draws nothing and computes nothing.

## A look

<p align="center">
  <img src="docs/img/home.jpg" width="200" alt="The Home with weather, clock and apps">
  <img src="docs/img/messaggio.jpg" width="200" alt="A message open in the pill">
  <img src="docs/img/comandi.jpg" width="200" alt="Quick controls">
  <img src="docs/img/guida.jpg" width="200" alt="The setup guide">
</p>

<p align="center"><sub>Pictures from a test phone set to Italian, with made-up data.</sub></p>

## The four gestures

| Gesture | What happens |
|---|---|
| Swipe up | All apps and search |
| Swipe down | Notifications |
| Hold an empty spot | Change widgets, wallpaper and options |
| Double tap an empty spot | Quick controls |

## Install

You need a phone or tablet with Android 10 or later.

1. Download the `.apk` file from [Releases](https://github.com/narvacorp/isola/releases).
2. Open it on your phone and, if Android asks, allow installs from that app.
3. Open Isola and follow the guide.

This is a **beta**, signed with a test key. When the final key arrives you will have to uninstall it and install it again, so save your layout first from the options. If you prefer, you can [build it from source](#for-developers).

**To go back to your previous Home:** change the default launcher from Isola's options, or just uninstall Isola like any other app.

**If Android says "restricted setting":** open Settings > Apps > Isola, tap the three dots at the top and choose "Allow restricted settings". This happens with apps not installed from a store.

## What it asks for, and why

None of these permissions is required.

| Permission | What it is for | If you say no |
|---|---|---|
| Default Home app | The Home button opens Isola | You open it like a normal app |
| Notification access | Messages, calls and music in the pill, badges on icons | The pill shows battery and controls |
| Usage access | Put the apps you use most on the Home | You choose them |
| City | Weather | The card stays empty |

Isola does not ask for location, contacts, camera, microphone or file access.

## Your data

- Notifications, usage habits and layout **stay on the phone**. There are no accounts, ads or analytics.
- Isola goes online only for weather (Open-Meteo receives the city you search for) and news (Google News receives the topic or the search).
- One-time codes and amounts are hidden in the pill. Detection is automatic and can be wrong: it is not a guarantee.

## Known limits

- The pill is visible only on the Home screen, not over other apps.
- Google's Discover feed cannot be embedded in a third-party Home. In its place there are Google News and a gesture that opens the Google app.
- Widgets from other apps are not part of the saved configuration: on a new phone you have to add them again.
- Thoroughly tested on a Motorola edge 60 with Android 17. Android 15 and various kinds of punch holes and notches were tested on an emulator only.
- Isola speaks 26 European languages and follows your phone's. The original texts are in Italian. The others were translated with AI and have not been reviewed by native speakers yet: corrections are welcome.
- Typed commands in search ("timer 10") and the detection of codes and amounts work in Italian and English.
- News comes from the Google News edition for your language. Where there is none (Croatian, Danish, Estonian, Finnish, Irish, Maltese) it is in English.

## For developers

Kotlin and Jetpack Compose. The easiest way is to open the folder in Android Studio. From the command line you need JDK 17 or later and the Android SDK, pointed to by `ANDROID_HOME`.

```sh
# Once: the test signing key, which is not in the repository
keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias androiddebugkey -keyalg RSA -validity 10000 -dname "CN=Android Debug"

sh gradlew :app:assemblePersonal        # optimized build for everyday use
sh gradlew :app:testDebugUnitTest       # automated checks
```

The app ends up in `app/build/outputs/apk/personal/`. Texts are in `app/src/main/res/values*/strings.xml`.

Working notes are in Italian: [decisions](docs/decisioni.md), [backlog](docs/BACKLOG.md), [logbook](docs/LOGBOOK.md), [failure analysis](docs/FMECA.md).

## License

Isola is free software under [GPL-3.0](LICENSE): you can use, study and change it; if you redistribute it, the code must stay open. No warranty.

The Inter, Space Grotesk and JetBrains Mono fonts belong to their authors and follow the SIL Open Font License.

Isola is an independent project, not affiliated with Google, Apple or Motorola.
