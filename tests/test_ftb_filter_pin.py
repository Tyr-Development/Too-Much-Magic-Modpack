"""Exact FTB pin must reject incorrect bytes and provider identities."""
import unittest
from pathlib import Path
from scripts.verify_ftb_filter_pin import validate_ftb_filter_pin, FILENAME, SHA512, PROJECT, FILE

ROOT = Path(__file__).resolve().parents[1]

class FtbFilterPinTest(unittest.TestCase):
    def test_current_pin(self):
        validate_ftb_filter_pin((ROOT / "mods/ftb-filter-system.pw.toml").read_text())

    def test_mismatches_fail(self):
        pin = (ROOT / "mods/ftb-filter-system.pw.toml").read_text()
        for old, new in ((FILENAME, "wrong.jar"), (SHA512, "0" * 128),
                         (str(PROJECT), "1"), (str(FILE), "2"), ('side = "both"', 'side = "client"')):
            with self.subTest(old=old):
                self.assertIn(old, pin)
                with self.assertRaises(ValueError):
                    validate_ftb_filter_pin(pin.replace(old, new))
