"""Offline subprocess fixtures: never start a game or download a mod."""
from pathlib import Path
import sys
import tempfile
import time
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from supervise_smoke import LogScan, supervise

READY = '[01:50:14] [Server thread/INFO] [minecraft/DedicatedServer]: Done (4.123s)! For help, type "help"'
# Exact terminal line from TMM smoke 47731094182, artifact 16022127858.
FATAL = '[01:50:15] [Server thread/FATAL] [mixin/]: Mixin apply for mod tyr_progression failed tmm_transformations.mixins.json:JawrVampireFoodPenaltyMixin from mod tyr_progression -> dev.sterner.witchery.feature.affliction.vampire.VampireEvents: org.spongepowered.asm.mixin.injection.throwables.InvalidInjectionException non-static callback method dev/sterner/witchery/feature/affliction/vampire/VampireEvents::tmm$approvedFoodWithoutPenalty targets a static method which is not supported'
STOPPING = "[01:50:16] [Server thread/INFO] [minecraft/MinecraftServer]: Stopping server"
WARN = '[01:50:14] [main/ERROR] [mixin/]: Optional mixin target not found; InvalidInjectionException'


class SmokeSupervisorTest(unittest.TestCase):
    def run_fake(self, source, *, timeout=3, item_tick=False, shutdown=0.5):
        with tempfile.TemporaryDirectory() as tmp:
            log = Path(tmp) / "server.log"
            start = time.monotonic()
            status = supervise([sys.executable, "-u", "-c", source], log, timeout,
                               item_tick, tick_seconds=0.1, shutdown_timeout=shutdown,
                               fatal_grace=0.1, kill_grace=0.2, poll=0.02)
            return status, log.read_text(), time.monotonic() - start

    def test_actual_fatal_aborts_hung_server_and_preserves_log(self):
        status, log, elapsed = self.run_fake(f"import time; print({FATAL!r}); print('retained stack trace'); time.sleep(60)", timeout=15)
        self.assertNotEqual(status, 0)
        self.assertLess(elapsed, 5)
        self.assertIn(FATAL, log)
        self.assertIn('retained stack trace', log)

    def test_clean_ready_warn_and_item_commands(self):
        source = f'''import sys
print({WARN!r})
print({READY!r})
for line in sys.stdin:
    print(line.strip())
    if line.strip() == 'stop':
        print({STOPPING!r})
        break
'''
        status, log, _ = self.run_fake(source, item_tick=True)
        self.assertEqual(status, 0)
        self.assertIn('forceload add 0 0', log)
        self.assertIn('summon minecraft:item', log)
        self.assertIn('stop', log)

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
