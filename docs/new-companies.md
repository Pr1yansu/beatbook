# New companies

Anybody can register a company at `/register`. Nobody can sign in to it before whoever runs Beatbook has approved it.

1. Somebody enters their company, name, number and a PIN. They can also start with Google, GitHub or Facebook, and use that to sign in later.
2. The owner gets a mail and an alert in the app. Both lead to the page Requests, where they approve or decline.
3. The page of whoever registered changes by itself. They sign in as the admin of an empty company and add their team.

## Say who the owner is

Set `PLATFORM_OWNER_EMAIL` to the address of your Google account, start the API, and register your own company with Google. It needs no approval, because Google has confirmed the address. From then on you see Requests, and the mails go to the same address.

Without Google, set `PLATFORM_OWNER_PHONE` to a number that can sign in already. Don't set a number that nobody here uses yet: numbers are not checked, so somebody else could enter it first.

## Send the mails

Mail goes through [Resend](https://resend.com), because free hosting blocks the ports that mail normally uses. Its free plan is enough.

1. Create an account with the address in `PLATFORM_OWNER_EMAIL` and make an API key.
2. Set `RESEND_API_KEY`.

Without a domain of your own, Resend only delivers to the address of that account. For the mails to the owner that is all it takes. With a domain, set `MAIL_FROM`, for example `Beatbook <hello@example.com>`.

Without a key everything else still works, and new companies only show up on the page. A mail that could not be sent is tried again with the next request and when the API starts.

Beatbook does not write to whoever registered. After approving, the page offers a WhatsApp message to them.

## How it is kept safe

- Until it is approved, neither the company nor the person exists. The database makes both, and only when the person asking is the owner. See [V14](../apps/api/src/main/resources/db/migration/V14__company_requests.sql).
- The API can store a PIN with a request but can't read it back. It is gone once the owner has decided.
- The form does not say when a number is in use, or anybody could find out who has an account. The owner sees it.
- At most 20 requests are accepted a day.
- Everybody knows the PINs of the public demo. So nobody can connect an account to a demo person, the demo's owner can't decide about companies, and they only see the totals of demo companies.
