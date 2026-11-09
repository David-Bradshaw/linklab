# Capstone decisions

## Decision 4 - Proof - Shaun: How stale may the count be?

Our daily click counts are updated through Kafka, so there can be a small delay between someone clicking a link and the count updating.

We suggest that a delay of up to 5 seconds is acceptable since the statistics do not need to update instantly.

I tested this using Ivan's Python script with the combined Reader, Writer and Store code running locally. The script sent three clicks and checked the stats endpoint every 100 milliseconds to see when each count updated.

The delays were 464 ms, 160 ms and 172 ms, giving an average of 265 ms. All three clicks appeared within our proposed 5-second limit.

If the counts stopped updating, we would check for failed database updates and monitor when counts were last successfully recorded. We cannot rely only on Kafka consumer lag because an event could be processed without the database being updated.

## Shaun - how my Proof slice works
1. I created an in-memory implementation of DailyClickCounts using a Kotlin map, allowing daily counts to be tested without Docker
2. I wrote reusable JUnit contract tests against the shared interface so the same tests can be used with different implementations.
3. My tests check empty days return zero, dates are ordered oldest to newest, and counts for different links remain seperate.
4. I also test clicks either side of UTC midnight to ensure they're recorded under the correct UTC dates.
5. The Store teammate can run these same contract tests against the real database implementation to verify its behaviour.

