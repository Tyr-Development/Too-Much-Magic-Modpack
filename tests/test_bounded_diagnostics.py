import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

HELPER = Path(__file__).resolve().parents[1] / "scripts/bounded_diagnostics.py"


class BoundedDiagnosticsTest(unittest.TestCase):
    def test_real_cli_success_and_failure(self):
        with tempfile.TemporaryDirectory() as tmp:
            log = Path(tmp) / "build.log"
            for status in (0, 7):
                with self.subTest(status=status):
                    command = [sys.executable, str(HELPER), "run", str(log), "--",
                               sys.executable, "-c",
                               "import sys; print('漢' * 400000, flush=True); print('::error::ACTIONABLE_ERROR', flush=True); sys.exit(int(sys.argv[1]))",
                               str(status)]
                    result = subprocess.run(command, capture_output=True, check=False)
                    self.assertEqual(result.returncode, status)
                    self.assertLess(len(result.stdout), 8192 if status else 2048)
                    self.assertGreater(log.stat().st_size, 1000000)
                    receipt = json.loads(log.with_suffix(".json").read_text())
                    self.assertEqual(receipt["exit"], status)
                    self.assertEqual(receipt["bytes"], log.stat().st_size)
                    if status:
                        self.assertIn(b"ACTIONABLE_ERROR", result.stdout)
                        self.assertNotIn(b"\n::error::", result.stdout)
                    else:
                        self.assertNotIn(b"ACTIONABLE_ERROR", result.stdout)

    def test_tail_many_lines_and_control_characters(self):
        with tempfile.TemporaryDirectory() as tmp:
            log = Path(tmp) / "server.log"
            log.write_bytes(("漢" * 10000 + "\n" * 10000 + "\n::error::test\r\x1b\n").encode())
            result = subprocess.run([sys.executable, str(HELPER), "tail", str(log)], capture_output=True, check=True)
            self.assertLessEqual(len(result.stdout), 6147)
            self.assertTrue(all(line.startswith(b"| ") for line in result.stdout.splitlines()))
            self.assertNotIn(b"\r", result.stdout)
            self.assertNotIn(b"\x1b", result.stdout)


if __name__ == "__main__":
    unittest.main()
