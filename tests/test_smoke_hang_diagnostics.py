"""Offline hang diagnostics; no Minecraft, mod downloads or pack assembly."""
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import time
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from smoke_hang_diagnostics import StartupDiagnostics, java_processes, server_excerpt, LIMITED_EXEC


class StartupDiagnosticsTest(unittest.TestCase):
    def test_private_session_selection(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for pid, group, session, exe, state in (
                (11, 10, 10, "/jdk/bin/java", "S"),
                (12, 10, 20, "/jdk/bin/java", "S"),
                (13, 20, 20, "/jdk/bin/java", "S"),
                (14, 10, 10, "/usr/bin/bash", "S"),
                (15, 10, 10, "/jdk/bin/java", "Z"),
            ):
                d = root / str(pid); d.mkdir()
                stat = [state] + ["0"] * 21
                stat[2], stat[3], stat[11], stat[12], stat[19], stat[21] = map(str, (group,session,5,7,42,3))
                (d/"stat").write_text(f"{pid} (test name) " + " ".join(stat))
                (d/"exe").symlink_to(exe)
            rows = java_processes(10, root)
            self.assertEqual([x["pid"] for x in rows], [11])
            self.assertEqual(rows[0]["cpu_ticks"], 12)
            self.assertEqual(rows[0]["start_ticks"], 42)

    def test_ambiguous_process_does_not_attach(self):
        with tempfile.TemporaryDirectory() as tmp:
            d = StartupDiagnostics(Path(tmp), 100, 0, 900)
            with patch("smoke_hang_diagnostics.java_processes", return_value=[{"pid":1},{"pid":2}]), patch("smoke_hang_diagnostics.subprocess.Popen") as popen:
                d.tick(91, "last progress")
                popen.assert_not_called()
            record = json.loads((Path(tmp)/"sample-01.json").read_text())
            self.assertEqual(record["outcome"], "no_unique_java_process")

    def test_samples_are_periodic_and_bounded(self):
        with tempfile.TemporaryDirectory() as tmp:
            d = StartupDiagnostics(Path(tmp), 100, 0, 900)
            with patch("smoke_hang_diagnostics.java_processes", return_value=[]):
                for now in range(901):
                    d.tick(now, "unchanging server thread")
            records = sorted(Path(tmp).glob("*.json"))
            self.assertEqual(len(records), 8)  # explicit resource cap
            times = [json.loads(p.read_text())["startup_seconds"] for p in records]
            self.assertEqual(times[:2], [90, 210])
            self.assertEqual(times[-1], 887)
            self.assertLess(times[-1], 900)

    def test_stuck_attach_is_killed_and_retained(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            fake = root/"jcmd"
            fake.write_text("#!/bin/sh\nprintf 'partial diagnostic\\n'\nsleep 60\n")
            fake.chmod(0o755)
            java = {"pid":42,"start_ticks":100,"cpu_ticks":0,"rss_bytes":0,"state":"S",
                    "clock_ticks_per_second":100,"jcmd":str(fake)}
            start = time.monotonic()
            d = StartupDiagnostics(root, 100, start, start+30, first=0, attach_timeout=0.2)
            with patch("smoke_hang_diagnostics.java_processes", return_value=[java]):
                d.tick(start, "stall")
                self.assertIsNotNone(d.active)
                proc = d.active[0]
                time.sleep(0.3)
                d.tick(time.monotonic(), "stall")
            self.assertIsNotNone(proc.poll())
            self.assertEqual(json.loads((root/"sample-01.json").read_text())["outcome"],"attach_timeout")
            self.assertIn("partial diagnostic", (root/"sample-01.txt").read_text())
            self.assertLess(time.monotonic()-start, 5)

    def test_long_command_wait_reserves_last_sample_within_startup_budget(self):
        with tempfile.TemporaryDirectory() as tmp:
            d = StartupDiagnostics(Path(tmp), 100, 300, 900,
                                   first=12, interval=20, phase="command")
            with patch("smoke_hang_diagnostics.java_processes", return_value=[]):
                for now in range(300, 901):
                    d.tick(now, "Done")
            records = [json.loads(p.read_text()) for p in sorted(Path(tmp).glob("*.json"))]
            self.assertEqual([r["command_seconds"] for r in records],
                             [12, 32, 52, 72, 92, 112, 132, 587])

    def test_shutdown_samples_leave_time_for_attach_before_kill(self):
        with tempfile.TemporaryDirectory() as tmp:
            d = StartupDiagnostics(Path(tmp), 100, 300, 360,
                                   first=12, interval=20, phase="shutdown")
            with patch("smoke_hang_diagnostics.java_processes", return_value=[]):
                for now in range(300, 361):
                    d.tick(now, "Saving worlds")
            records = [json.loads(p.read_text()) for p in sorted(Path(tmp).glob("*.json"))]
            self.assertEqual([r["shutdown_seconds"] for r in records], [12, 32, 47])

    def test_diagnostic_output_is_hard_capped(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'capped.txt'
            with path.open('wb') as stream:
                result = subprocess.run([sys.executable, '-c', LIMITED_EXEC, '1024', sys.executable,
                                         '-c', 'import os; os.write(1,b"x"*65536); os.write(1,b"x"*65536)'],
                                        stdout=stream, stderr=subprocess.STDOUT, timeout=5)
            self.assertLessEqual(path.stat().st_size, 1024)
            self.assertNotEqual(result.returncode, 0)

    def test_deadlock_summary_is_explicit(self):
        with tempfile.TemporaryDirectory() as tmp:
            p = Path(tmp) / 'dump.txt'
            p.write_text('No Java-level deadlock detected\n"Server thread"\n    at example()\n')
            self.assertFalse(server_excerpt(p)[1])
            p.write_text('Found one Java-level deadlock:\n')
            self.assertTrue(server_excerpt(p)[1])

    def test_real_jdk_thread_print(self):
        # Hosted Ubuntu runner has a JDK. No game or dependencies: a disposable
        # Java source-file fixture with a named thread proves actual attach.
        java = shutil.which("java")
        self.assertIsNotNone(java, "JDK required for native diagnostic fixture")
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = root/"Hang.java"
            source.write_text('class Hang { public static void main(String[] args) throws Exception { Thread.currentThread().setName("Server thread"); System.out.println("fixture-ready"); Thread.sleep(60000); } }')
            with (root/"fixture.log").open("wb") as out:
                proc = subprocess.Popen([java,str(source)], stdout=out, stderr=subprocess.STDOUT, start_new_session=True)
            d = None
            try:
                end = time.monotonic()+15
                while "fixture-ready" not in (root/"fixture.log").read_text() and time.monotonic()<end:
                    self.assertIsNone(proc.poll())
                    time.sleep(.05)
                self.assertIn("fixture-ready",(root/"fixture.log").read_text())
                start=time.monotonic()
                d=StartupDiagnostics(root,proc.pid,start,start+25,first=0,interval=.1,attach_timeout=8)
                d.tick(start,"fixture-ready")
                while d.active is not None and time.monotonic()<start+12:
                    # Do not schedule a second sample while checking the first.
                    d.next_sample=start+100
                    d.tick(time.monotonic(),"fixture-ready")
                    time.sleep(.05)
                record=json.loads((root/"sample-01.json").read_text())
                self.assertEqual(record["outcome"],"captured")
                self.assertEqual(record["java"]["pid"],proc.pid)
                self.assertTrue(any("Hang.main" in line for line in record["server_thread"]))
                self.assertIn('"Server thread"',(root/"sample-01.txt").read_text())
                # Cross Done without losing the startup dump or changing JVM.
                d.close()
                ready = time.monotonic()
                d = StartupDiagnostics(root/"shutdown-hang", proc.pid, ready, ready+65,
                                       first=0, interval=20, phase="shutdown")
                d.tick(ready, 'Done')
                end = time.monotonic() + 10
                while d.active is not None and time.monotonic() < end:
                    d.next_sample = end + 100
                    d.tick(time.monotonic(), 'second observation')
                    time.sleep(.05)
                second = json.loads((root/'shutdown-hang/sample-01.json').read_text())
                self.assertEqual(second['outcome'], 'captured')
                self.assertEqual(second['phase'], 'shutdown')
                self.assertTrue(any("Hang.main" in line for line in second['server_thread']))
                self.assertEqual(json.loads((root/"sample-01.json").read_text()), record)
                self.assertEqual(second['java']['start_ticks'], record['java']['start_ticks'])
                self.assertGreaterEqual(second['java']['cpu_ticks'], record['java']['cpu_ticks'])
            finally:
                if d is not None:
                    d.close()
                proc.terminate()
                proc.wait(timeout=5)


if __name__ == "__main__":
    unittest.main()
