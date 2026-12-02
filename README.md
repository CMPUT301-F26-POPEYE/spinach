# Spinach

An Android app for booking campsites by lottery, built for CMPUT 301 (Fall 2026).

Campsite owners list their campsites and run lotteries for a booking period. Entrants join a lottery's waiting list, and when registration closes, winners are drawn at random and can reserve their dates. Admins moderate campsites, profiles, images, reviews and messages.

## Features

**Entrants**
- Search and filter campsites, view their details, or open one by scanning its QR code
- Join or leave a lottery's waiting list
- See lottery results, then reserve dates or decline
- View, cancel and download (CSV) reservations
- Rate and review campsites
- Read notifications and message campsite owners
- Edit their profile and photo, turn notifications off, or delete their account

**Owners**
- Register and edit campsites, with rules, photos and a QR code
- Create lotteries, including shared lotteries with other owners
- See waiting lists, booked dates and reservations, and reject reservations
- Notify a lottery's waiting list and message entrants

**Admins**
- Browse and remove campsites, profiles and images
- Remove ratings and reviews that break the app's policy
- Review logs of all notifications and messages

One account can hold several roles and switch between them.

## Tech stack

- Kotlin and Jetpack Compose (Material 3), min SDK 24, target SDK 37
- Firebase Authentication (username and password)
- Cloud Firestore for all data, protected by `firestore.rules`
- Google code scanner (Play services) for QR codes
- JUnit for unit tests, and the Firebase emulator for security rules tests
- 
There is no separate server. The app talks to Firebase directly, and the security rules decide who can read or change each document.

## Getting started

1. Install [Android Studio](https://developer.android.com/studio) with the Android SDK.
2. Clone the repo and open the `Spinach` folder in Android Studio.
3. Let Gradle sync, then run the `app` configuration on an emulator or device.

The Firebase config (`Spinach/app/google-services.json`) is already in the repo. In the Firebase console, **Email/Password** sign-in must be turned on under **Authentication → Sign-in method**.

### Making someone an admin

Admins can't be created from the app. In the Firebase console, open **Firestore**, and in the `admins` collection add a document whose ID is the user's ID (their document ID in `users`). Any field will do, such as `name`. They become an admin the next time they log in.

## Testing

Unit tests, from the `Spinach` folder:

```bash
./gradlew testDebugUnitTest
```

Device tests (`app/src/androidTest`) run on an emulator from Android Studio. `AccountFirebaseTest` uses the real Firebase project: it creates and deletes throwaway accounts, and logs out whoever is logged in on that device.

Security rules tests need Node.js and Java. From the `firestore-tests` folder:

```bash
npm install
```

```bash
npm test
```

GitHub Actions runs the unit tests and the rules tests on every pull request to `main`.

## Project structure

```
Spinach/app/src/main/java/com/example/spinach/
├── ui/              Compose screens (OwnerApp, EntrantApp, AdminApp, login, profile...)
├── *Repository.kt   All Firebase calls
├── *Rules.kt        Plain Kotlin rules with no Firebase, covered by unit tests
└── User.kt, Campsite.kt, Lottery.kt, Reservation.kt...   Data models
firestore.rules      Firestore security rules
firestore-tests/     Rules tests that run in the Firebase emulator
user-stories.txt     The user stories this app implements
```

### Firestore collections

| Collection | Holds |
|---|---|
| `users` | Profiles, roles and settings, keyed by the account's user ID |
| `campsites` | Campsites, with a `reviews` subcollection |
| `campsiteRules` | Each campsite's rules |
| `lotteries` | Periods, waiting lists, winners and losers |
| `reservations` | Reserved dates and status |
| `notifications` | Owner notifications to entrants |
| `messages` | Messages between owners and entrants |
| `admins` | Who is an admin |

## Notes

- Lotteries are drawn by the app itself: the first time anyone opens it after a lottery's registration ends.
- Notifications appear inside the app. There are no phone push notifications.

## Team

anaszees-cmd, nou360, MTN2006, meltingiceualberta, shaikhab-dev, aarishnaiyer
