"""Offline subprocess fixtures: never start a game or download a mod."""
from contextlib import redirect_stdout
from io import StringIO
import json
from pathlib import Path
import sys
import tempfile
import time
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from supervise_smoke import LogScan, supervise
from smoke_hang_diagnostics import StartupDiagnostics

READY = '[01:50:14] [Server thread/INFO] [minecraft/DedicatedServer]: Done (4.123s)! For help, type "help"'
# Exact terminal line from TMM smoke 47731094182, artifact 16022127858.
FATAL = '[01:50:15] [Server thread/FATAL] [mixin/]: Mixin apply for mod tyr_progression failed tmm_transformations.mixins.json:JawrVampireFoodPenaltyMixin from mod tyr_progression -> dev.sterner.witchery.feature.affliction.vampire.VampireEvents: org.spongepowered.asm.mixin.injection.throwables.InvalidInjectionException non-static callback method dev/sterner/witchery/feature/affliction/vampire/VampireEvents::tmm$approvedFoodWithoutPenalty targets a static method which is not supported'
STOPPING = "[01:50:16] [Server thread/INFO] [minecraft/MinecraftServer]: Stopping server"
SAVED = "[01:50:17] [Server thread/INFO] [minecraft/MinecraftServer]: ThreadedAnvilChunkStorage: All dimensions are saved"
SUMMONED = "[01:50:15] [Server thread/INFO] [minecraft/MinecraftServer]: Summoned new Stone"
WARN = '[01:50:14] [main/ERROR] [mixin/]: Optional mixin target not found; InvalidInjectionException'


