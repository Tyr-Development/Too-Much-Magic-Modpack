#!/usr/bin/env python3
"""Build and verify the explicitly selected first-party modules, never arbitrary JARs."""
from __future__ import annotations
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tomllib
import tempfile
import sys
import zipfile
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "manifest/first-party-runtime.json"

# Restrict transferred projects to their reviewed owner and repository pairs.
TRANSFERRED = {"tyr_library": "Tyr-Library", "tyr_progression": "Tyr-Progression",
               "tmm_economy": "Tyr-Economy", "traders_vengeance": "Traders-Vengeance",
               "tyr_prefab": "Tyr-Prefab"}


def release_repository(mod, repository):
    if mod == "tmm_safe_spawn":
        return repository == "Tyr-Development/Tyr-Utilities"
    if mod in TRANSFERRED:
        name = TRANSFERRED[mod]
        return repository in (f"heatwaveqc/{name}", f"Tyr-Development/{name}")
    return bool(re.fullmatch(r"heatwaveqc/[A-Za-z0-9][A-Za-z0-9._-]*", repository))


def release_pins(root=ROOT):
    """Immutable approved upstream release inputs, keyed by native mod ID."""
    rows = json.loads((root / "manifest/first-party-runtime.json").read_text())["modules"]
    pins = {}
    for row in rows:
        if "release" not in row:
            continue
        pin = row["release"]
        mod = row["mod_id"]
        if (not isinstance(pin, dict)
                or set(pin) != {"repository", "tag", "source_commit", "filename", "sha256", "size"}
                or not all(isinstance(pin[k], str) for k in ("repository", "tag", "source_commit", "filename", "sha256"))
                or not release_repository(mod, pin["repository"])
                or not re.fullmatch(r"v[A-Za-z0-9][A-Za-z0-9._-]*", pin["tag"])
                or not re.fullmatch(r"[0-9a-f]{40}", pin["source_commit"])
                or not re.fullmatch(r"[0-9a-f]{64}", pin["sha256"])
                or type(pin["size"]) is not int or not 0 < pin["size"] <= 128 * 1024 * 1024
                or mod in pins):
            raise ValueError("Invalid or duplicate first-party release pin: " + mod)
        pins[mod] = pin
    return pins

def verify_release_jar(jar, pin):
    if (jar.name != pin["filename"] or not jar.is_file()
            or jar.stat().st_size != pin["size"]
            or hashlib.sha256(jar.read_bytes()).hexdigest() != pin["sha256"]):
        raise ValueError("Pinned upstream release JAR identity mismatch: " + str(jar))

def fetch_release_jar(directory, mod, jar, pin):
    """Fetch only one reviewed first-party release; never build retired sources."""
    url = ("https://github.com/" + pin["repository"] + "/releases/download/"
           + pin["tag"] + "/" + pin["filename"])
    jar.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="pinned-release-", dir=jar.parent) as temp:
        staged = Path(temp) / jar.name
        with urlopen(Request(url, headers={"User-Agent": "TMM-first-party-runtime"}), timeout=90) as response:
            staged.write_bytes(response.read(pin["size"] + 1))
        verify_release_jar(staged, pin)
        validate_jar(staged, mod)
        validate_jar_license(directory, staged)
        os.replace(staged, jar)
    print("Verified upstream release: " + pin["repository"] + "@" + pin["tag"] + " " + pin["sha256"])

