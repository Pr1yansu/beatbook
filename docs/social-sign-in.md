# Signing in with Google, GitHub or Facebook

The mobile number and PIN always work. Each of the three appears on the sign-in page as soon as its two values are set. Without them nothing changes.

An account from somewhere else never makes a new person here, unless [their company registers](new-companies.md) with it. The first time, somebody signs in with their PIN once and that connects it. Their number is filled in already when they used it on this computer or phone before. Somebody who is still signed in with their PIN is not asked for it again. On the web they can also connect and disconnect accounts by clicking their own name.

## Get the values

Enter this return address at each provider, with the address of your API and the provider's name in small letters:

```
http://localhost:8080/auth/social/google/done
```

| Provider | Where | Values |
|---|---|---|
| Google | console.cloud.google.com, OAuth client of the type "Web application" | `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` |
| GitHub | github.com/settings/developers, OAuth app | `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` |
| Facebook | developers.facebook.com, app with Facebook Login | `FACEBOOK_APP_ID`, `FACEBOOK_APP_SECRET` |

Put them into a file called `.env` next to `compose.yaml`. Git ignores it. On a server, also set `API_PUBLIC_URL` and `WEB_PUBLIC_URL` for the API and `API_PUBLIC_URL` for the web app.

## The phone app

It opens the same page in the phone's browser, so it holds no secret, and Google and Facebook need no Android key hash. On an emulator, build with `API_URL=http://localhost:8080` and run `adb reverse tcp:8080 tcp:8080`, because the return address says localhost.

## How it is kept safe

- The web app and the phone each make a secret and show only its hash. What comes back from the browser is useless without that secret, works once and lasts two minutes.
- The API talks to the provider itself and also uses PKCE. It keeps no token from the provider, only the account's number and name.
- An account belongs to one person across all companies, and somebody who was switched off cannot use theirs.
