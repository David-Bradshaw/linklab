# Capstone decisions

## Decision 2 - Reader - David: what is the key?

The proposed daily-count key is `(code, UTC day)`, with the code first so one link's requested date range can be read without scanning other links or its entire history.
This makes the required per-link time window cheap, but finding the busiest day across all links requires aggregation across links; a second day-first index would add writes, storage and maintenance work, with consistency depending on the chosen store.
The Store owner must confirm the physical representation with the team before implementation; this proposal does not claim that a team meeting or agreement has already happened.
Reader defaults to seven days and returns 400 for non-integers or values outside 1..90 rather than silently changing the requested window, so invalid input never reaches the count store.
An unknown link returns 404, while an existing link with no clicks receives the store's zero-filled window, and the daily breakdown remains ADMIN-only because it exposes the same business-sensitive analytics as the original total.
The response is exactly the store's ordered `DayCount` list, and count-store failures remain errors rather than being disguised as zero activity.

## David - how my Reader slice works

1. `LinkController.stats` validates `days`, using seven only when the parameter is absent.
2. It checks that the link exists before calling `DailyClickCounts.countsFor(code, days)`.
3. The store supplies exactly the requested UTC days, oldest first, including zeros; Reader serializes the list without re-counting click logs.
4. The existing ADMIN method authorization protects the breakdown; tests exercise anonymous requests, ordinary users and a real signed admin token.
5. Reader tests mock the count store so the endpoint can be finished independently; the real endpoint returns 501 until Store replaces the placeholder.

## Remaining owners

- Store: decision 1, real `DailyClickCounts` implementation, restart/rebuild behaviour, contract tests against that implementation, and Week 8 Q11 lists.
- Writer: decision 3, event-time-preserving maintenance, failure/duplicate handling, and the actual freshness measurement for decision 4.
- Proof: shared contract tests, test-only in-memory reference, duplicate-event demo, and decision 4 using Writer's measurement.
- Each owner adds their own named explanation and reviews another person's pull request.
