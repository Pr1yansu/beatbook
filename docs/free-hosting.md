# Hosting the demo for free, without a card

| Part | Where | Why |
|---|---|---|
| Database | Neon | Free Postgres that does not expire. It allows the second database user that row-level security needs. |
| API | Render | Runs the Docker image for free and asks for no card |
| Web | Vercel | Made for Next.js |
| APK | GitHub Releases | A public download link |

You can sign in to all of them with GitHub. I tested the API image with the same limits: 512 MB of memory and a tenth of a CPU. It starts in about 45 seconds and uses about 210 MB.

## 1. Database

Create a project on Neon with Postgres 17 in Singapore. From its connection details, copy the password and the direct host name, the one without `-pooler`. There is nothing to run by hand. The API adds the weaker database user it works with when it starts.

## 2. API

On Render, choose New, Blueprint and this repository. [render.yaml](../render.yaml) sets up everything and asks for two values:

- `DATABASE_HOST`: the host name from Neon
- `DATABASE_OWNER_PASSWORD`: the password from Neon

To see the totals of all companies yourself, add `PLATFORM_OWNER_PHONE` with a phone number that can sign in. Without it only the demo person Nisha sees them.

To let companies register, add `PLATFORM_OWNER_EMAIL` and `RESEND_API_KEY` too. [New companies](new-companies.md) explains both.

Render makes the other secrets itself. It deploys again after every push to `main` that passes GitHub Actions.

The `demo` profile loads the demo data and leaves the database alone while nobody uses the app, so Neon can sleep.

## 3. Keep the API awake

Render stops a free service after 15 quiet minutes, and the next visitor would wait about a minute. Make a free UptimeRobot monitor that opens this address every 5 minutes:

```
https://YOUR-API.onrender.com/actuator/health/liveness
```

Use exactly this path. `/actuator/health` also checks the database and would keep it awake, which uses up Neon's free hours. Render's 750 free hours a month are enough for one service that never sleeps, but not for two.

## 4. Web

Import the repository on Vercel with `apps/web` as the root directory and set `API_URL` to the Render address.

## 5. APK

```sh
sh scripts/signing-key.sh    # once, and keep the folder it makes
cd apps/mobile
flutter build apk --release --dart-define=API_URL=https://YOUR-API.onrender.com
cp build/app/outputs/flutter-apk/app-release.apk beatbook.apk
gh release create v1.0.0 beatbook.apk --title "Beatbook 1.0.0"
```

The link `https://github.com/Pr1yansu/beatbook/releases/latest/download/beatbook.apk` then always gives the newest version.
