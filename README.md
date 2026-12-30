<p align="left"><img src="https://raw.githubusercontent.com/jonathanklee/Sapio/main/app/src/main/icon.png" width="200"/></p>

# Sapio

Sapio is the anagram of Open Source API.

Sapio provides the compatibility of an Android application running on a device without Google Play Services (i.e. deGoogled bare Android Open Source Project (AOSP) devices, coupled or not with microG).

Sapio can serve as a lobbying tool by sharing compatibility on social media to raise awareness among app developers about respecting users' personal data.

Evaluations in Sapio are given to the community by the community.

[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80">](https://f-droid.org/packages/com.klee.sapio/) [<img src="https://raw.githubusercontent.com/jonathanklee/Sapio/main/ghbadge.png" alt="Get it on GitHub" height="80">](https://github.com/jonathanklee/Sapio/releases)

<p><img src="https://raw.githubusercontent.com/jonathanklee/Sapio/main/fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200"/>&nbsp;&nbsp;<img src="https://raw.githubusercontent.com/jonathanklee/Sapio/main/fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200"/>&nbsp;&nbsp;<img src="https://raw.githubusercontent.com/jonathanklee/Sapio/main/fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200"/></p>

# Rating

| | Label | Description |
|-|-------|-------------|
| 🟢 | **Perfect** | The app works fully without Google Play Services |
| 🟡 | **Partial** | At least one feature (notifications, in-app purchases, login, etc.) does not work |
| 🔴 | **Unusable** | The app does not work at all or crashes |

| Label | Description |
|-------|-------------|
| **microG** | The device has microG installed |
| **bareAOSP** | The device is a bare AOSP device |
| **standard** | The device is considered standard |
| **permissive** | The device is considered permissive (unlocked bootloader or rooted) |

# 🌐 Website 

**[Website](https://checksap.io)** to browse and search evaluations from your browser.

# 🏷️ Badge

| Light theme | Dark theme |
|:-:|:-:|
| <img src="https://checksap.io/badge/works-without-google-light.svg" alt="Works without Google, rated Perfect on Sapio" height="80"> | <img src="https://checksap.io/badge/works-without-google-dark.svg" alt="Works without Google, rated Perfect on Sapio" height="80"> |

Your app works fully without Google Play Services? Show it in your README with the Sapio badge, linked to your app page on the website. Replace `com.example.app` with your package name:

```html
<a href="https://checksap.io/app/com.example.app"><picture><source media="(prefers-color-scheme: dark)" srcset="https://checksap.io/badge/works-without-google-dark.svg"><img src="https://checksap.io/badge/works-without-google-light.svg" alt="Works without Google, rated Perfect on Sapio" height="80"></picture></a>
```

It follows the reader's light or dark theme. Next to store badges, use `works-without-google-dark.svg` alone so it matches them.

# 🔒 No email, no account, no spam

Contributing takes no email, no account and no sign-up. Sapio has no way to ever contact or spam you, there's no user database to breach, and the server does not log requests — your IP never touches a log file.

# 🌍 Public API

**Base URL:** `https://server.checksap.io/api`

Read-only, no account, no key. Pagination, filtering and sorting follow the [Strapi v4 REST API](https://docs.strapi.io/dev-docs/api/rest) conventions.

**Full reference:** **[checksap.io/api-docs](https://checksap.io/api-docs)** — every field, value and filter, generated from [openapi.yaml](https://checksap.io/openapi.yaml).

**Example** — every evaluation of one app, newest first:

```sh
curl "https://server.checksap.io/api/sapio-applications?filters[packageName][$eq]=com.whatsapp&sort=updatedAt:Desc"
```

# 🔑 Signing key

APKs published on [GitHub releases](https://github.com/jonathanklee/Sapio/releases) are signed with this certificate (SHA-256):

```
17:A7:47:BC:79:CA:F7:59:7B:32:38:56:F0:90:4E:09:8B:53:ED:14:69:84:77:27:6B:E7:69:56:4F:60:9F:CA
```

APKs from F-Droid are signed with the F-Droid key instead.

# ⚠️ Disclaimer

Evaluations are community-contributed and may be inaccurate, incomplete, or device-specific. Sapio and its maintainers are not responsible for any issues arising from relying on these evaluations.

# ☕ Coffee

If you want to offer me a coffee for the maintenance of the server part:

<a href='https://ko-fi.com/Y8Y5191O6Z' target='_blank'><img height='36' style='border:0px;height:36px;' src='https://storage.ko-fi.com/cdn/kofi6.png?v=6' border='0' alt='Buy Me a Coffee at ko-fi.com' /></a>

# 👏 Credits

<a href="https://www.flaticon.com/free-icons/brain" title="brain icons">Brain icons created by Freepik - Flaticon</a>

<a href="https://www.flaticon.com/free-icons/search" title="search icons">Search icons created by Smashicons - Flaticon</a>
