#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Deletes one version (0.1.<run>) from every Maven package this repository publishes to GitHub Packages.

The publish job runs it before each attempt. A publication cut short (a Maven Central error while building a later
target, a PUT that GitHub Packages accepted but answered too late, so that Gradle sent it again) leaves part of the
version on the registry, and GitHub Packages answers 409 Conflict to any file sent twice: a rerun, or Gradle's own
retry, can then never complete the version. Nothing consumes a version before its publish job is green (the consumers
pin the run of a green Build), so a partial one is removed and sent again whole.

Usage: drop_partial_version.py <version>          GITHUB_TOKEN, GITHUB_REPOSITORY (owner/repo) from the job
       drop_partial_version.py --self-test
"""

import json
import os
import sys
import urllib.error
import urllib.request

API = "https://api.github.com"


def request(token, method, path):
    """One call to the REST API: (status, decoded JSON or None)."""
    req = urllib.request.Request(
        API + path,
        method=method,
        headers={
            "Authorization": f"Bearer {token}",
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=30) as response:
            body = response.read()
            return response.status, json.loads(body) if body else None
    except urllib.error.HTTPError as error:
        return error.code, None


def pages(call, path):
    """Every item of a paginated list (100 per page)."""
    page = 1
    while True:
        status, items = call("GET", f"{path}{'&' if '?' in path else '?'}per_page=100&page={page}")
        if status == 404:
            return
        if status != 200:
            raise RuntimeError(f"GET {path} answered {status}")
        yield from items
        if len(items) < 100:
            return
        page += 1


def drop(call, owner, repo, version, log=print):
    """Deletes `version` from each Maven package of owner/repo; returns how many versions were deleted."""
    dropped = 0
    for package in pages(call, f"/orgs/{owner}/packages?package_type=maven"):
        if (package.get("repository") or {}).get("name") != repo:
            continue
        name = package["name"]
        for item in pages(call, f"/orgs/{owner}/packages/maven/{name}/versions"):
            if item.get("name") != version:
                continue
            status, _ = call("DELETE", f"/orgs/{owner}/packages/maven/{name}/versions/{item['id']}")
            if status not in (204, 404):
                raise RuntimeError(f"DELETE {name} {version} answered {status}")
            log(f"Removed the partial {name} {version}.")
            dropped += 1
    return dropped


def self_test():
    packages = [
        {"name": "run.ostrom.ostrom-api-jvm", "repository": {"name": "ostrom-core"}},
        {"name": "run.ostrom.ostrom-api", "repository": {"name": "ostrom-core"}},
        {"name": "other.package", "repository": {"name": "ostrom-server"}},
    ]
    versions = {
        "run.ostrom.ostrom-api-jvm": [{"id": 1, "name": "0.1.7"}, {"id": 2, "name": "0.1.6"}],
        "run.ostrom.ostrom-api": [{"id": 3, "name": "0.1.6"}],
        "other.package": [{"id": 4, "name": "0.1.7"}],
    }
    deleted = []

    def call(method, path):
        if method == "DELETE":
            deleted.append(path)
            return 204, None
        if "page=1" not in path:
            return 200, []
        if path.startswith("/orgs/acme/packages?"):
            return 200, packages
        name = path.split("/maven/")[1].split("/")[0]
        return 200, versions[name]

    assert drop(call, "acme", "ostrom-core", "0.1.7", log=lambda _: None) == 1
    assert deleted == ["/orgs/acme/packages/maven/run.ostrom.ostrom-api-jvm/versions/1"], deleted
    assert drop(call, "acme", "ostrom-core", "0.1.9", log=lambda _: None) == 0

    def failing(method, path):
        return (500, None) if method == "DELETE" else call(method, path)

    try:
        drop(failing, "acme", "ostrom-core", "0.1.7", log=lambda _: None)
        raise AssertionError("a failed DELETE must fail the step")
    except RuntimeError:
        pass
    print("drop_partial_version.py: self-test passed")
    return 0


def main(argv):
    if argv == ["--self-test"]:
        return self_test()
    if len(argv) != 1:
        print(__doc__, file=sys.stderr)
        return 64
    token = os.environ["GITHUB_TOKEN"]
    owner, repo = os.environ["GITHUB_REPOSITORY"].split("/", 1)
    dropped = drop(lambda method, path: request(token, method, path), owner, repo, argv[0])
    print(f"{dropped} partial package version(s) of {argv[0]} removed." if dropped else f"Nothing of {argv[0]} to remove.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
