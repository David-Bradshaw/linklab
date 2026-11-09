# Reader handoff

## Delivered behaviour

`GET /api/links/{code}/stats?days=3` returns a JSON array of `{ "day": "YYYY-MM-DD", "clicks": number }`.
The default is 7; 1 and 90 are valid. Empty, non-integer, overflowing and out-of-range values return 400, not a clamped window.
An unknown code returns 404. An unauthenticated caller receives 401; a USER receives 403.
The endpoint and existing admin page now use the daily response instead of the previous lifetime-total object.
The Postman stats request has the same updated expectations.

## Independent verification

From the repository root on Windows, with Java 21:

```powershell
.\gradlew.bat test --no-daemon --gradle-user-home .gradle-user-home
.\gradlew.bat bootJar --no-daemon --gradle-user-home .gradle-user-home
```

For only the Reader HTTP tests, add `--tests '*ReaderStatsTest'` to the test command.
Tests use a mocked count store and the actual Spring security configuration, including a signed JWT test; no containers are needed.
Fixed dates in HTTP fixtures test serialization only. Proof's separate store contract must test actual UTC windows and zero-filling.

Verification on 7 November 2026: 68 Kotlin tests passed, including 20 Reader cases; `bootJar` succeeded; five script tests passed; the TypeScript/Vite production build succeeded. The script tests simulate API responses, so they do not claim a live stack demo.

```powershell
python -m unittest discover -s scripts -p test_reader_demo.py -v
cd frontend
npm ci
npm run build
```

## Integration contract

All count types live in `ie.ul.cs4297.linklab.counts`.
Store replaces `PendingDailyClickCounts` with exactly one real Spring bean implementing `DailyClickCounts`; do not leave both beans registered.
The placeholder is deliberately not an in-memory implementation: a known link's stats returns 501 until Store is ready.
Reader never calls `record`; Writer owns that path and must pass the click's event time rather than consumer time.
The existing `LinkClickedEvent.clickedAt` already contains event time, but the supplied consumer currently discards it.
The proposed key is `(code, UTC day)`; confirm this proposal and the store choice with the team.
Writer also edits `LinkController.kt` at the redirect publish site; Reader's edit is confined to stats and its constructor dependency.
Proof can use the provided interface directly.

## Demo setup after a restart

Start the supplied application stack first, using the existing README. The script does not start containers.
Run this single command from the repository root:

```powershell
python scripts/reader-demo.py --base-url http://localhost:8080
```

It prompts for a demo password, registers an admin using the supplied starter's role field (or logs in after a 409), creates a fresh link, sends three redirects without following their destinations, then polls the three-day breakdown.
The JWT stays in process memory and is never printed or saved. Re-run the command after `create-drop` removes users/links on restart.
Use the same password when the user survives a restart; alternatively provide an existing admin JWT through `LINKLAB_ADMIN_TOKEN`.
For unattended local setup, use `LINKLAB_DEMO_PASSWORD`; do not commit credentials.
`--setup-only` creates the link and clicks without requiring finished Store/Writer code.
Exit 0 means success (or setup-only success), 2 means pending Store or counts not yet visible, and 1 means a request/setup failure.
The supplied registration endpoint permits self-assigned admin roles; this is a starter-code limitation, not a production provisioning mechanism.

To obtain an admin token manually for Postman, register/login through `/api/auth/register` or `/api/auth/login` and use the returned `token` as a Bearer token. Registration JSON has `username`, `password` (8+ characters) and `role: "ROLE_ADMIN"`.
The API JWT and the Forgejo `ACCESS_TOKEN` below are different credentials.

## Forgejo secret and pull request

Repository: https://cs4297.skynet.ie/2026/Capstone_11
In Forgejo, create a personal access token with the package-write permission required by the existing pipeline, then add it under repository Settings > Actions > Secrets as `ACCESS_TOKEN`.
Its value must be entered by an authenticated repository member; no value is present in the project and no secret has been configured by this change.
The docker job already references `${{ secrets.ACCESS_TOKEN }}`. The pipeline triggers on pushes to main, not on feature branches.
Open a feature-branch pull request using `docs/reader-pr.md`; merge one at a time after review and check test/build on main.
Each student must leave two comments on specific lines of somebody else's PR, including at least one question. A self-review does not meet the brief.

## Before the freeze and demo

- Team confirms decisions 1 and 2, role allocation and review partners.
- Store and Writer integrate their actual implementations; verify the daily endpoint against real clicks and after a restart.
- The demo laptop owner runs the setup command and checks the ADMIN token.
- David reviews a teammate's PR and submits the required individual declaration on Brightspace.
- Freeze: Monday 9 November 2026, 09:00. Demo: Tuesday 17 November 2026.
- Read the teammates' five-line explanations before the demo: each person explains a slice they did not write.
