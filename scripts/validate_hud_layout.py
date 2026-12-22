#!/usr/bin/env python3
"""Position-only source checks and bounded exact-pin key inspection (#926)."""
import argparse
import hashlib
import io
from pathlib import Path
import tomllib
import zipfile
from audit_worldgen_resources import read_pins
from download_mods import fetch_verified

ROOT = Path(__file__).resolve().parents[1]
EXPECTED = {
    "config/mahoutsukai-client.toml": {"Client": {"CLIENT_GUI_MAHOU_PLACEMENT_X": 200, "CLIENT_GUI_MAHOU_PLACEMENT_Y": 20}},
    "config/projectexpansion/client.toml": {"emcDisplayPosition": "BOTTOM_RIGHT"},
}

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--verify-jars", action="store_true")
    args = p.parse_args()
    index = (ROOT / "index.toml").read_bytes()
    assert hashlib.sha256(index).hexdigest() == tomllib.loads((ROOT / "pack.toml").read_text())["index"]["hash"]
    rows = tomllib.loads(index.decode())["files"]
    for path, expected in EXPECTED.items():
        data = (ROOT / path).read_bytes()
        assert tomllib.loads(data.decode()) == expected, path
        assert [r["hash"] for r in rows if r["file"] == path] == [hashlib.sha256(data).hexdigest()], path
        print("PASS position-only config and Packwiz hash:", path, flush=True)
    if args.verify_jars:
        targets = {
            "mods/mahou-tsukai.pw.toml": [("MTConfig$Client.class", [b"CLIENT_GUI_MAHOU_PLACEMENT_X", b"CLIENT_GUI_MAHOU_PLACEMENT_Y", b"Client"])],
            "mods/project-expansion.pw.toml": [("config/Config$Client.class", [b"emcDisplayPosition"]), ("gui/EMCDisplay$EmcDisplayPosition.class", [b"BOTTOM_RIGHT"]), ("config/Config.class", [b"/client.toml"])],
        }
        assert len(read_pins(ROOT, "server", list(targets))) == 2
        for path, checks in targets.items():
            pin = tomllib.loads((ROOT / path).read_text())
            with zipfile.ZipFile(io.BytesIO(fetch_verified(pin))) as jar:
                for suffix, names in checks:
                    matches = [x for x in jar.namelist() if x.endswith(suffix)]
                    assert len(matches) == 1, (suffix, matches)
                    data = jar.read(matches[0])
                    assert all(key in data for key in names), (suffix, names)
            print("PASS exact archive native key evidence:", pin["filename"], flush=True)
    print("Source-only; visual collisions and effective config remain gameplay QA.")

if __name__ == "__main__":
    main()