class SmokeSupervisorTest(unittest.TestCase):
    def run_fake(self, source, *, timeout=3, item_tick=False, shutdown=0.5, **options):
        with tempfile.TemporaryDirectory() as tmp:
            log = Path(tmp) / "server.log"
            start = time.monotonic()
            status = supervise([sys.executable, "-u", "-c", source], log, timeout,
                               item_tick, tick_seconds=0.1, shutdown_timeout=shutdown,
                               fatal_grace=0.1, kill_grace=0.2, poll=0.02, **options)
            return status, log.read_text(), time.monotonic() - start

    def test_actual_fatal_aborts_hung_server_and_preserves_log(self):
        status, log, elapsed = self.run_fake(f"import time; print({FATAL!r}); print('retained stack trace'); time.sleep(60)", timeout=15)
        self.assertNotEqual(status, 0)
        self.assertLess(elapsed, 5)
        self.assertIn(FATAL, log)
        self.assertIn('retained stack trace', log)

    def test_slow_first_tick_gets_full_item_interval_and_clean_shutdown(self):
        # Acknowledgment takes longer than the entire shutdown allowance.
        source = f'''import sys,time
print({WARN!r})
print({READY!r})
for line in sys.stdin:
    print(line.strip())
    if line.startswith('summon'):
        time.sleep(0.6)
        start = time.monotonic()
        print({SUMMONED!r})
    if line.strip() == 'stop':
        print('interval=', time.monotonic() - start)
        print({STOPPING!r})
        break
'''
        status, log, _ = self.run_fake(source, item_tick=True, shutdown=0.3)
        self.assertEqual(status, 0)
        self.assertGreaterEqual(float(log.split('interval=')[1].splitlines()[0]), 0.095)
        self.assertEqual(log.count('forceload add 0 0'), 1)
        self.assertEqual(log.count('summon minecraft:item'), 1)
        self.assertEqual(log.splitlines().count('stop'), 1)

    def test_stale_or_non_native_confirmation_cannot_release_stop(self):
        source = f'''import sys
print({READY!r} + '\\n' + {SUMMONED!r})
for line in sys.stdin:
    if line.startswith('summon'):
        print('summon received')
        print({SUMMONED.replace("minecraft/MinecraftServer", "example/mod")!r})
        print({SUMMONED!r} + ' (unrelated)')
    if line.strip() == 'stop':
        print({STOPPING!r})
        break
'''
        status, log, _ = self.run_fake(source, item_tick=True, timeout=0.6)
        self.assertIn('summon received', log)
        self.assertNotIn(STOPPING, log)
        self.assertEqual(status, 124)

    def test_loader_only_stops_without_item_probe(self):
        source = f"import sys; print({READY!r}); assert sys.stdin.readline().strip() == 'stop'; print({STOPPING!r})"
        self.assertEqual(self.run_fake(source)[0], 0)

    def test_unsolicited_clean_stop_during_item_interval_fails(self):
        source = f'''import sys
print({READY!r})
for line in sys.stdin:
    if line.startswith('summon'):
        print({SUMMONED!r})
        print({STOPPING!r})
        break
'''
        self.assertEqual(self.run_fake(source, item_tick=True)[0], 1)

    def test_fatal_while_awaiting_summon_does_not_wait_for_deadline(self):
        source = f"import sys,time; print({READY!r}); sys.stdin.readline(); print({FATAL!r}); time.sleep(60)"
        status, _, elapsed = self.run_fake(source, item_tick=True, timeout=15)
        self.assertEqual(status, 1)
        self.assertLess(elapsed, 5)

    def test_fatal_after_ready_is_failure_even_if_exit_zero(self):
        source = f"import sys; print({READY!r}); sys.stdin.readline(); print({FATAL!r})"
        status, _, _ = self.run_fake(source)
        self.assertNotEqual(status, 0)

    def test_ready_without_clean_stop_does_not_pass(self):
        status, _, _ = self.run_fake(f"print({READY!r})")
        self.assertNotEqual(status, 0)

    def test_genuine_hang_retains_timeout(self):
        status, _, _ = self.run_fake('import time; time.sleep(60)', timeout=0.3)
        self.assertEqual(status, 124)

    def test_ready_but_shutdown_hangs(self):
        status, _, _ = self.run_fake(f"import time; print({READY!r}); time.sleep(60)", shutdown=0.3)
        self.assertEqual(status, 124)

    def test_worldgen_can_finish_after_save(self):
        source = f"""import time
print({READY!r})
assert input() == 'stop'
print({STOPPING!r})
time.sleep(0.15)
print({SAVED!r})
time.sleep(0.45)
"""
        self.assertEqual(self.run_fake(source, shutdown=0.35)[0], 0)

    def test_stale_or_unrelated_save_cannot_extend_shutdown(self):
        source = f"""import time
print({READY!r})
assert input() == 'stop'
print({SAVED!r})
print({STOPPING!r})
print({SAVED.replace('minecraft/MinecraftServer', 'example/mod')!r})
print({SAVED!r} + ' (unrelated)')
time.sleep(0.65)
"""
        self.assertEqual(self.run_fake(source, shutdown=0.25)[0], 124)

    def test_save_never_masks_fatal_or_failed_exit(self):
        for end in (f"print({FATAL!r})", "raise SystemExit(3)"):
            with self.subTest(end=end):
                source = f"print({READY!r}); input(); print({STOPPING!r}); print({SAVED!r}); {end}"
                self.assertNotEqual(self.run_fake(source)[0], 0)

    def test_repeated_save_cannot_renew_exit_deadline(self):
        source = f"""import time
print({READY!r})
assert input() == 'stop'
print({STOPPING!r})
for _ in range(16):
    print({SAVED!r})
    time.sleep(0.05)
"""
        trace = StringIO()
        with redirect_stdout(trace):
            status, _, _ = self.run_fake(source, shutdown=0.2, exit_timeout=0.4)
        self.assertEqual(status, 124)
        self.assertIn("post-save deadline expired", trace.getvalue())

    def test_shutdown_evidence_before_and_after_stop_acknowledgement(self):
        # Speed up sampling to exercise each phase in a disposable process.
        def sampler(directory, group, start, deadline, **options):
            if options.get("phase") in ("command", "shutdown", "post-save"):
                options.update(first=0.15, attach_timeout=0.05)
            return StartupDiagnostics(directory, group, start, deadline, **options)

        for phase, last in (("command", "Done ("), ("shutdown", "Saving worlds"),
                            ("post-save", "All dimensions are saved")):
            with self.subTest(phase=phase), tempfile.TemporaryDirectory() as tmp:
                log = Path(tmp) / "server.log"
                source = f"import sys,time; print({READY!r})\n"
                saving = phase != "command"
                if saving:
                    source += f"""for line in sys.stdin:
    if line.startswith('summon'):
        print({SUMMONED!r})
    if line.strip() == 'stop':
        print({STOPPING!r})
        print('[01:50:17] [Server thread/INFO] [minecraft/MinecraftServer]: Saving worlds')
        break
"""
                if phase == "post-save":
                    source += f"print({SAVED!r})\n"
                trace = StringIO()
                with patch("supervise_smoke.StartupDiagnostics", side_effect=sampler), redirect_stdout(trace):
                    status = supervise([sys.executable, "-u", "-c", source + "time.sleep(60)"],
                                       log, 0.8, True, tick_seconds=0.05, shutdown_timeout=0.5,
                                       exit_timeout=0.5, poll=0.01)
                self.assertEqual(status, 124)
                record = json.loads((Path(tmp)/f"diagnostics/{phase}-hang/sample-01.json").read_text())
                self.assertEqual(record["phase"], phase)
                self.assertEqual(record["outcome"], "no_unique_java_process")
                self.assertIn(last, record["last_server_thread_log"])
                output = trace.getvalue()
                self.assertIn("wrote forceload + summon", output)
                self.assertEqual("wrote stop" in output, saving)
                self.assertIn(f"{phase} deadline expired", output)
                self.assertEqual("observed Summoned new Stone" in output, saving)
                self.assertEqual("observed Stopping server" in output, saving)
                self.assertEqual("observed Saving worlds" in output, saving)

    def test_stubborn_descendant_is_killed(self):
        child = "import os,signal,time; signal.signal(signal.SIGTERM,signal.SIG_IGN); print('child='+str(os.getpid()),flush=True); time.sleep(60)"
        source = f'''import subprocess,sys,signal,time
signal.signal(signal.SIGTERM,signal.SIG_IGN)
child = subprocess.Popen([sys.executable,'-u','-c',{child!r}], stdout=subprocess.PIPE, text=True)
print(child.stdout.readline().strip(), flush=True)
print({FATAL!r})
time.sleep(60)
'''
        status, log, elapsed = self.run_fake(source, timeout=15)
        self.assertNotEqual(status, 0)
        self.assertLess(elapsed, 5)
        pid = int(next(line[6:] for line in log.splitlines() if line.startswith('child=')))
        # On Linux an orphan may briefly remain a zombie until PID 1 reaps it;
        # a zombie is not an executing leaked JVM.
        stat = Path(f'/proc/{pid}/stat')
        if stat.exists():
            self.assertEqual(stat.read_text().rsplit(')', 1)[1].split()[0], 'Z')

    def test_split_and_oversized_log_lines(self):
        scan = LogScan()
        scan.feed(b'x' * 100000)
        self.assertLessEqual(len(scan.pending), 8192)
        data = FATAL.encode()
        scan.feed(b'\n' + data[:100])
        self.assertIsNone(scan.fatal)
        scan.feed(data[100:] + b'\n')
        self.assertIsNotNone(scan.fatal)

    def test_explicit_terminal_messages_only(self):
        for line in (
            '[00:12:53] [main/FATAL] [ne.ne.fm.ModLoader/LOADING]: Failed to wait for future Common setup, 1 errors found',
            '[00:12:53] [main/ERROR] [minecraft/Main]: Failed to start the minecraft server',
            '[00:12:53] [Server thread/ERROR] [minecraft/MinecraftServer]: Encountered an unexpected exception',
        ):
            with self.subTest(line=line):
                scan = LogScan(); scan.feed(line.encode(), final=True)
                self.assertIsNotNone(scan.fatal)
        scan = LogScan(); scan.feed((WARN+'\n[main/INFO] Other mod Done (2s)!\n').encode())
        self.assertIsNone(scan.fatal)
        self.assertFalse(scan.ready)


if __name__ == '__main__':
    unittest.main()
