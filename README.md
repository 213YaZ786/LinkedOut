# LinkedOut

Read public LinkedIn posts on Android, with no account, no tracking and no ads.

## What you can do

- **Follow people and companies** without a LinkedIn account. Your list stays on your phone.
- **Read everything in one place.** Home shows everyone you follow, newest first. Pull down to refresh.
- **Filter Home**: media only, hide replies, hide reposts.
- **Look up a profile** from the Accounts tab before deciding to follow it.
- **Open a post** to read it in full with the comments LinkedIn shows a guest, copy its text, share it, or open it on LinkedIn.
- **View photos and videos** full screen, zoom in, and save them to your phone.
- **Open shared documents**: a PDF or slide deck in a post opens in your PDF reader or saves to Downloads.
- **Search job offers** in the Jobs tab, by title and place, and read each offer in full before applying on LinkedIn. What you search is sent to LinkedIn, as on its own site.
- **Read offline.** Posts you have seen are saved on the phone and stay readable without a connection.
- **Choose your look**: light, dark, pure black, text size, compact posts, square avatars, and liquid glass zones you can turn off.

## How to name someone

LinkedIn has no @handle, and searching it by name needs an account. A person is
named by the last part of their profile address:

```
linkedin.com/in/jane-doe-5b19a2
```

In Accounts, type that part or paste the whole address. A link copied from a
Google search works too, so you never have to open LinkedIn to find someone.
Sharing a profile to LinkedOut from a browser or from the LinkedIn app works too.

Company, school and showcase pages work the same way, with `/company/`,
`/school/` or `/showcase/` in place of `/in/`. Paste the whole address for
those, since the name alone cannot say which kind of page it is.

## Privacy

- No account, no sign in, no ads, no analytics, no crash reporting.
- A link copied from a search engine or another site is cleaned on your phone,
  so it leads straight to the page. Google's own result links hide the address:
  for those only, the app asks Google once where the link leads, without
  cookies, and opens nothing there.
- Few permissions: internet access, network status, notifications (asked only
  if you turn on new post alerts or automatic downloads), one that lets a batch
  of downloads show a single progress line, and one that asks Android, when you
  turn on background checks, to leave LinkedOut out of battery optimisation.
- One outbound host, `www.linkedin.com`, over https only. **Settings >
  Connection check** names it.
- Who you follow and the posts you saved never leave the phone.

LinkedIn does see your IP address when LinkedOut fetches a page, exactly as a
browser would. There is no way around that while reading its pages.

## What a guest is allowed to see

LinkedIn shows a signed out reader a reduced version of a page and puts a sign
in wall in front of the rest. LinkedOut reads the public version, so some
limits are simply inherited:

- A profile has no paging. LinkedIn serves one slice of recent activity and
  offers no way to ask for more, so scrolling further finds nothing.
- A post page stops at about ten comments.
- Some profiles show a guest nothing at all.

Requests are paced at roughly one per second and back off when LinkedIn asks
for it, because a reader with no account is rate limited hard and has no way to
ask for more.

## Install

Download the APK from the [Releases](https://github.com/213YaZ786/LinkedOut/releases)
page and install it. Android 12 or newer is required. [Store](https://github.com/213YaZ786/Store), our installer, then keeps it up to date.

## Check the file

Each release gives the file's SHA-512 and SHA-256 and the SHA-256 of the certificate that signed it.

- The file: `sha256sum LinkedOut-<version>.apk` must give the release's line.
- The certificate: `apksigner verify --print-certs LinkedOut-<version>.apk` must give `2b47625e39d7b546c711ba4b2682d5cfa3cd08698a6f31517108a4620685d36d`.
- Where it was built: `gh attestation verify LinkedOut-<version>.apk -R 213YaZ786/LinkedOut`.

## Having a problem?

Open **Settings > Activity log**, tap "Save to Downloads", and attach the file
to an issue. It lists what the app asked for and what came back. It contains no
personal data beyond the profiles you opened.

## For developers

Kotlin and Jetpack Compose, single module. Build with Android Studio or:

```
gradle :app:assembleDebug
```

Built with AGP 9.5 (built-in Kotlin) and Gradle 9.8.2, compiling against API 37
with a minimum of API 31. Library updates arrive as Dependabot pull requests.
CI builds a debug APK on every pull request, and on a push to `main` it builds a
signed release, tags it `v<versionName>` and publishes the APK. That needs the
repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and
`KEY_PASSWORD`.

Pages are parsed without a DOM and without a JSON library: `Markup.kt` scans the
HTML and the JSON-LD graph directly, which keeps the parsers runnable outside
Android. There are two independent selector sets, one for the profile page and
one for the post page, since the two share no class name.

Forked from [MTGA](https://github.com/213YaZ786/MTGA), which reads X the same
way.

Links are checked before they open, after [URLCheck](https://github.com/TrianguloY/URLCheck) (CC BY 4.0). The tracking rules are [ClearURLs](https://github.com/ClearURLs/Rules) (LGPL-3.0), the site names come from the [Public Suffix List](https://publicsuffix.org) (MPL-2.0), the shorteners that Expand opens come from the [URL shorteners list](https://github.com/PeterDaveHello/url-shorteners) by PeterDaveHello (CC BY-SA 4.0).

Code is ported from [SparkButton](https://github.com/connyduck/sparkbutton) (Apache-2.0), [FlorisBoard](https://github.com/florisboard/florisboard) (Apache-2.0, the setup steps), [AndroidX](https://github.com/androidx/androidx) (Apache-2.0, the wavy progress and the grouped menu), [Dictionary](https://github.com/rdoeffinger/Dictionary) (Apache-2.0, the download manager query), [fetchaller-mcp](https://github.com/Averyy/fetchaller-mcp) (MIT, the job search parameters and cards), [DoubleTapPlayerView](https://github.com/vkay94/DoubleTapPlayerView) (MIT, the player's double tap), [mpv-android](https://github.com/mpv-android/mpv-android) (MIT, the player's brightness and volume drags), [linkedin-easy-apply-bot](https://github.com/joaosilvalopes/linkedin-easy-apply-bot) (MIT, the result count) and [Chucker](https://github.com/ChuckerTeam/chucker) (Apache-2.0, the id of each entry in the activity log).

MIT licensed, except the tab that scrolls its list back to the top when tapped again, taken from [Jerboa](https://github.com/LemmyNet/jerboa), a read post's tint and a profile's shortcut on the home screen, from [Infinity for Reddit](https://github.com/Docile-Alligator/Infinity-For-Reddit), which stay under AGPL-3.0. The terms of AGPL-3.0 apply to the app as built.
