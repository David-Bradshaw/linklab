"""Recreate a demo admin, link and redirects using only the Python standard library."""
import argparse
import getpass
import json
import os
import sys
import time
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def request(base, path, token=None, body=None):
    headers = {"Accept": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode()
    req = Request(base + path, data=data, headers=headers)
    try:
        response = build_opener(NoRedirect).open(req, timeout=10)
    except HTTPError as error:
        response = error
    with response:
        raw = response.read().decode()
        try:
            value = json.loads(raw) if raw else None
        except ValueError:
            value = None
        return response.code, value


def require(status, expected, action):
    if status != expected:
        raise RuntimeError(f"{action}: expected HTTP {expected}, got {status}")


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--username", default="reader-demo-admin")
    parser.add_argument("--clicks", type=int, default=3)
    parser.add_argument("--wait", type=float, default=10, help="Seconds to wait for daily counts")
    parser.add_argument("--setup-only", action="store_true", help="Create link and clicks without waiting for Store/Writer")
    args = parser.parse_args(argv)
    base = args.base_url.rstrip("/")
    if urlsplit(base).scheme not in ("http", "https") or not urlsplit(base).netloc:
        parser.error("--base-url must be an HTTP(S) URL")
    if args.clicks < 1 or args.wait <= 0:
        parser.error("--clicks and --wait must be positive")
    token = os.environ.get("LINKLAB_ADMIN_TOKEN")
    if not token:
        password = os.environ.get("LINKLAB_DEMO_PASSWORD") or getpass.getpass("Demo admin password (8+ characters): ")
        if len(password) < 8:
            parser.error("Demo password must contain at least 8 characters")
        status, auth = request(base, "/api/auth/register", body={
            "username": args.username, "password": password, "role": "ROLE_ADMIN"
        })
        if status == 409:
            status, auth = request(base, "/api/auth/login", body={"username": args.username, "password": password})
        require(status, 200, "Admin authentication")
        if not isinstance(auth, dict) or auth.get("role") != "ROLE_ADMIN":
            raise RuntimeError("Demo user is not an admin; choose a different username")
        token = auth["token"]
    status, link = request(base, "/api/links", token, {"url": "https://example.com/capstone-demo"})
    require(status, 201, "Create demo link")
    code = quote(link["code"], safe="")
    stats_path = f"/api/links/{code}/stats?days=3"
    for _ in range(args.clicks):
        status, _ = request(base, f"/{code}")
        require(status, 302, "Send demo click")
    print(f"Created link: {link['code']}; sent {args.clicks} redirects (destinations were not followed).")
    print(f"Stats URL: {base}{stats_path}")
    if args.setup_only:
        print("Setup complete. Count maintenance requires the Store and Writer slices.")
        return 0
    deadline = time.monotonic() + args.wait
    while True:
        status, rows = request(base, stats_path, token)
        if status == 501:
            print("Reader reached the pending Store implementation (HTTP 501). Link and clicks are ready.")
            return 2
        require(status, 200, "Read daily stats")
        if not isinstance(rows, list) or len(rows) != 3:
            raise RuntimeError("Expected three daily rows from the stats endpoint")
        total = sum(row["clicks"] for row in rows)
        if total > args.clicks:
            raise RuntimeError(
                f"Expected {args.clicks} clicks, got {total}; possible duplicate counting"
            )
        if total == args.clicks:
            print(json.dumps(rows, indent=2))
            return 0
        if time.monotonic() >= deadline:
            print("Counts did not reach the sent clicks before the timeout; check Store/Writer.")
            return 2
        time.sleep(0.2)


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (RuntimeError, URLError, KeyError, TypeError, ValueError) as error:
        print(f"Demo failed: {error}", file=sys.stderr)
        sys.exit(1)
