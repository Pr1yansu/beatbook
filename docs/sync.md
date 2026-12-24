# How sync works

A rep works all day with or without signal. This page explains how their work reaches the office exactly once, and what happens when two people change the same thing.

```mermaid
sequenceDiagram
    participant Rep
    participant Phone as Phone (SQLite)
    participant API
    participant DB as Postgres

    Rep->>Phone: Save order
    Phone->>Phone: Queue it with its own id
    Phone-->>Rep: Order saved
    Note over Phone: No signal. The work waits.
    Phone->>API: POST /sync/push
    API->>DB: Order, stock and answer in one transaction
    API--xPhone: The answer is lost
    Phone->>API: The same operation again
    API->>DB: Already answered?
    API-->>Phone: The first answer, repeated
    Phone->>API: GET /sync/pull?cursor=…
    API-->>Phone: What changed since then
```

## On the phone

There are two tables that matter.

- `records` holds only what the server said.
- `operations` holds what the rep did, in order, until the server has answered.

A screen shows a record with the waiting operations laid over it. Saving is therefore one write to the queue. If the server refuses the work, it disappears from every screen by itself, and the Sync tab says why.

The phone sends its queue first and then asks for changes, so the changes already include its own work. The cursor moves in the same transaction as the changes it stands for.

Each rep has a database file of their own. If a sign-in ends while work is waiting, that work stays on the phone until the same rep signs in again. Signing out by choice deletes the file's contents, after a warning if something is unsent.

The app syncs while it is open: after every save, when a network appears, when the app is reopened, and every 30 seconds. While it is closed, Android wakes it about every 15 minutes if there is a network. If the app turns out to be open, the background task asks it to sync instead of doing so itself, because two syncs at once would use the same refresh token twice.

## On the server

Every operation has an id chosen by the phone. Its answer is stored in the same transaction as its effect, so a repeat gets the first answer back and does nothing else. This holds when the reply was lost, when two copies arrive together, and when the server dies halfway.

Every change goes into an ordered log. A phone asks for everything after its cursor.

## Who wins

| What | Rule |
|---|---|
| Visits, orders, new leads | Only added, so nothing can clash |
| Fields of a shop or lead | An edit says what the value was before. If the server still has that value, the edit goes in. If not, a manager picks one and the office version stays until then |
| Prices | The server decides. The rep is told if the total changed |
| Stock | The server decides. An order for more than is left is refused, and the rep is told |

Different fields never clash, so a rep can correct a phone number while the office corrects the address.

## Proving it

`scripts/chaos.sh` runs fake phones against the real API with a database of its own. It drops requests and replies, sends operations twice, delivers copies late, sets phone clocks wrong, and kills the API. Then it compares what the phones made with what the database holds:

1. Every order is saved, or was refused for lack of stock.
2. No order exists twice.
3. No product sold more than there was.

One run, with phones, API and Postgres sharing one laptop with 16 processors:

| | |
|---|---|
| Phones | 500, of which 50 had wrong clocks |
| Orders made | 10,000 |
| Saved | 8,696 |
| Refused, out of stock | 1,304 |
| Lost, doubled, oversold | 0, 0, 0 |
| API kills | 3 |
| Time to answer | 1.8 s median, 5.8 s at the 95th percentile |
| Whole run | 77 s |

These times measure an overloaded laptop, not what a server would do. The zeros are the result.

A checker that never fails proves nothing, so I broke the API on purpose three times:

| What I broke | What the lab reported |
|---|---|
| Repeats create new orders | 876 lost, 278 doubled |
| Duplicate checks off | 180 lost |
| Stock check off | 122 oversold |

`--seed` repeats the same failures. Thread timing still differs between runs.