def selected(root=ROOT):
    data = json.loads((root / "manifest/first-party-runtime.json").read_text())
    if data.get("schema") != 1 or not data.get("modules"):
        raise ValueError("Missing runtime module selection")
    pins = release_pins(root)
    ids, dirs, result = set(), set(), []
    for row in data["modules"]:
        d, mod = row["directory"], row["mod_id"]
        if not re.fullmatch(r"compat/[a-z0-9-]+", d) or not re.fullmatch(r"[a-z][a-z0-9_]+", mod):
            raise ValueError("Unsafe module path or mod ID")
        if mod in ids or d in dirs or mod in {"tmm_monk", "tmm_mxp", "tmm_transformations"}:
            raise ValueError("Duplicate or retired module")
        ids.add(mod); dirs.add(d)
        directory = root / d
        props = dict(line.split("=", 1) for line in (directory / "gradle.properties").read_text().splitlines()
                     if "=" in line and not line.startswith("#"))
        if props.get("mod_id") != mod or not re.fullmatch(r"[a-zA-Z0-9._-]+", props.get("mod_version", "")):
            raise ValueError("Unexpected module metadata: " + d)
        jar = directory / "build/libs" / (mod + "-" + props["mod_version"] + ".jar")
        if mod in pins:
            if pins[mod]["filename"] != jar.name or pins[mod]["tag"] != "v" + props["mod_version"]:
                raise ValueError("Release pin diverges from module metadata: " + mod)
            if (directory / "src").exists() or (directory / "build.gradle").exists():
                raise ValueError("External release still has local build sources: " + mod)
        result.append((directory, mod, jar))
    return result

def validate_jar(jar, mod):
    if not jar.is_file():
        raise ValueError("Missing selected runtime JAR: " + str(jar))
    with zipfile.ZipFile(jar) as z:
        metadata = tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())
        if [m["modId"] for m in metadata.get("mods", [])] != [mod]:
            raise ValueError("Wrong or duplicate declared mod IDs in " + jar.name)

def expected_license(directory):
    return "GPL-3.0-only" if directory.name == "traders-vengeance" else "MIT"

# Exact original resource Git blobs, captured from the reviewed TMM donor
# and identical released upstream source; the whole JAR also has a SHA-256 pin.
def git_blob_sha(data):
    return hashlib.sha1(f"blob {len(data)}".encode() + bytes(1) + data).hexdigest()

def trader_asset_blobs(directory):
    proof = json.loads((directory / "release-assets.json").read_text(encoding="utf-8"))
    blobs = proof["git_blob_sha1"]
    if (proof.get("schema") != 1 or len(blobs) != 19
            or not all(isinstance(p, str) and not p.startswith("/") and ".." not in p.split("/")
                       and re.fullmatch(r"[0-9a-f]{40}", h) for p, h in blobs.items())):
        raise ValueError("Invalid Trader's Vengeance release asset evidence")
    return blobs

def validate_trader_assets(directory, z):
    for name, expected in trader_asset_blobs(directory).items():
        if z.namelist().count(name) != 1 or git_blob_sha(z.read(name)) != expected:
            raise ValueError("Missing, duplicate or modified audited Trader resource: " + name)
    if any(name.endswith("/hud_init.ogg") for name in z.namelist()):
        raise ValueError("Uncleared third-party HUD audio must not be packaged")

def validate_jar_license(directory, jar):
    """Require the approved module-specific license and exact bundled notices."""
    expected_id = expected_license(directory)
    props = dict(line.split("=", 1) for line in (directory / "gradle.properties").read_text().splitlines()
                 if "=" in line and not line.startswith("#"))
    if props.get("mod_license") != expected_id:
        raise ValueError("Unexpected module license: " + str(directory))
    with zipfile.ZipFile(jar) as z:
        metadata = tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())
        if metadata.get("license") != expected_id:
            raise ValueError("First-party JAR must declare " + expected_id + ": " + jar.name)
        economy = directory.name == "economy"
        prefix = "META-INF/" if economy else ""
        names = ("LICENSE", "THIRD_PARTY_NOTICES.md")
        if directory.name == "tyr-library":
            names += ("third_party_licenses/Epiphany.txt",)
        if economy:
            names += ("ASSET-CREDITS.md", "BOTANIA-ASSET-LICENSE.md")
        for name in names:
            entry = prefix + name
            if z.namelist().count(entry) != 1:
                raise ValueError("Missing or duplicate " + name + " in " + jar.name)
            expected = (directory / name).read_bytes()
            if not expected or z.read(entry) != expected:
                raise ValueError("Missing or inconsistent notice " + name + " in " + jar.name)
        license_text = z.read(prefix + "LICENSE").decode()
        markers = (("MIT License", "Copyright (c)", "Permission is hereby granted",
                    "The above copyright notice", 'THE SOFTWARE IS PROVIDED "AS IS"', "SOFTWARE.")
                   if expected_id == "MIT" else
                   ("GNU GENERAL PUBLIC LICENSE", "Version 3", "TERMS AND CONDITIONS",
                    "Corresponding Source", "END OF TERMS AND CONDITIONS"))
        for required in markers:
            if required not in license_text:
                raise ValueError("Incomplete " + expected_id + " license in " + jar.name)
        if directory.name == "traders-vengeance":
            validate_trader_assets(directory, z)

