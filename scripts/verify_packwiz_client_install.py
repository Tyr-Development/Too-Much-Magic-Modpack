#!/usr/bin/env python3
"""Client download-only gate using the official Packwiz bootstrap; never boot Minecraft."""
from __future__ import annotations
import argparse
import hashlib
import http.server
import json
from pathlib import Path, PurePosixPath
import re
import shutil
import subprocess
import tempfile
import threading
import tomllib

ROOT = Path(__file__).resolve().parents[1]
ALGORITHMS = {"sha1": 40, "sha256": 64, "sha512": 128}
BOOTSTRAP_SIZE = 98989
BOOTSTRAP_SHA256 = 'a8fbb24dc604278e97f4688e82d3d91a318b98efc08d5dbfcbcbcab6443d116c'
INSTALLER_SIZE = 4378828
INSTALLER_SHA256 = 'c9f646908d340d84773948a9a7d98bc1dae250d35e1016dc6e2b8459760b5598'
INSTALLER_VERSION = 'v0.5.14'


def manual_download(log):
    return bool(re.search(r'excluded from the CurseForge API|must be downloaded manually|manual(?:ly)? (?:download|install)|(?:download|install) (?:it |them )?manually', log, re.I))


def digest(path, algorithm="sha256"):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, algorithm).hexdigest()


def selection(root, only=None):
    pack = tomllib.loads((root / "pack.toml").read_text())
    index_path = root / "index.toml"
    if (pack["index"]["file"] != "index.toml" or pack["index"]["hash-format"] != "sha256"
            or digest(index_path) != pack["index"]["hash"]):
        raise ValueError("Invalid Packwiz index chain")
    index = tomllib.loads(index_path.read_text())
    if index["hash-format"] != "sha256":
        raise ValueError("Unsupported index hash algorithm")
    rows, seen, targets = [], set(), set()
    for entry in index["files"]:
        rel = entry["file"]
        if not entry.get("metafile"):
            continue
        path = PurePosixPath(rel)
        if (len(path.parts) != 2 or path.parts[0] not in {"mods", "resourcepacks"}
                or not path.name.endswith(".pw.toml") or "\\" in rel or rel in seen):
            raise ValueError("Invalid or duplicate download metadata: " + rel)
        seen.add(rel)
        if only is not None and rel not in only:
            continue
        source = root / rel
        if not source.is_file() or source.is_symlink() or digest(source) != entry["hash"]:
            raise ValueError("Invalid indexed metadata: " + rel)
        pin = tomllib.loads(source.read_text())
        name, side, download = pin["filename"], pin.get("side", "both"), pin["download"]
        algo, value = download["hash-format"], download["hash"].lower()
        if (not re.fullmatch(r"[^/\\:\r\n]+\.(jar|zip)", name, re.I)
                or side not in {"both", "client", "server"}
                or algo not in ALGORITHMS or not re.fullmatch(r"[a-f0-9]{%d}" % ALGORITHMS[algo], value)):
            raise ValueError("Invalid download pin: " + rel)
        # No optional files currently selected by the TMM contract. Do not
        # silently mistake a skipped optional dependency for acceptance.
        if pin.get("option", {}).get("optional", False):
            raise ValueError("Optional download policy must be reviewed: " + rel)
        target = path.parts[0] + "/" + name
        if target.casefold() in targets:
            raise ValueError("Duplicate installed filename: " + target)
        targets.add(target.casefold())
        rows.append(dict(metadata=rel, target=target, side=side, algorithm=algo,
                         hash=value, metadata_sha256=entry["hash"]))
    if not rows or (only is not None and {r["metadata"] for r in rows} != set(only)):
        raise ValueError("Missing selected download metadata")
    return sorted(rows, key=lambda row: row["metadata"])


def verify_installed(home, rows):
    failures = []
    for row in rows:
        path = home / row["target"]
        if row["side"] == "server":
            if path.exists():
                failures.append(dict(metadata=row["metadata"], reason="server-only installed"))
        elif not path.is_file():
            failures.append(dict(metadata=row["metadata"], reason="missing client download"))
        elif digest(path, row["algorithm"]) != row["hash"]:
            failures.append(dict(metadata=row["metadata"], reason="incorrect downloaded hash"))
    expected = {r["target"] for r in rows if r["side"] != "server"}
    for folder in ("mods", "resourcepacks"):
        for p in (home / folder).glob("*"):
            if p.is_file() and p.suffix.lower() in {".jar", ".zip"}:
                if p.relative_to(home).as_posix() not in expected:
                    failures.append(dict(metadata=p.relative_to(home).as_posix(), reason="unexpected download"))
    return failures


