#!/usr/bin/env python3
"""Supervise an already-authorized disposable server; no assembly or authorization."""
import argparse
import os
from pathlib import Path
import re
import signal
import subprocess
import time
from smoke_hang_diagnostics import StartupDiagnostics

# Only explicit terminal messages from the native loggers, not generic ERROR,
# optional mixin warnings, or exception names in a recoverable stack trace.
PREFIX = rb"^\[\d\d:\d\d:\d\d\] "
FATAL = tuple(re.compile(PREFIX + p) for p in (
    rb"\[[^\]]+/FATAL\] \[mixin/\]: Mixin apply for mod .+ failed ",
    rb"\[main/FATAL\] \[ne\.ne\.fm\.ModLoader/LOADING\]: Failed to wait for future .+, [1-9][0-9]* errors? found",
    rb"\[main/ERROR\] \[minecraft/Main\]: Failed to start the minecraft server(?:\s|$)",
    rb"\[Server thread/ERROR\] \[minecraft/MinecraftServer\]: Encountered an unexpected exception(?:\s|$)",
))
READY = re.compile(PREFIX + rb"\[Server thread/INFO\] \[minecraft/(?:DedicatedServer|MinecraftServer)\]: Done \([0-9.,]+s\)!")
STOPPING = re.compile(PREFIX + rb"\[Server thread/INFO\] \[minecraft/(?:DedicatedServer|MinecraftServer)\]: Stopping server(?:\s|$)")
LINE_LIMIT = 8192
# Native server-thread responses gate the item probe and post-save wait.
PROGRESS = re.compile(PREFIX + rb"\[Server thread/INFO\] \[minecraft/MinecraftServer\]: "
                      rb"(No chunks were marked for force loading|Marked chunk .+ for force loading|"
                      rb"Summoned new Stone|Stopping the server|Stopping server|Saving worlds|"
                      rb"ThreadedAnvilChunkStorage: All dimensions are saved)\s*$")


class LogScan:
    """Incremental bounded line prefixes; retain original bytes in server.log."""
    def __init__(self):
        self.pending = b""
        self.ready = False
        self.stopping = False
        self.saved = False
        self.fatal = None
        self.last_server_thread = ""
        self.ready_at = None
        self.observed = set()

    def trace(self, event):
        print(f"Smoke +{time.monotonic() - self.ready_at:.3f}s after Done: {event}", flush=True)

    def line(self, line):
        if re.match(PREFIX + rb"\[Server thread/", line):
            self.last_server_thread = line[:500].decode("utf-8", errors="replace")
        if self.fatal is None and any(p.search(line) for p in FATAL):
            self.fatal = line[:500].decode("utf-8", errors="replace")
        if not self.ready and READY.search(line):
            self.ready = True
            self.ready_at = time.monotonic()
            self.trace("ready")
        if self.ready and (match := PROGRESS.match(line)):
            # Collapse varying chunk coordinates to a single bounded event.
            event = match[1].decode("utf-8", errors="replace")
            if self.stopping and event == "ThreadedAnvilChunkStorage: All dimensions are saved":
                self.saved = True
            if event.startswith("Marked chunk "):
                event = "Marked chunk for force loading"
            if event not in self.observed:
                self.observed.add(event)
                self.trace("observed " + event)
        self.stopping |= bool(STOPPING.search(line))

    def feed(self, data, final=False):
        parts = data.split(b"\n")
        self.pending = (self.pending + parts[0])[:LINE_LIMIT]
        for part in parts[1:]:
            self.line(self.pending)
            self.pending = part[:LINE_LIMIT]
        if final and self.pending:
            self.line(self.pending)
            self.pending = b""

    def read(self, reader, final=False):
        # Limit work per poll even if a misbehaving mod floods stdout.
        for _ in range(16):
            chunk = reader.read(65536)
            if not chunk:
                if final:
                    self.feed(b"", final=True)
                return True
            self.feed(chunk)
        return False


def group_exists(pid):
    try:
        os.killpg(pid, 0)
    except ProcessLookupError:
        return False
    return True


def terminate_group(proc, grace):
    """Reap the launcher and kill any remaining JVM in its private group."""
    for sig, duration in ((signal.SIGTERM, grace), (signal.SIGKILL, grace)):
        try:
            os.killpg(proc.pid, sig)
        except ProcessLookupError:
            break
        deadline = time.monotonic() + duration
        while time.monotonic() < deadline:
            proc.poll()
            if not group_exists(proc.pid):
                break
            time.sleep(0.05)
        if not group_exists(proc.pid):
            break
    proc.wait(timeout=grace)


