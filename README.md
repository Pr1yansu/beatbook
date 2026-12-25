# Beatbook

[![CI](https://github.com/Pr1yansu/beatbook/actions/workflows/ci.yml/badge.svg)](https://github.com/Pr1yansu/beatbook/actions/workflows/ci.yml)

A CRM for distributors whose sales reps lose signal in the field. Reps take orders offline on an Android app. The office sees them once the phone reconnects, each exactly once.

**[Try the demo](https://beatbook-crm.vercel.app/demo)**: it signs you in by itself. Or [register a company](https://beatbook-crm.vercel.app/register) and get a workspace of your own.

<p>
  <img src="docs/images/web-today.png" alt="The manager's Today page, with visits on a map" width="68%">
  <img src="docs/images/phone-today.png" alt="The rep's day on the phone" width="19%">
  <img src="docs/images/web-leads.png" alt="Leads by stage, from new to won" width="44%">
  <img src="docs/images/web-sales.png" alt="Sales by day, product and rep" width="44%">
</p>

**Built with** Java 21, Spring Boot 4, PostgreSQL 17, Next.js 16, React 19, Flutter 3.50, Docker, Jenkins and GitHub Actions.

**What to look at first: the Chaos lab.** It sends 10,000 orders from 500 unreliable phones to the real API and kills the server three times on the way. Result: none lost, none doubled, nothing oversold. [How sync works](docs/sync.md) explains why, and shows the lab catching three bugs I put in on purpose.

```mermaid
flowchart LR
    phone["Rep app<br/>Flutter, SQLite"] -- "sync" --> api["API<br/>Spring Boot"]
    web["Web app<br/>Next.js"] --> api
    api --> db[("Postgres<br/>row-level security")]
    api -- "order updates" --> wa["WhatsApp"]
    api -. "alerts" .-> web
    api -. "alerts, with each sync" .-> phone
    lab["Chaos lab<br/>virtual threads"] -. "bad network, kills" .-> api
```

| Role | What they do |
|---|---|
| Rep | Visits, orders, leads and shops on the phone, with or without signal |
| Manager | Today's visits on a map, sales, routes, leads, and choosing between clashing edits |
| Office | Confirms orders and keeps shops and stock up to date |
| Admin | All reports, people, products and the recorded chaos runs |
| Whoever runs Beatbook | Approves new companies, pauses them, and sees the totals of all |

## Try it online

- **Web:** open https://beatbook-crm.vercel.app/demo. You start as the admin and can switch to the manager and the office. To sign in by hand, use phone `98220 55500` and PIN `1234`.
- **Android:** get `beatbook.apk` from the [latest release](https://github.com/Pr1yansu/beatbook/releases/latest) and sign in as Ravi, phone `98220 55540`, PIN `1234`.

It runs on a free server that goes to sleep, so the first visit after a quiet while can take a minute. Everybody shares the demo company, Pune West Distributors. Its sales go on every day by themselves.

## Who gets told what

| When | Who hears about it |
|---|---|
| A rep places an order | Office and admins |
| A shop replies on WhatsApp | Office |
| An order is confirmed or packed | The rep who took it |
| A lead is handed over | The rep who gets it |
| A lead is won | Managers |
| A rep and the office change the same thing | Managers, and then the rep once it is settled |
| The office cannot save a rep's work | That rep, on the phone |

On the web there is a bell, and desktop alerts if you turn them on. The phone shows ordinary Android notifications. They arrive with each sync, which also runs about every 15 minutes while the app is closed. This needs no Firebase and no push service, at the price of a short delay.

## Run it

You need Docker. This builds and starts everything, with demo data:

```sh
docker compose --profile app up -d --build --wait
```

Open http://localhost:3000 and sign in as anyone below.

| Demo person | Phone | Role |
|---|---|---|
| Arjun | 98220 55500 | Admin |
| Meera | 98220 55510 | Manager |
| Vikram | 98220 55520 | Office |
| Ravi | 98220 55540 | Rep |

They all work at Pune West Distributors. Every other company registers itself at http://localhost:3000/register and can sign in once whoever runs Beatbook approves it. [Companies](docs/companies.md) explains how to become that person, get a mail for each request and pause a company.

To see an alert, keep Vikram's page open and place an order as Ravi in the phone app.

Every demo PIN is 1234. Demo data loads only with the `local` and `demo` profiles.

Google, GitHub and Facebook buttons appear once you add their keys. [Social sign-in](docs/social-sign-in.md) explains how.

## Put the app on a phone

You need Flutter 3.50 and the Android SDK. With the containers above running and a phone plugged in with USB debugging on:

```sh
cd apps/mobile
flutter build apk --dart-define=API_URL=http://localhost:8080
adb install -r build/app/outputs/flutter-apk/app-release.apk
adb reverse tcp:8080 tcp:8080     # the phone's localhost now reaches this computer; repeat after unplugging
```

Sign in as Ravi, who has a six-stop route every weekday. On the Android emulator you can leave out `--dart-define` and `adb reverse`.

On Windows, keep the project in a short folder such as `C:\dev\beatbook`. Flutter's build tools fail on very long paths.

## Work on the code

You also need Node 24, and `JAVA_HOME` pointing at Java 21. On Windows, use `.\mvnw.cmd` in place of `./mvnw`.

```sh
docker compose up -d --wait                                        # database
cd apps/api && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local   # API on 8080
cd apps/web && npm install && npm run dev                          # web on 3000
cd apps/mobile && flutter run                                      # app on the emulator
```

## Test it

```sh
cd apps/api && ./mvnw verify    # API, against its own Postgres in Docker
cd apps/mobile && flutter test  # app, against a stand-in for the API
sh scripts/e2e.sh               # web and API together, in Chrome (use Git Bash on Windows)
sh scripts/phone.sh             # app and API together, on a connected phone or emulator
sh scripts/chaos.sh             # unreliable phones against an API that gets killed
```

The last three use their own ports and databases. GitHub Actions runs everything except `phone.sh`.

## Jenkins

The [Jenkinsfile](Jenkinsfile) tests the API and the web app, looks for leaked secrets and for packages with known holes, builds both images, and then tells Render to deploy. To run it on your own computer:

```sh
cp infra/jenkins/.env.example infra/jenkins/.env    # then choose a password in it
docker compose --env-file infra/jenkins/.env -f infra/jenkins/compose.yaml up -d --build
```

Open http://localhost:8089, sign in as `admin`, and build `beatbook`.

## How the API is organised

One application, split into modules. `ModuleStructureTest` fails the build if a module reaches into another's internals.

| Module | What it does |
|---|---|
| `identity` | Login, tokens, people, roles and new companies |
| `leads` | The pipeline, its rules and its history |
| `customers` | Shops |
| `products` | What reps can sell, with today's prices |
| `visits` | Each rep's route, and what happened at each stop |
| `orders` | Orders and their prices |
| `sync` | Takes work from phones, hands out changes, and settles clashes |
| `messages` | WhatsApp, or a stand-in for it |
| `notifications` | Listens to the others and decides who is told |
| `reports` | Today and sales |
| `platform` | All companies and how they are doing, for whoever runs Beatbook |
| `chaos` | The recorded chaos runs |
| `tenancy` | Keeps companies apart |
| `shared` | Errors, phone numbers, the business day and saving things once |

## How the web app is organised

| Folder in `apps/web/src` | What it holds |
|---|---|
| `app` | Routes only. Each page hands over to a feature. |
| `features` | One folder per area, such as `orders`, `routes` and `conflicts` |
| `components` | Shared pieces such as buttons and dialogs |
| `server` | Code that handles tokens and never reaches the browser |
| `lib` | The API client and formatting |

## How the phone app is organised

| Folder in `apps/mobile/lib` | What it holds |
|---|---|
| `features` | One folder per area. `sync` holds the queue and the sync itself |
| `core` | The database, the API client and formatting |
| `widgets` | Shared pieces such as cards and error messages |

## Decisions worth knowing

**Companies are kept apart twice.** Hibernate adds the company to its queries, and Postgres row-level security checks every row. The API connects as a user that owns no tables, because Postgres skips those checks for the owner. `TenantIsolationTest` tests each layer.

**Whoever runs Beatbook sees totals, not rows.** Their pages ask a few database functions, which answer nobody else and never return a shop or an order.

**The company comes from the signed token**, never from the URL or request body.

**Refresh tokens work once, with a 30-second allowance.** A phone can lose signal before it saves the new token, so a quick retry is accepted. Later reuse is treated as theft and signs that phone out.

**The browser never holds a token.** Next.js keeps both tokens in httpOnly cookies and adds them when it passes calls to the API, so an injected script cannot steal them.

**Nobody overwrites a change they have not seen.** A web edit says which version it started from, and the API refuses it if someone saved first. A phone may be hours behind, so its edits are merged field by field instead.

**The API decides where a lead can go.** The rules live in `Stage.java`. The phone has a copy, because it cannot ask without signal, and the API checks again.

**Winning a lead creates the customer in the same transaction.** `leads` announces the win and `customers` listens, so neither can happen without the other.

**Alerts are written in the same transaction as their cause.** An order that is refused tells nobody, and one that is sent twice tells the office once.

**Only one sync runs at a time on a phone.** Refresh tokens work once, so a background sync hands over to the app if it is open.

**The phone names its own visits and orders.** It picks the id before sending, so a retry after a lost reply finds the first copy.

**The server sets the price.** The phone sends products and quantities only. If a price changed meanwhile, the rep is told the new total.

**Stock is taken last.** Popular products are locked only for the end of the order, and always in the same order, so busy reps rarely wait and never deadlock.

**PINs are short, so guessing is limited.** Five wrong tries lock the account for 15 minutes.

## Put it on a server

`infra/deploy` has a Compose file with Caddy for HTTPS. Point two names at the server, copy `.env.example` to `.env`, fill it in, and run the command at the top of `compose.yaml`. I have started this stack locally but have not hosted it.

To host a demo for free, follow [docs/free-hosting.md](docs/free-hosting.md).

## Not done yet

- Instant alerts on the phone. Android lets a closed app sync every 15 minutes at best, and some phone makers stretch that.
- Real WhatsApp messages. The Meta client is written and tested against a stand-in, never against Meta itself.
- Trying the app on a physical phone. So far it has only run on an emulator.
- Photos at check-in.
- Changing an order after it is placed.
- Rate limits per IP address.
- An access token keeps working for up to 15 minutes after someone is deactivated or their company is paused.
