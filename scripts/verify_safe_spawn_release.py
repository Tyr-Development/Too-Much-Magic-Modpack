#!/usr/bin/env python3
"""Check selected Utilities release and frozen upstream worldgen audit, no game boot."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import tomllib
import zipfile

from first_party_runtime import ROOT, selected, release_pins, fetch_release_jar

MOD = "tmm_safe_spawn"
PROVIDERS = {"mods/tectonic.pw.toml", "mods/lithostitched.pw.toml"}


def selection(root=ROOT):
    directory, mod, jar = next(row for row in selected(root) if row[1] == MOD)
    pin = release_pins(root).get(mod)
    if pin is None and directory == root / "compat/worldgen":
        return "legacy", directory, jar, pin
    if (pin and directory == root / "compat/tyr-utilities"
            and pin["repository"] == "heatwaveqc/Tyr-Utilities"):
        return "release", directory, jar, pin
    raise ValueError("Unreviewed Safe Spawn selection; no fallback to donor compilation")


def verify_local_generation(root, receipt, cave_paths):
    audit = receipt["worldgen_registry_audit"]
    local = audit.get("local_generation")
    config_path = root / "config/tyr-infinity-compat.json"
    if not local:
        if cave_paths or config_path.exists():
            raise ValueError("Infinity Cave installed without exact local generation evidence")
        return
    contract_path = root / "manifest/infinity-compat.json"
    contract = json.loads(contract_path.read_text())
    if (local.get("native_registry") != "success"
            or receipt.get("public_verification_run", 0) <= 0
            or contract.get("expected_semantic_sha256") != local.get("semantic_sha256")
            or not re.fullmatch(r"[0-9a-f]{64}", local.get("semantic_sha256", ""))
            or contract.get("schema") != 1
            or contract.get("minecraft") != "1.21.1" or contract.get("neoforge") != "21.1.265"
            or contract.get("transition") != [-64, -48]
            or contract.get("target") != "data/infinity_cave/worldgen/noise_settings/overworld.json"):
        raise ValueError("Invalid local Infinity generation contract")
    providers = {row["slug"]: row for row in contract["providers"]}
    if len(contract["providers"]) != 5 or set(providers) != {"infinity-cave", "tectonic", "lithostitched", "alexs-caves-continued", "codxlib"}:
        raise ValueError("Unreviewed local generation providers")
    if providers["infinity-cave"]["filename"] != audit["test_only_infinity_cave"]["filename"] or providers["infinity-cave"]["sha512"] != audit["test_only_infinity_cave"]["sha512"]:
        raise ValueError("Infinity Cave differs from exact audited provider")
    if contract.get("enabled") is not True:
        if cave_paths or config_path.exists():
            raise ValueError("Disabled Infinity Cave contract with installed pin/config")
        return
    if cave_paths != [root / "mods/infinity-cave.pw.toml"] or not config_path.is_file() or json.loads(config_path.read_text()) != contract:
        raise ValueError("Missing exact both-side Infinity Cave pin or config")
    index = tomllib.loads((root / "index.toml").read_text())
    indexed = {row["file"]: row for row in index["files"]}
    for slug, row in providers.items():
        path = "mods/" + slug + ".pw.toml"
        metadata = tomllib.loads((root / path).read_text())
        if (metadata.get("filename") != row["filename"] or metadata.get("side") != "both"
                or metadata["download"].get("hash-format") != "sha512"
                or metadata["download"].get("hash") != row["sha512"]
                or not re.fullmatch(r"[0-9a-f]{128}", row["sha512"])
                or metadata["download"].get("url") != row["url"]):
            raise ValueError("Infinity generation provider drift: " + slug)
        if not indexed.get(path, {}).get("metafile") or indexed[path]["hash"] != hashlib.sha256((root/path).read_bytes()).hexdigest():
            raise ValueError("Missing/stale local generation provider index: " + slug)
    path = "config/tyr-infinity-compat.json"
    if indexed.get(path, {}).get("metafile") or indexed.get(path, {}).get("hash") != hashlib.sha256(config_path.read_bytes()).hexdigest():
        raise ValueError("Missing/stale local generation config index")
    if any(row["file"].endswith(contract["target"]) for row in index["files"]):
        raise ValueError("Generated upstream terrain must not be distributed")


def verify_receipt(root, pin):
    report = json.loads((root / "docs/qa/provider-refresh-20261204.json").read_text())
    receipt = report["first_party_release_receipts"][MOD]
    if any(receipt.get(k) != v for k, v in pin.items()) or receipt.get("immutable") is not True:
        raise ValueError("Utilities release receipt does not match selected pin")
    audit = receipt["worldgen_registry_audit"]
    if (audit.get("source_commit") != pin["source_commit"]
            or audit.get("run") != receipt.get("main_ci")
            or type(audit.get("run")) is not int or audit["run"] <= 0
            or audit.get("job") != "tectonic-registry-check"
            or audit.get("conclusion") != "success"):
        raise ValueError("Missing exact successful upstream registry audit")
    if set(audit["providers"]) != PROVIDERS:
        raise ValueError("Missing reviewed worldgen provider pins")
    for path, expected in audit["providers"].items():
        metadata = tomllib.loads((root / path).read_text())
        actual = {"filename": metadata["filename"],
                  "hash-format": metadata["download"]["hash-format"],
                  "hash": metadata["download"]["hash"]}
        if actual != expected or actual["hash-format"] != "sha512" or not re.fullmatch(r"[0-9a-f]{128}", actual["hash"]):
            raise ValueError("Worldgen provider changed since upstream audit: " + path)
    cave = audit["test_only_infinity_cave"]
    if (not re.fullmatch(r"infinity_cave-[A-Za-z0-9._+-]+[.]jar", cave["filename"])
            or not re.fullmatch(r"[0-9a-f]{128}", cave["sha512"])):
        raise ValueError("Missing Infinity Cave test-only audit pin")
    cave_paths = sorted(path for path in (root / "mods").glob("*.pw.toml")
                        if tomllib.loads(path.read_text()).get("filename", "").lower().startswith(("infinity_cave", "infinity-cave")))
    verify_local_generation(root, receipt, cave_paths)
    return audit["run"]


def verify_contents(jar, local_generation=False):
    with zipfile.ZipFile(jar) as z:
        names = z.namelist()
        required = {"io/github/heatwaveqc/tmm/worldgen/SafeSpawnMod.class",
                    "io/github/heatwaveqc/tmm/worldgen/mixin/RestoreInfinityFluidPickerMixin.class",
                    "tmm_worldgen.mixins.json"}
        if local_generation:
            required.update({"io/github/heatwaveqc/tyr/utilities/worldgen/InfinityRouter.class",
                             "io/github/heatwaveqc/tyr/utilities/worldgen/InfinityRouterPack.class"})
            if any(p.endswith("data/infinity_cave/worldgen/noise_settings/overworld.json") for p in names):
                raise ValueError("Generated terrain resource bundled in release")
        if any(names.count(p) != 1 for p in required):
            raise ValueError("Missing or duplicate Safe Spawn runtime content")
        if any(p.endswith(("AuditHarnessMod.class", "TectonicRegistryControl.class", ".jar")) for p in names):
            raise ValueError("Test harness or nested JAR in Utilities release")
        mixins = json.loads(z.read("tmm_worldgen.mixins.json"))
        metadata = tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())
        if (mixins.get("required") is not True
                or "RestoreInfinityFluidPickerMixin" not in mixins.get("mixins", [])
                or [m.get("config") for m in metadata.get("mixins", [])].count("tmm_worldgen.mixins.json") != 1):
            raise ValueError("Native Infinity Cave picker mixin not activated")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=("mode", "verify"))
    args = parser.parse_args()
    mode, directory, jar, pin = selection()
    if args.action == "mode":
        print(mode)
        return
    if mode != "release":
        raise ValueError("Expected an explicitly selected Utilities release")
    run = verify_receipt(ROOT, pin)
    fetch_release_jar(directory, MOD, jar, pin)
    receipt = json.loads((ROOT / 'docs/qa/provider-refresh-20261204.json').read_text())['first_party_release_receipts'][MOD]
    verify_contents(jar, bool(receipt['worldgen_registry_audit'].get('local_generation')))
    print(f"PASS: exact Utilities artifact and pack provider parity with upstream audit {run}; no game boot")


if __name__ == "__main__":
    main()
