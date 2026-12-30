# Marigold Bank (demo)

An offline Android banking app built as a portfolio piece, in Kotlin and Jetpack Compose.
**Marigold is a fictional bank.** All data is invented, there is no API, and the app doesn't
request internet access.

| Login | Home | Transfer | Receipt | Statement |
|---|---|---|---|---|
| ![Login](docs/screens/login.png) | ![Home](docs/screens/home.png) | ![Transfer](docs/screens/transfer.png) | ![Receipt](docs/screens/receipt.png) | ![Statement](docs/screens/statement.png) |

**Demo PIN: 1234**, or choose **Explore** on the login screen to go straight in

## What works

- PIN login on a shuffled keypad, with a 30-second lock after three misses, or biometrics
- Quick balance before login: asks for the PIN, then hides again after 10 seconds
- Log out after two minutes in the background
- Accounts, statements, money in/out filters and a chart
- Transfers to a bank account, mobile number, saved payee or your own account
- Balance checks, ₹1,00,000 per-transfer and ₹2,00,000 daily limits
- Scheduled transfers, using the phone's clock and time zone. They run while the app is open,
  or the next time it opens
- Everything is saved on the phone. **More → Reset demo data** restores the starting state

Cards, investments, loans, bills and QR are placeholder screens.

## Design choices

- Sending money comes first on the home screen, ahead of offers.
- The raised centre button is Transfer, and its bar is solid, so it never covers content.
- The opening animation can be skipped with a tap, and doesn't play when animations are turned off.
- Balances start hidden, and hidden amounts don't reveal their length.
- A "Demo" strip stays on every screen, and receipts carry their own demo label. Please keep both.

## Code

- `data/`: banking rules as pure functions (`TransferRules`), storage, session. Money is whole paise.
- `ui/theme/`: every colour, type style and spacing step
- `ui/components/`, `ui/screens/`: Compose UI

## Build

Needs JDK 17+ and the Android SDK (platform 36).

    ./gradlew :app:testDebugUnitTest   # logic and UI flow tests; screenshots go to app/build/screens
    ./gradlew :app:assembleRelease     # app/build/outputs/apk/release/app-release.apk

The APK is signed with your machine's debug key. To install a build from another machine,
uninstall the old one first.

Font: [Inter](licenses/Inter-OFL.txt) (OFL). Icons: [Lucide](https://lucide.dev) (ISC).
