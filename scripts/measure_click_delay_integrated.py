"""Measure approximate redirect-to-daily-count visibility in the CS4297 LinkLab app.

Requires a RUNNING integrated Writer + Store + Reader application and Kafka/MySQL.
Creates a fresh admin demo link, sends three separate redirects, and polls the
ADMIN-only ?days=1 endpoint until each click appears. Uses Python stdlib only.

Example:
    py measure_click_delay_integrated.py
    py measure_click_delay_integrated.py --base-url http://localhost:8080

Set LINKLAB_ADMIN_TOKEN to an existing admin JWT to avoid logging in, or provide
an admin password when prompted. Nothing is pushed or changed in Git.
"""

import argparse
import getpass
import json
import os
import statistics
import sys
import time
from urllib.error import HTTPError, URLError
from urllib.parse import quote
from urllib.request import HTTPRedirectHandler, Request, build_opener


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


HTTP = build_opener(NoRedirect())


def request(base, path, *, token=None, body=None):
    headers = {"Accept": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    data = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode("utf-8")
    req = Request(base + path, headers=headers, data=data)
    try:
        try:
            response = HTTP.open(req, timeout=10)
        except HTTPError as error:
            response = error  # Includes the expected HTTP 302 redirect.
        with response:
            status = response.code
            raw = response.read()
    except URLError as error:
        raise RuntimeError(f"Cannot reach {base}: {error.reason}") from error

    try:
        payload = json.loads(raw) if raw else None
    except ValueError:
        payload = None
    return status, payload


def expect(status, target, operation):
    if status != target:
        hint = " (check Store, Writer, Reader and any duplicate Spring beans)" if status in (500, 501) else ""
        raise RuntimeError(f"{operation}: expected HTTP {target}, received HTTP {status}{hint}")


def get_token(base, username):
    existing = os.environ.get("LINKLAB_ADMIN_TOKEN")
    if existing:
        return existing
    password = os.environ.get("LINKLAB_DEMO_PASSWORD") or getpass.getpass("Demo admin password (at least 8 chars): ")
    if len(password) < 8:
        raise RuntimeError("Demo password must be at least 8 characters")
    status, auth = request(base, "/api/auth/register", body={
        "username": username, "password": password, "role": "ROLE_ADMIN"
    })
    if status == 409:
        status, auth = request(base, "/api/auth/login", body={
            "username": username, "password": password
        })
    expect(status, 200, "Admin register/login")
    if not isinstance(auth, dict) or auth.get("role") != "ROLE_ADMIN" or not auth.get("token"):
        raise RuntimeError("Demo login did not return an ADMIN token; try another demo username")
    return auth["token"]


def count_today(base, code, token):
    status, rows = request(base, f"/api/links/{quote(code, safe='')}/stats?days=1", token=token)
    expect(status, 200, "Read daily statistics")
    if not isinstance(rows, list) or len(rows) != 1 or not isinstance(rows[0], dict):
        raise RuntimeError(f"Unexpected Reader stats response (expected one day): {rows!r}")
    clicks = rows[0].get("clicks")
    if type(clicks) is not int or clicks < 0:
        raise RuntimeError(f"Unexpected click count: {clicks!r}")
    return clicks


def measure_one(base, code, token, interval, timeout):
    before = count_today(base, code, token)
    # Monotonic timer starts immediately before issuing the redirect request.
    started = time.perf_counter()
    status, _ = request(base, f"/{quote(code, safe='')}")
    expect(status, 302, "Click shortened link")
    deadline = started + timeout
    while True:
        current = count_today(base, code, token)
        if current > before:
            elapsed_ms = (time.perf_counter() - started) * 1000
            return elapsed_ms, before, current
        if time.perf_counter() > deadline:
            raise RuntimeError(
                f"Timed out after {timeout:g}s without count incrementing above {before}. "
                "The service may be using a pending TODO store, or Kafka/Writer is not updating counts."
            )
        time.sleep(interval)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--username", default="writer-delay-admin")
    parser.add_argument("--samples", type=int, default=3)
    parser.add_argument("--interval", type=float, default=0.1, help="Poll interval, seconds")
    parser.add_argument("--timeout", type=float, default=10.0, help="Timeout per click, seconds")
    args = parser.parse_args()
    if args.samples < 1 or args.interval <= 0 or args.timeout <= 0:
        parser.error("--samples must be >= 1 and --interval/--timeout must be > 0")
    base = args.base_url.rstrip("/")
    if not base.startswith(("http://", "https://")):
        parser.error("--base-url must start with http:// or https://")

    token = get_token(base, args.username)
    status, link = request(base, "/api/links", token=token,
                           body={"url": "https://example.com/capstone-writer-delay"})
    expect(status, 201, "Create a fresh shortened link")
    if not isinstance(link, dict) or not link.get("code"):
        raise RuntimeError(f"Missing code in new link: {link!r}")
    code = link["code"]
    print(f"Testing new link code: {code} (only this script should click it)")
    print(f"Polling stats every {args.interval*1000:g} ms; measuring until count increases.\n")
    measurements = []
    for i in range(1, args.samples + 1):
        ms, before, after = measure_one(base, code, token, args.interval, args.timeout)
        measurements.append(ms)
        print(f"Click {i}: {ms:.0f} ms (today's count {before} -> {after})")
        if after != before + 1:
            print("  Warning: count rose by more than 1 (another click or duplicate event may have occurred).")
    print(f"\nAverage observed delay: {statistics.mean(measurements):.0f} ms")
    print(f"Minimum: {min(measurements):.0f} ms; maximum: {max(measurements):.0f} ms")
    print("These are approximate visibility times, including HTTP and polling overhead, not Kafka lag.")
    print("Send these values and the measurement method to your Proof teammate.")


if __name__ == "__main__":
    try:
        main()
    except (RuntimeError, OSError, KeyError, TypeError, ValueError) as error:
        sys.exit(f"Measurement failed: {error}")
