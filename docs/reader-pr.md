# Add ADMIN-only daily click stats reader

The stats endpoint previously returned a lifetime-total object. It now accepts `days` (default 7), rejects values outside 1..90 or malformed input with 400, returns 404 for unknown links, and delegates the ordered daily response to `DailyClickCounts`.

ADMIN-only access is retained. The admin page and Postman stats checks use the new array response. A demo setup command recreates an admin, link and three clicks after a restart, and decision 2 plus the Reader explanation are documented.

The count interface and explicit pending bean allow Reader to be tested independently. Store must replace the pending bean; Writer must maintain it. This PR does not implement the other slices or claim an integrated live demo.

Validation on 7 November 2026: all 68 Kotlin tests passed (20 Reader cases), all five demo-script tests passed, `bootJar` succeeded, and the TypeScript/Vite production build succeeded. Postman JSON parses and `git diff --check` passes. The frontend dependency lockfile records the versions used for this build.

A live stack demo has not been verified: Docker is not running, the real count store and writer are pending, and the Forgejo publishing secret still requires confirmation/configuration by a repository member.
