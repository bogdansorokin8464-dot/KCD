#!/usr/bin/env python3
"""Publishes build logs and screenshots as check runs, so they can be read back through the GitHub API.

Log and artifact storage is not reachable from every place, the checks API is.
Usage: report.py log <name> <file>...   |   report.py files <file>...
"""
import base64
import json
import os
import re
import subprocess
import sys

LIMIT = 65000
INTERESTING = re.compile(
    r"error:|warning: \[removal\]|What went wrong|Execution failed|FAILURE:|Caused by|Could not|symbol:|location:|"
    r"^\s+\^|Exception|/ERROR\]|/FATAL\]|GameTest|passed|failed|zimovka", re.IGNORECASE)


def post(name, title, text):
    body = {
        "name": name,
        "head_sha": os.environ["HEAD_SHA"],
        "status": "completed",
        "conclusion": "neutral",
        "output": {"title": title, "summary": title, "text": text},
    }
    subprocess.run(["gh", "api", f"repos/{os.environ['GITHUB_REPOSITORY']}/check-runs", "--input", "-"],
                   input=json.dumps(body), text=True, check=True, stdout=subprocess.DEVNULL)


def report_log(name, paths):
    lines = []
    for path in paths:
        if os.path.exists(path):
            lines.append(f"===== {path} =====")
            with open(path, encoding="utf-8", errors="replace") as handle:
                lines.extend(handle.read().splitlines())
    interesting = [line[:400] for line in lines if INTERESTING.search(line)]
    text = "\n".join(interesting)[:LIMIT // 2] + "\n\n===== tail =====\n" + "\n".join(l[:400] for l in lines[-200:])[-LIMIT // 2:]
    post(name, name, "```\n" + text[:LIMIT] + "\n```")


def report_files(paths):
    for path in paths:
        with open(path, "rb") as handle:
            data = base64.b64encode(handle.read()).decode()
        parts = [data[i:i + LIMIT] for i in range(0, len(data), LIMIT)]
        for index, part in enumerate(parts, start=1):
            post(f"file:{os.path.basename(path)}:{index}/{len(parts)}", os.path.basename(path), part)


if __name__ == "__main__":
    if sys.argv[1] == "log":
        report_log(sys.argv[2], sys.argv[3:])
    else:
        report_files(sys.argv[2:])