def verify_trader_irons_pin(jar, root=ROOT):
    """Fail before server boot if packaged Trader dependency disagrees with the exact Iron's pin.

    The native loader reports 1.21.1-3.16.3, NOT the marketing version 3.16.3.
    An intentional Iron's upgrade must review the native ABI and update the exact range.
    """
    pin = tomllib.loads((root / "mods/irons-spells-n-spellbooks.pw.toml").read_text())
    match = re.fullmatch(r"irons_spellbooks-(1[.]21[.]1-[0-9]+[.][0-9]+[.][0-9]+)[.]jar", pin["filename"])
    if not match:
        raise ValueError("Unreviewed Iron's pinned filename: " + pin["filename"])
    expected = "[" + match.group(1) + "]"
    with zipfile.ZipFile(jar) as z:
        metadata = tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())
    rows = [d for d in metadata.get("dependencies", {}).get("traders_vengeance", [])
            if d.get("modId") == "irons_spellbooks"]
    if len(rows) != 1 or rows[0].get("versionRange") != expected or rows[0].get("type") != "required" or rows[0].get("ordering") != "AFTER" or rows[0].get("side") != "BOTH":
        raise ValueError("Trader's Vengeance Iron's dependency must be required, BOTH, AFTER, exact native pinned range " + expected)
    print("PASS: compiled Trader's Vengeance requires exact native Iron's version " + expected)

def verify_packaging_inputs(addons, root=ROOT):
    expected = {jar.name: (directory, mod) for directory, mod, jar in selected(root)}
    pins = release_pins(root)
    if len(addons) != len(expected) or {p.name for p in addons} != set(expected):
        raise ValueError("Missing, extra or duplicate first-party runtime JAR selection")
    for jar in addons:
        directory, mod = expected[jar.name]
        validate_jar(jar, mod)
        validate_jar_license(directory, jar)
        if mod in pins:
            verify_release_jar(jar, pins[mod])

