# Display.mk — Android

The Android app for [display.mk](https://display.mk), the TV catalogue and price
comparison for North Macedonia.

Native Kotlin with Jetpack Compose. The iOS app will be separate.

## What it does

| Screen | |
|---|---|
| Телевизори | The catalogue: search, filter by size, brand, technology and refresh rate, sort, endless scroll |
| Одбери ТВ | The eight-question quiz, scored server-side by `/api/recommend`, returning up to three TVs with the reasons for each |
| Спореди | Two or three TVs side by side, with an option to show only the specs that differ |
| Новости | Articles, with Новости and Едукација as two tabs. The reader renders the generator's blocks: headings, lists, images and inline links |
| Зачувани | TVs saved on the device. No account, nothing leaves the phone |

A TV's page shows the full spec sheet grouped as on the website, and every
retailer's price with stock, cheapest first, linking out to the shop.

The whole UI is Macedonian. `resourceConfigurations` is pinned to `mk`, so no
other language is packaged.

## How it talks to the server

Base URL `https://display.mk/`, set in `data/remote/Network.kt`. No
authentication: every endpoint the app uses is public and read-only.

| Endpoint | Used for |
|---|---|
| `GET /api/filters` | Filter options with counts. Never hardcode these: a brand the scrapers add appears by itself |
| `GET /api/tvs` | The catalogue. `search`, `brand`, `size`, `technology`, `refreshRate` (a minimum), `sort`, `page`, `limit` |
| `GET /api/tvs/{brand}/{model}` | One TV, full specs |
| `GET /api/tvs/by-id?ids=a,b,c` | Compare. Three ids at most, which is why the tray caps at three |
| `GET /api/quiz-options` | Brands and budget bands for the quiz |
| `POST /api/recommend` | The quiz answers in, three picks out |
| `GET /api/articles?section=` | Article list for `novosti` or `edu`, without the article text |
| `GET /api/articles/{section}/{slug}` | One article, with its `blocks` |

`/api/tvs` is rate limited to 60 requests a minute per IP, and `/api/recommend`
to 20. Normal use is nowhere near either.

Image and store paths come back relative (`/images/tvs/...`), so
`Network.absoluteUrl` prefixes the host. One retailer returns a bare slug rather
than a URL; the same function handles it.

### Offline

Responses are cached as JSON in Room, keyed by request, and used only when the
network fails. Network first, never cache first: a stale price is worse than a
spinner. Cached entries are dropped after a week.

### Deep links

The manifest claims `display.mk` links (not `www.`: Cloudflare redirects it, and Android does not follow redirects when verifying), and the graph handles them: `/tv/{brand}/{model}`
opens a TV, and a two-segment path opens an article. Those are the site's only
two-segment paths, and a first segment that is not `novosti` or `edu` shows "not
found" rather than guessing a section.

## Not built yet

- **Price alerts.** `POST /api/favorites` is email with a confirmation link.
  Push on a phone needs a device-token endpoint and a Firebase project.

## Building

Needs JDK 17 and the Android SDK (platform 35). Then:

```
./gradlew :app:assembleDebug
```

`local.properties` must point `sdk.dir` at the SDK; it is not committed.
