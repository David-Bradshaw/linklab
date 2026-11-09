# Capstone decisions

## Decision 2 - Reader - David: what is the key?

The proposed daily-count key is `(code, UTC day)`, with the code first so one link's requested date range can be read without scanning other links or its entire history.
This makes the required per-link time window cheap, but finding the busiest day across all links requires aggregation across links; a second day-first index would add writes, storage and maintenance work, with consistency depending on the chosen store.
The Store owner must confirm the physical representation with the team before implementation; this proposal does not claim that a team meeting or agreement has already happened.
Reader defaults to seven days and returns 400 for non-integers or values outside 1..90 rather than silently changing the requested window, so invalid input never reaches the count store.
An unknown link returns 404, while an existing link with no clicks receives the store's zero-filled window, and the daily breakdown remains ADMIN-only because it exposes the same business-sensitive analytics as the original total.
The response is exactly the store's ordered `DayCount` list, and count-store failures remain errors rather than being disguised as zero activity.


## Decision 4 - Proof - Shaun: How stale may the count be?

Our daily click counts are updated through Kafka, so there can be a small delay between someone clicking a link and the count updating.

We suggest that a delay of up to 5 seconds is acceptable since the statistics do not need to update instantly.

I tested this using Ivan's Python script with the combined Reader, Writer and Store code running locally. The script sent three clicks and checked the stats endpoint every 100 milliseconds to see when each count updated.

The delays were 464 ms, 160 ms and 172 ms, giving an average of 265 ms. All three clicks appeared within our proposed 5-second limit.

If the counts stopped updating, we would check for failed database updates and monitor when counts were last successfully recorded. We cannot rely only on Kafka consumer lag because an event could be processed without the database being updated.

## David - how my Reader slice works

1. `LinkController.stats` validates `days`, using seven only when the parameter is absent.
2. It checks that the link exists before calling `DailyClickCounts.countsFor(code, days)`.
3. The store supplies exactly the requested UTC days, oldest first, including zeros; Reader serializes the list without re-counting click logs.
4. The existing ADMIN method authorization protects the breakdown; tests exercise anonymous requests, ordinary users and a real signed admin token.
5. Reader tests mock the count store so the endpoint can be finished independently; the real endpoint returns 501 until Store replaces the placeholder.


## Shaun - how my Proof slice works
1. I created an in-memory implementation of DailyClickCounts using a Kotlin map, allowing daily counts to be tested without Docker
2. I wrote reusable JUnit contract tests against the shared interface so the same tests can be used with different implementations.
3. My tests check empty days return zero, dates are ordered oldest to newest, and counts for different links remain seperate.
4. I also test clicks either side of UTC midnight to ensure they're recorded under the correct UTC dates.
5. The Store teammate can run these same contract tests against the real database implementation to verify its behaviour.

## AI DECLARATION
Name: David Bradshaw
Role: Reader

I used an AI coding assistant to help write my Reader part, including generating the code for the daily stats endpoint, checking inputs, tests, changes to the admin page, the demo script and the documentation. I also used it to help me understand the brief and word my review comments. The assistant ran the Kotlin tests, the demo script tests and the backend and frontend builds, and they all passed. One mistake in the demo script was that it would pass if the count was higher than the number of clicks sent, which could hide clicks being counted twice. A teammate pointed this out in the review and I changed it to check for the exact count and show an error if there were too many clicks. At that point the Reader part had been tested with a mocked store, but it still needed to be checked with the real Store and Writer parts.

Name: Shaun Purcell
Role: Proof

I used AI to assist with creating my in-memory daily click counter and reusable JUnit contract tests, I reviewed the generated code and verified it by running the tests successfully using Gradle. One issue I encountered was that the AI initially assumed the shared DailyClickCounts interface was already available on my branch, which caused compilation errors. I resolved this by obtaining the interface from the Reader branch and rerunning the tests successfully.

Nave: Ivan Novik
Role: Writer

I used AI to help me write the changes for LinkCLickedConsumer, and implement a temporary DailyClickCounts interface. I reviewed the code in IntelliJ and compared it against the assignment specification to understand its functionality and ensure it followed the requirements. One issue with the AI-generated implementation was that it placed DailyClickCounts in a different package from my teammate's Store implementation, which caused compatibility issues. I identified this when reviewing my teammate's code and corrected the imports to reference the shared interface.
