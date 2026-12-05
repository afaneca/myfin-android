[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
![GitHub release (latest by date including pre-releases)](https://img.shields.io/github/v/release/afaneca/myfin-android?include_prereleases)
[<img style="height: 20px;" src="https://img.shields.io/endpoint?url=https://apt.izzysoft.de/fdroid/api/v1/shield/com.afaneca.myfin">](https://apt.izzysoft.de/fdroid/index/apk/com.afaneca.myfin/)
[<img style="height: 20px;" src="https://img.shields.io/badge/Google_Play-414141?style=for-the-badge&logo=google-play&logoColor=white">](https://play.google.com/store/apps/details?id=com.afaneca.myfin)


# Android App for [MyFin - Personal Finances Manager platform](https://github.com/aFaneca/myfin)
- [About MyFin](#about-myfin)
  - [Features](#features)
  - [Roadmap](#roadmap)
  - [App Architecture](#app-architecture)
- [Getting Started](#getting-started)
- [Contributing](#contributing)
- [CI and Android releases](docs/ANDROID_RELEASES.md)

![MyFin Budget logo, tagline, and dark-mode finance charts](img/featureGraphic.png)

<p align="center">
  <img src="img/01-overview-dark.png" width="23%" alt="MyFin dashboard in dark mode">
  <img src="img/02-transactions-dark.png" width="23%" alt="Transactions in dark mode">
  <img src="img/03-budget-detail-dark.png" width="23%" alt="Monthly budget details in dark mode">
  <img src="img/04-stats-dark.png" width="23%" alt="Financial overview and projected balance in dark mode">
</p>

<p align="center">
  <img src="img/05-accounts-dark.png" width="23%" alt="Account balances in dark mode">
  <img src="img/06-add-transaction-dark.png" width="23%" alt="Add transaction form in dark mode">
  <img src="img/07-budgets-light.png" width="23%" alt="Monthly budgets in light mode">
  <img src="img/08-categories-light.png" width="23%" alt="Spending categories in light mode">
</p>

<p align="center">
  <img src="img/7-inch-budget-detail-dark.png" width="35%" alt="Budget details on a 7-inch tablet in dark mode">
  <img src="img/10-inch-stats-dark.png" width="35%" alt="Financial and spending charts on a 10-inch tablet in dark mode">
</p>

# About MyFin
MyFin originated as my own passion project in 2020. At that point, I'd already tried a bunch of other FPM's, but all of them lacked in atleast one of the following points:
- They were not user-friendly
- Their features lacked a full-fledged budgeting tool
- I was never in control of my own data

MyFin is my <u>attempt</u> to solve all of these issues. It has helped me manage my finances for a while now and I hope it can be useful for you as well.

## Features
Here are the main features of MyFin:
- **Authentication** - Full-fledged authentication system integrated with the MyFin API, with support for fingerprint auth
- **Transactions** - You can see and filter through all your transactions
- **Accounts** - You can track all of your accounts, including their transactions and balances
- **Budgets** - Taking a Boonzi-style approach to budgeting, our budget tool allows you to budget for your present and future, month by month
- **Stats** - this one's for the data nerds. Here you have an overview of your patrimony's evolution across each month and get a forecast of your financial future for the years to come 


## Roadmap
Here's some of the features currently in development or planned for the near future:
- **Goals** - Record and keep track of your goals to keep yourself motivated at all times
- **Better Account Management** - allowing the user to change its data (email, profile photo...)
- **Better Stats** - add more complex & interesting stats
- **Investing** - add a module specific to keeping track of your investments
- & much more...

## App Architecture
- 100% in Kotlin
- Standard [MVVM](https://developer.android.com/jetpack/guide) arch
- Dependency Injection w/ [Dagger-Hilt](https://dagger.dev/hilt/)
- Retrofit for HTTP communication with [MyFin API](https://github.com/aFaneca/myfin)
- [Room DB](https://developer.android.com/training/data-storage/room) (encrypted with [SQLCypher](https://github.com/sqlcipher/sqlcipher)) & [EncryptedSharedPreferences](https://developer.android.com/reference/androidx/security/crypto/EncryptedSharedPreferences) for local data persistence
- [Jetpack](https://developer.android.com/jetpack)-focused (including [Jetpack Navigation](https://developer.android.com/guide/navigation) for navigation flows)

# Getting Started
This mobile app is already available on [**Play Store**](https://play.google.com/store/apps/details?id=com.afaneca.myfin) for closed testing and will be available shortly for the general public.
For a demo, you can use the following auth data:
- Username: demo
- Password: demo

## Self-hosted HTTPS with a private CA

MyFin trusts Android's system CAs and CA certificates you install in Android's user certificate store, including in production builds. This trust applies to the app's HTTPS connections, including instance setup and login.

1. Obtain your private CA's public certificate from your server administrator through a trusted channel. Import the CA certificate, not a private key or a client identity certificate.
2. In Android Settings, search for **Install a certificate**, then choose **CA certificate** and select the file. The exact menu varies by device; it is usually under Security, Encryption & credentials. Android may require a screen lock and display a warning about the additional CA.
3. Reopen MyFin and enter your server's HTTPS address. Its certificate must be valid for that hostname (or IP address), within its validity dates, and served with the required intermediate certificates.

All user-installed CAs are trusted by MyFin, so install only CAs you trust. Remove a CA through Android's user credential settings when you no longer need it, then reopen the app. MyFin does not bypass certificate or hostname verification. Production builds require HTTPS; HTTP is allowed only in the development flavor.

If a secure connection fails, check the server address, certificate chain, expiry, and device date. For a private CA, confirm its certificate is installed as a **CA certificate**, rather than a Wi-Fi or VPN certificate. A self-signed server certificate is not automatically trusted; using a private CA to sign your server certificate is the supported setup.

### Certificate verification on a device

Use a disposable device or emulator and a test server with a private CA. Check both instance setup and authenticated requests:

- Before installing the CA, the HTTPS connection must fail.
- After installing the CA and reopening the app, a valid server certificate must connect successfully.
- A hostname mismatch, expired certificate, or certificate from a different untrusted CA must still fail.
- After removing the CA and reopening the app, the connection must fail again.
- Repeat with a production build; HTTP must remain blocked there. Publicly trusted HTTPS servers must continue to work.

# Contributing
This was never meant to be anything other than a little passion project of mine. However, if you're interested in taking this project and make it your own or add something to it, you're more than welcome to do so. Just get in touch :)