def supervise(command, log, startup_timeout, item_tick=False, *, tick_seconds=5,
              shutdown_timeout=60, exit_timeout=300, fatal_grace=1, kill_grace=2, poll=0.1):
    if min(startup_timeout, shutdown_timeout, exit_timeout, kill_grace, poll) <= 0 or min(tick_seconds, fatal_grace) < 0:
        raise ValueError("invalid smoke timing")
    scan = LogScan()
    with log.open("wb") as writer, log.open("rb") as reader:
        proc = subprocess.Popen(command, stdin=subprocess.PIPE, stdout=writer,
                                stderr=subprocess.STDOUT, start_new_session=True, bufsize=0)
        startup_start = time.monotonic()
        startup_deadline = startup_start + startup_timeout
        diagnostics = StartupDiagnostics(log.parent / "diagnostics" / "startup-hang", proc.pid,
                                         startup_start, startup_deadline)
        probe_sent = False
        stop_at = None
        shutdown_deadline = None
        saved_at = None
        try:
            def send(data, label):
                try:
                    proc.stdin.write(data)
                    proc.stdin.flush()
                    scan.trace("wrote " + label)
                    return True
                except BrokenPipeError:
                    scan.trace("broken pipe writing " + label)
                    return False

            while True:
                status = proc.poll()
                exhausted = scan.read(reader, final=status is not None)
                now = time.monotonic()
                if scan.fatal:
                    print("FAIL: terminal server log: " + scan.fatal, flush=True)
                    # Allow a short stack-trace flush, never the full smoke timeout.
                    if status is None:
                        time.sleep(fatal_grace)
                    return 1
                if scan.stopping and shutdown_deadline is None:
                    print("FAIL: server stopped before requested shutdown", flush=True)
                    return 1
                if status is not None:
                    if group_exists(proc.pid):
                        print("FAIL: launcher exited with surviving server processes", flush=True)
                        return 1
                    if not exhausted:
                        continue
                    if status == 0 and shutdown_deadline is not None and scan.stopping:
                        if saved_at is not None:
                            scan.trace(f"clean exit {now - saved_at:.3f}s after save")
                        return 0
                    print(f"FAIL: launcher exited {status} before verified clean shutdown", flush=True)
                    return status if status > 0 else 1
                if stop_at is None:
                    if now >= startup_deadline:
                        if probe_sent:
                            scan.trace("FAIL: server command deadline expired waiting for Stone, last server thread line: "
                                       + scan.last_server_thread)
                        else:
                            print("FAIL: server startup deadline expired", flush=True)
                        return 124
                    # Done precedes server-started callbacks and first-tick functions.
                    # Command processing still belongs to the original startup budget.
                    if scan.ready and not item_tick:
                        stop_at = now
                    elif probe_sent:
                        if "Summoned new Stone" in scan.observed:
                            stop_at = now + tick_seconds
                    elif scan.ready and exhausted and not scan.pending:
                        # Arm at a complete log boundary. Discard any earlier summon.
                        diagnostics.close()
                        scan.observed.discard("Summoned new Stone")
                        if not send(b'forceload add 0 0\nsummon minecraft:item 0 128 0 {Item:{id:"minecraft:stone",count:1}}\n',
                                    "forceload + summon"):
                            return 1
                        probe_sent = True
                        diagnostics = StartupDiagnostics(
                            log.parent / "diagnostics" / "command-hang", proc.pid,
                            now, startup_deadline, first=12, interval=20, phase="command")
                if stop_at is not None and now >= stop_at and shutdown_deadline is None:
                    diagnostics.close()
                    if not send(b"stop\n", "stop"):
                        return 1
                    now = time.monotonic()
                    shutdown_deadline = now + shutdown_timeout
                    diagnostics = StartupDiagnostics(
                        log.parent / "diagnostics" / "shutdown-hang", proc.pid,
                        now, shutdown_deadline, first=12, interval=20, phase="shutdown")
                if shutdown_deadline is not None and now >= shutdown_deadline:
                    scan.trace("deadline expired, last server thread line: " + scan.last_server_thread)
                    phase = "shutdown" if saved_at is None else "post-save"
                    print(f"FAIL: server {phase} deadline expired", flush=True)
                    return 124
                # Non-daemon structure placement workers can outlive the server
                # thread (#1067). Only a completed save earns one bounded wait.
                if scan.saved and saved_at is None:
                    saved_at = now
                    shutdown_deadline = now + exit_timeout
                    scan.trace(f"waiting up to {exit_timeout:g}s for JVM exit after save")
                    diagnostics.close()
                    diagnostics = StartupDiagnostics(
                        log.parent / "diagnostics" / "post-save-hang", proc.pid,
                        now, shutdown_deadline, first=5, interval=45, phase="post-save")
                diagnostics.tick(now, scan.last_server_thread)
                time.sleep(poll)
        finally:
            # Also covers interruption and exceptions; no FIFO or background watcher.
            try:
                diagnostics.close()
            finally:
                try:
                    if group_exists(proc.pid):
                        terminate_group(proc, kill_grace)
                    else:
                        proc.wait(timeout=kill_grace)
                finally:
                    proc.stdin.close()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--log", type=Path, required=True)
    parser.add_argument("--startup-timeout", type=int, required=True)
    parser.add_argument("--item-tick", action="store_true")
    parser.add_argument("command", nargs=argparse.REMAINDER)
    args = parser.parse_args()
    command = args.command[1:] if args.command[:1] == ["--"] else args.command
    if not command:
        parser.error("missing server command")
    def interrupted(signum, _frame):
        raise SystemExit(128 + signum)
    signal.signal(signal.SIGTERM, interrupted)
    signal.signal(signal.SIGINT, interrupted)
    return supervise(command, args.log, args.startup_timeout, args.item_tick)


if __name__ == "__main__":
    raise SystemExit(main())
