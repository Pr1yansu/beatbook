-- A real report, so the Chaos lab has something to show before you run it yourself. It came from:
-- sh scripts/chaos.sh --phones=500 --orders=10000 --kills=3 --seconds=60 --seed=7
insert into chaos_run (id, ran_at, report)
values ('f5000000-0000-0000-0000-000000000001', '2026-12-24T18:00:00+05:30', $report$
{
  "seed" : 7,
  "passed" : true,
  "phones" : 500,
  "made" : 10000,
  "saved" : 8696,
  "outOfStock" : 1304,
  "lost" : 0,
  "doubled" : 0,
  "oversold" : 0,
  "seconds" : 76.5425468,
  "medianMillis" : 1815,
  "p95Millis" : 5832,
  "faults" : {
    "NEVER_ARRIVES" : 793,
    "REPLY_LOST" : 592,
    "CUT_OFF" : 1011,
    "SENT_TWICE" : 642,
    "LATE_COPY" : 615
  },
  "wrongClocks" : 50,
  "savedPerSecond" : [ 0, 148, 157, 143, 195, 219, 66, 234, 155, 178, 252, 12, 177, 255, 3, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 40, 330, 117, 161, 299, 217, 261, 387, 295, 285, 375, 337, 366, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 15, 265, 162, 128, 206, 159, 326, 293, 239, 224, 346, 580, 41, 0, 0, 0, 0, 0, 0, 0, 0, 0, 3, 18, 21, 6 ],
  "outages" : [ {
    "from" : 14.2990368,
    "until" : 24.4636679
  }, {
    "from" : 40.0023081,
    "until" : 49.0884896
  }, {
    "from" : 64.5216203,
    "until" : 73.2398006
  } ],
  "events" : [ {
    "second" : 0.0,
    "type" : "CLOCK",
    "detail" : "Phone 6 is 135 minutes fast"
  }, {
    "second" : 14.2990368,
    "type" : "KILLED",
    "detail" : "14 orders waiting on phones"
  }, {
    "second" : 24.4636679,
    "type" : "RESTARTED",
    "detail" : "1855 orders waiting on phones"
  }, {
    "second" : 40.0023081,
    "type" : "KILLED",
    "detail" : "507 orders waiting on phones"
  }, {
    "second" : 49.0884896,
    "type" : "RESTARTED",
    "detail" : "2023 orders waiting on phones"
  }, {
    "second" : 64.5216203,
    "type" : "KILLED",
    "detail" : "53 orders waiting on phones"
  }, {
    "second" : 73.2398006,
    "type" : "RESTARTED",
    "detail" : "53 orders waiting on phones"
  } ],
  "problems" : [ ],
  "setup" : "Phones, API and database on one computer with 16 processors"
}$report$)
on conflict (id) do update set ran_at = excluded.ran_at, report = excluded.report;