class QuietHandler(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *args):
        pass


def run_probe(root, bootstrap, installer, receipt, only=None, timeout=660):
    rows = selection(root, only)
    if bootstrap.stat().st_size != BOOTSTRAP_SIZE or digest(bootstrap) != BOOTSTRAP_SHA256:
        raise ValueError("Unexpected official Packwiz bootstrap size")
    if installer.stat().st_size != INSTALLER_SIZE or digest(installer) != INSTALLER_SHA256:
        raise ValueError("Unexpected official Packwiz installer size")
    receipt.parent.mkdir(parents=True, exist_ok=True)
    result = dict(schema=1, side="client", scope="full" if only is None else "isolated",
                  pack_index_sha256=digest(root / "index.toml"), bootstrap_sha256=digest(bootstrap),
                  installer_version=INSTALLER_VERSION, installer_sha256=digest(installer),
                  selection=rows, status="FAIL")
    with tempfile.TemporaryDirectory(prefix="tmm-client-download-") as temp:
        work = Path(temp)
        source, home = work / "source", work / "installed"
        source.mkdir()
        home.mkdir()
        # A metadata-only projection avoids copying unrelated game configs or
        # executing anything from the pack. Preserve original metafile bytes.
        lines = ['hash-format = "sha256"']
        for row in rows:
            rel = row["metadata"]
            dst = source / rel
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(root / rel, dst)
            lines.extend(("", "[[files]]", 'file = "' + rel + '"',
                          'hash = "' + row["metadata_sha256"] + '"', "metafile = true"))
        (source / "index.toml").write_text("\n".join(lines) + "\n")
        pack = (root / "pack.toml").read_text()
        old = tomllib.loads(pack)["index"]["hash"]
        (source / "pack.toml").write_text(pack.replace(old, digest(source / "index.toml"), 1))
        handler = lambda *args, **kw: QuietHandler(*args, directory=str(source), **kw)
        server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), handler)
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            url = f"http://127.0.0.1:{server.server_port}/pack.toml"
            # Same bootstrap and client side as Prism; -g disables the GUI.
            with (work / "installer.log").open("wb") as log:
                try:
                    p = subprocess.run(["java", "-jar", str(bootstrap.resolve()), "--bootstrap-main-jar", str(installer.resolve()),
                                        "--bootstrap-no-update", "-g", "-s", "client", url],
                                       cwd=home, stdin=subprocess.DEVNULL, stdout=log, stderr=subprocess.STDOUT,
                                       timeout=timeout)
                    result["exit_code"] = p.returncode
                except subprocess.TimeoutExpired:
                    result["exit_code"] = None
                    result["timeout"] = True
            log = (work / "installer.log").read_text(errors="replace")
            result["manual_download"] = manual_download(log)
            result["diagnostic_tail"] = log[-12000:]
            result["failures"] = verify_installed(home, rows)
            if result["exit_code"] == 0 and not result["failures"] and not result["manual_download"]:
                result["status"] = "PASS"
        finally:
            server.shutdown()
            server.server_close()
            thread.join(timeout=4)
    receipt.write_text(json.dumps(result, indent=2) + "\n")
    print(json.dumps({k: v for k, v in result.items() if k not in {"selection", "diagnostic_tail"}}))
    if result["status"] != "PASS":
        print(result["diagnostic_tail"][-2500:])
    return result


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--root", type=Path, default=ROOT)
    p.add_argument("--bootstrap", required=True, type=Path)
    p.add_argument("--installer", required=True, type=Path)
    p.add_argument("--receipt", required=True, type=Path)
    p.add_argument("--only", action="append")
    p.add_argument("--expect-manual-failure", action="store_true")
    p.add_argument("--timeout", type=int, default=660)
    args = p.parse_args()
    if args.expect_manual_failure and (not args.only or len(args.only) != 1):
        p.error("Negative control must select exactly one original pin")
    result = run_probe(args.root, args.bootstrap, args.installer, args.receipt, args.only, args.timeout)
    if args.expect_manual_failure:
        # A network timeout, bad bootstrap, or unrelated missing file is not
        # evidence that a manual-download restriction was reproduced.
        if (result["status"] != "FAIL" or result.get("timeout")
                or not result["manual_download"]
                or not any(f["metadata"] == args.only[0] and f["reason"] == "missing client download"
                           for f in result["failures"])):
            raise SystemExit("Negative control did not reproduce the expected manual-download defect")
        print("PASS negative control: actual installer reported manual download and omitted exact pin")
    elif result["status"] != "PASS":
        raise SystemExit("Client download gate failed; see bounded receipt")


if __name__ == "__main__":
    main()