def main():
    p = argparse.ArgumentParser()
    p.add_argument("action", choices=["build", "paths", "verify-smoke"])
    p.add_argument("--mods-dir", type=Path)
    args = p.parse_args()
    rows = selected()
    pins = release_pins()
    if args.action == "build":
        from verify_extracted_products import mode, verify_receipts, verify_product_jar
        extracted_pins = verify_receipts() if mode() == "release" else None
        # The caller may be a workflow or a local developer. Never stream
        # native/Gradle diagnostics by default; keep each command's full output.
        diagnostic_dir = (Path(os.environ["RUNNER_TEMP"]) / "tmm-first-party-diagnostics"
                          if os.environ.get("RUNNER_TEMP") else ROOT / "build/diagnostics/first-party")
        sequence = 0

        def run_build(command, **kwargs):
            nonlocal sequence
            sequence += 1
            name = f"{sequence:02d}-" + Path(command[0]).stem
            log = diagnostic_dir / (name + ".log")
            return subprocess.run([sys.executable, str(ROOT / "scripts/bounded_diagnostics.py"),
                                   "run", str(log), "--", *command], **kwargs)

        # All provider archives are first verified against their selected
        # Packwiz hashes. Keep them until *all* first-party JARs are built, so
        # one common gate can inspect every compiled dependency declaration.
        with tempfile.TemporaryDirectory(prefix="tmm-firstparty-closure-") as temp:
            mods = Path(temp) / "verified-mods"
            for directory, mod, jar in rows:
                if mod in pins:
                    fetch_release_jar(directory, mod, jar, pins[mod])
                    if extracted_pins and mod in {"tmm_economy", "tyr_progression"}:
                        verify_product_jar(jar, mod, extracted_pins)
                elif mod == "tmm_economy":
                    run_build([sys.executable, "-m", "unittest", "discover",
                                    "-s", str(directory / "tools"),
                                    "-p", "test_verify_client_dependency_closure.py", "-v"],
                                   cwd=ROOT, check=True)
                    run_build([sys.executable,
                                    str(directory / "tools/fetch_compile_classpath.py"),
                                    str(mods)], cwd=ROOT, check=True)
                    run_build(["gradle", "--no-daemon",
                                    f"-PtmmCompileModsDir={mods}", "clean", "build"],
                                   cwd=directory, check=True)
                    # Retain the focused Jade ABI/metadata test as a stricter
                    # subsystem-specific guard in addition to shared closure.
                    run_build([sys.executable,
                                    str(directory / "tools/verify_client_dependency_closure.py"),
                                    "--module-jar", str(jar),
                                    "--provider-jar", str(mods / "Jade-1.21.1-NeoForge-15.10.6.jar"),
                                    "--pin", str(ROOT / "mods/jade.pw.toml")],
                                   cwd=ROOT, check=True)
                else:
                    run_build(["gradle", "--no-daemon", "clean", "build"],
                                   cwd=directory, check=True)
                validate_jar(jar, mod)
                validate_jar_license(directory, jar)
                if mod == "traders_vengeance":
                    verify_trader_irons_pin(jar)

            # Source tests alone cannot prove loader acceptance. Verify each
            # compiled module against the real native versions in the pinned,
            # hash-verified provider JARs *before* any authorized full smoke.
            run_build([sys.executable, "-m", "unittest", "discover",
                            "-s", str(ROOT / "tests"),
                            "-p", "test_first_party_dependency_closure.py", "-v"],
                           cwd=ROOT, check=True)
            pairs = Path(temp) / "native-dependencies.tsv"
            run_build([sys.executable,
                            str(ROOT / "scripts/verify_first_party_dependency_closure.py"),
                            "--providers-dir", str(mods), "--pairs-out", str(pairs), "--fetch-missing"],
                           cwd=ROOT, check=True)
            environment = dict(os.environ, TMM_DEPENDENCY_PAIRS=str(pairs))
            run_build(["gradle", "--no-daemon", "-p",
                            str(ROOT / "tools/dependency-closure"), "run"],
                           cwd=ROOT, env=environment, check=True)
    elif args.action == "paths":
        paths = [jar for _, _, jar in rows]
        verify_packaging_inputs(paths)
        print(os.pathsep.join(str(p) for p in paths))
    else:
        if args.mods_dir is None:
            p.error("--mods-dir required")
        expected = {jar.name for _, _, jar in rows}
        actual = {j.name for j in args.mods_dir.glob("*.jar") if j.name.startswith(("tmm_", "tyr_")) or j.name.startswith(("traders_vengeance-", "traders_vengence-")) or j.name in expected}
        if actual != expected:
            raise ValueError(f"Smoke custom JAR mismatch: missing={expected-actual}, extra={actual-expected}")
        for directory, mod, jar in rows:
            dest = args.mods_dir / jar.name
            validate_jar(dest, mod)
            validate_jar_license(directory, dest)
            if mod in pins:
                verify_release_jar(jar, pins[mod])
                verify_release_jar(dest, pins[mod])
            if hashlib.sha256(jar.read_bytes()).digest() != hashlib.sha256(dest.read_bytes()).digest():
                raise ValueError("Smoke JAR bytes differ: " + jar.name)
        print("Verified exact selected runtime JARs: " + ", ".join(sorted(expected)))

if __name__ == "__main__":
    main()
