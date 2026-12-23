#!/usr/bin/env python3
"""Bounded Linux/JDK hang diagnostics for the already-authorized QA server.

Never attach to unrelated processes, inspect command lines/environments/heaps,
extend the smoke deadline, or infer runtime acceptance from diagnostics.
"""
from datetime import datetime, timezone
import json
import os
import re
from pathlib import Path
import signal
import subprocess
import sys
import time

MAX_DUMP_BYTES = 4 * 1024 * 1024
MAX_SAMPLES = 8
# The separate diagnostic process has its own session and a hard output cap.
LIMITED_EXEC = ("import os,resource,sys;"
                "resource.setrlimit(resource.RLIMIT_FSIZE,(int(sys.argv[1]),int(sys.argv[1])));"
                "os.execv(sys.argv[2],sys.argv[2:])")


def java_processes(group, proc_root=Path("/proc")):
    """Return only real Java executables in the launcher's private session/group."""
    result = []
    for path in proc_root.iterdir():
        if not path.name.isdecimal():
            continue
        try:
            stat = (path / "stat").read_text().rsplit(")", 1)[1].split()
            if int(stat[2]) != group or int(stat[3]) != group or stat[0] == "Z":
                continue
            exe = Path(os.readlink(path / "exe"))
            if exe.name != "java":
                continue
            result.append({
                "pid": int(path.name), "start_ticks": int(stat[19]),
                "cpu_ticks": int(stat[11]) + int(stat[12]),
                "rss_bytes": int(stat[21]) * os.sysconf("SC_PAGE_SIZE"),
                "clock_ticks_per_second": os.sysconf("SC_CLK_TCK"),
                "state": stat[0], "jcmd": str(exe.with_name("jcmd")),
            })
        except (OSError, ValueError, IndexError):
            # Processes can disappear while reading /proc.
            continue
    return sorted(result, key=lambda row: row["pid"])


def server_excerpt(path):
    """Small navigational summary; the complete dump remains in the artifact."""
    if not path.exists():
        return [], False
    with path.open("rb") as stream:
        lines = stream.read(MAX_DUMP_BYTES).decode("utf-8", errors="replace").splitlines()
    deadlock = any(re.match(r"^Found (?:one|[1-9][0-9]*) Java-level deadlocks?:", line) for line in lines)
    for i, line in enumerate(lines):
        if line.startswith('"Server thread"'):
            return [s[:500] for s in lines[i:i+24]], deadlock
    return [], deadlock


class StartupDiagnostics:
    def __init__(self, directory, group, start, deadline, *,
                 first=90, interval=120, attach_timeout=8, phase="startup"):
        self.phase = phase
        self.directory = directory
        self.group = group
        self.start = start
        self.deadline = deadline
        self.next_sample = start + first
        self.interval = interval
        self.attach_timeout = attach_timeout
        self.final_sample = deadline - attach_timeout - 5
        self.final_taken = False
        self.count = 0
        self.active = None
        self.disabled = False

    def _write_record(self, path, record):
        path.write_text(json.dumps(record, indent=2, sort_keys=True) + "\n", encoding="utf-8")

    def _finish(self, outcome=None):
        proc, path, record_path, record, expires = self.active
        if outcome is not None and proc.poll() is None:
            try:
                os.killpg(proc.pid, signal.SIGKILL)
            except ProcessLookupError:
                pass
        try:
            status = proc.wait(timeout=1)
        except subprocess.TimeoutExpired:
            status = None
            outcome = "diagnostic_process_did_not_exit"
        self.active = None
        with path.open("rb") as stream:
            header = stream.read(8192)
        verified = b"Full thread dump" in header
        record.update(outcome=outcome or ("captured" if status == 0 and verified else
                                          "attach_unverified" if status == 0 else "attach_failed"),
                      exit=status, dump_bytes=path.stat().st_size, native_dump_header=verified)
        record["server_thread"], record["java_deadlock_reported"] = server_excerpt(path)
        self._write_record(record_path, record)
        print(f"{self.phase} diagnostic {record['sample']}: {record['outcome']}; "
              f"PID={record['java']['pid']}; bytes={record['dump_bytes']}", flush=True)

    def _begin(self, now, last_progress):
        self.directory.mkdir(parents=True, exist_ok=True)
        self.count += 1
        stem = self.directory / f"sample-{self.count:02d}"
        path, record_path = stem.with_suffix(".txt"), stem.with_suffix(".json")
        record = {"sample": self.count, "utc": datetime.now(timezone.utc).isoformat(),
                  "phase": self.phase, f"{self.phase}_seconds": round(now - self.start, 2),
                  "last_server_thread_log": last_progress,
                  "outcome": "pending"}
        candidates = java_processes(self.group)
        if len(candidates) != 1:
            record.update(outcome="no_unique_java_process", candidate_pids=[x["pid"] for x in candidates])
            self._write_record(record_path, record)
            print(f"{self.phase} diagnostic {self.count}: no unique Java process", flush=True)
            return
        java = candidates[0]
        record["java"] = {k: v for k, v in java.items() if k != "jcmd"}
        jcmd = Path(java["jcmd"])
        if not jcmd.is_file() or not os.access(jcmd, os.X_OK):
            record["outcome"] = "jcmd_unavailable"
            self._write_record(record_path, record)
            return
        # Recheck PID identity immediately before attachment; never use jcmd -l
        # or attach to a guessed PID outside this dedicated server's session.
        current = java_processes(self.group)
        if len(current) != 1 or any(current[0][k] != java[k] for k in ("pid", "start_ticks", "jcmd")):
            record["outcome"] = "java_identity_changed"
            self._write_record(record_path, record)
            return
        self._write_record(record_path, record)
        try:
            with path.open("wb") as stream:
                proc = subprocess.Popen(
                    [sys.executable, "-c", LIMITED_EXEC, str(MAX_DUMP_BYTES),
                     str(jcmd), str(java["pid"]), "Thread.print", "-l"],
                    stdin=subprocess.DEVNULL, stdout=stream, stderr=subprocess.STDOUT,
                    start_new_session=True)
        except OSError as exc:
            record.update(outcome="launch_failed", error=str(exc)[:250])
            self._write_record(record_path, record)
            return
        self.active = (proc, path, record_path, record, min(now + self.attach_timeout, self.deadline))

    def tick(self, now, last_progress):
        """Poll without waiting on an attach; the supervisor keeps its deadline."""
        if self.disabled:
            return
        try:
            if self.active is not None:
                proc, _, _, _, expires = self.active
                if proc.poll() is not None:
                    self._finish()
                elif now >= expires:
                    self._finish("attach_timeout")
                else:
                    return
            if self.count >= MAX_SAMPLES or now >= self.deadline - self.attach_timeout:
                return
            # Periodic samples despite unrelated log spam. Reserve one last
            # sample near the deadline, even if the normal cadence is later.
            final_due = not self.final_taken and now >= self.final_sample and self.deadline - self.start >= 30
            if final_due or (now >= self.next_sample and self.count < MAX_SAMPLES - 1):
                if final_due:
                    self.final_taken = True
                self.next_sample = now + self.interval
                self._begin(now, last_progress)
        except (OSError, ValueError) as exc:
            self.disabled = True
            print(f"{self.phase} diagnostics unavailable: " + str(exc)[:250], flush=True)

    def close(self):
        if self.active is not None:
            try:
                self._finish(None if self.active[0].poll() is not None else "supervisor_finished")
            except (OSError, ValueError) as exc:
                print(f"{self.phase} diagnostic cleanup: " + str(exc)[:250], flush=True)
