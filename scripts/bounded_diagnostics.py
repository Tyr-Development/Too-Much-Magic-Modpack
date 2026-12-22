#!/usr/bin/env python3
"""Deterministic bounded console diagnostics; detailed output stays on disk."""
import json
from pathlib import Path
import subprocess
import sys

LIMIT = 6144


def bounded_tail(path):
    with path.open("rb") as stream:
        size = stream.seek(0, 2)
        stream.seek(max(0, size - LIMIT))
        data = stream.read(LIMIT)
    safe = "".join(c if c.isprintable() or c in "\n\t" else "?"
                   for c in data.decode("utf-8", errors="replace"))
    prefixed = "\n".join("| " + line for line in safe.split("\n"))
    return "| " + prefixed.encode("utf-8")[-LIMIT:].decode("utf-8", errors="ignore")


def run(log, command):
    log.parent.mkdir(parents=True, exist_ok=True)
    with log.open("wb") as stream:
        try:
            result = subprocess.run(command, stdout=stream, stderr=subprocess.STDOUT, check=False)
            status = result.returncode
            if status < 0:
                status = 128 - status
        except OSError as error:
            stream.write((str(error) + "\n").encode("utf-8", errors="replace"))
            status = 127
    record = {"check": log.stem, "exit": status, "bytes": log.stat().st_size, "log": log.name}
    log.with_suffix(".json").write_text(json.dumps(record, sort_keys=True) + "\n", encoding="utf-8")
    print(f"{log.stem}: exit={status}; diagnostic bytes={record['bytes']}; file={log.name}", flush=True)
    if status:
        print("Bounded failure excerpt (tail; may be truncated):", flush=True)
        print(bounded_tail(log), flush=True)
    return status


if __name__ == "__main__":
    if len(sys.argv) == 3 and sys.argv[1] == "tail":
        print(bounded_tail(Path(sys.argv[2])))
    elif len(sys.argv) >= 5 and sys.argv[1] == "run" and sys.argv[3] == "--":
        raise SystemExit(run(Path(sys.argv[2]), sys.argv[4:]))
    else:
        raise SystemExit("usage: bounded_diagnostics.py tail <log> | run <log> -- <command> [args...]")
