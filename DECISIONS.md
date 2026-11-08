## Decision 1 - Store - Md: where does the count live, and how would we rebuild it?

The daily counts live in MySQL in a daily_click_counts table, one row per link per UTC day. Each click costs one extra write (an update, or an insert for the first click of the day), and storage stays small because it's one row per link per day, not one per click. Reading one link's last few days is cheap, but anything across all links, like the busiest day overall, means scanning the whole table. MySQL uses a named volume in docker-compose and I changed ddl-auto from create-drop to update, so the counts now survive a restart (but not docker compose down -v). If the counts drifted, the only thing to rebuild from is the DynamoDB click log, and it isn't reliable: DynamoDB Local runs in-memory so it's empty after a restart, it stamps clicks with the consumer's time instead of the click's time, and failed writes to it are swallowed so it can be missing clicks.

## Md - how my Store slice works

1. JpaDailyClickCounts replaces the PendingDailyClickCounts stub, so there's one real DailyClickCounts bean.
2. record() works out the click's UTC day and adds 1 to that row, creating the row on the first click that day.
3. The increment is plain JPQL instead of a MySQL-only upsert, so it also runs on H2 in the pipeline.
4. countsFor() only reads rows from the start of the window, then fills missing days with 0, oldest first.
5. There's no deduplication, so the same click twice counts twice, and errors return FAILED for Writer to handle.