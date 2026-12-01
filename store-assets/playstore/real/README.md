# Blood Network Bangladesh — Play Store images

12 screenshots, 1080x1920 (Play's recommended portrait size), upload in filename order.

Every phone inside a slide is a real screenshot from the app running on the Pixel 8
emulator (Android 16, 1080x2400, status bar cropped). Nothing in the phone frames is
drawn or mocked up.

The data shown (donors, hospitals, requests, notifications, chat reply) comes from
`store-assets/_tools/mock_api.py`, a seeded local backend. The `localtest` build talks to it
through `adb reverse tcp:8080 tcp:8080`, so no test rows were written to the production
Render database, and no real user appears in the images.

```
01-landing / 02-dashboard / 03-find-blood / 04-request-blood / 05-my-requests
06-my-matches / 07-notifications / 08-eligibility / 09-result / 10-donor-profile
11-assistant / 12-about
```

- `screens/` — cropped device captures used inside the phone frames.
- `NN-*.html` — editable slide masters (system fonts: Segoe UI, so no network needed).
- Icon and feature graphic live one level up: `store-assets/blood-network-icon-512.png`,
  `store-assets/blood-network-feature-1024x500.png`. The icon is the app's own adaptive-icon
  vector (`ic_launcher_foreground.xml` on `#C62828`), rendered at the launcher's 72dp crop.

Render: headless Edge, `--window-size=1080,1920 --force-device-scale-factor=1`. Or just run

```
python store-assets/_tools/build_store_assets.py
```

which recrops the captures, rewrites the HTML, renders all slides, and rebuilds the icon and
feature graphic.
