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
LITHOSPHERE_HASH = "7dc6b4d03091c63dcaf238948120236c72c67167516ae0148c31d371e7d8776c6e62da5e6e8549397b20f78c39f8a4f4c77057eecf4bf135c1bf8da574b0444a"
LITHOSPHERE_ROUTER = "5f15e4d9985f860e8d1507dcb8b7807226d87f076d1c3d9feb2ebffdae4e7dc5"


def terrain_provider(contract, audit):
    terrain = contract.get("terrain", "tectonic")
    if terrain not in {"tectonic", "lithosphere"}:
        raise ValueError("Unknown terrain provider")
    expected = {f"mods/{terrain}.pw.toml", "mods/lithostitched.pw.toml"}
    if set(audit["providers"]) != expected:
        raise ValueError("Missing reviewed worldgen provider pins")
    if terrain == "lithosphere":
        local = audit.get("local_generation") or {}
        if (audit["providers"]["mods/lithosphere.pw.toml"]["hash"] != LITHOSPHERE_HASH
                or local.get("semantic_sha256") != LITHOSPHERE_ROUTER
                or local.get("terrain") != terrain
                or local.get("dimension") != {"min_y": -128, "height": 640, "logical_height": 640}):
            raise ValueError("Missing Lithosphere tall cave evidence")
    return terrain


def selection(root=ROOT):
    directory, mod, jar = next(row for row in selected(root) if row[1] == MOD)
    pin = release_pins(root).get(mod)
    if pin is None and directory == root / "compat/worldgen":
        return "legacy", directory, jar, pin
    if (pin and directory == root / "compat/tyr-utilities"
            and pin["repository"] == "Tyr-Development/Tyr-Utilities"):
        return "release", directory, jar, pin
    raise ValueError("Unreviewed Safe Spawn selection; no fallback to donor compilation")


def verify_local_generation(root, receipt, cave_paths):
    audit = receipt["worldgen_registry_audit"]
    local = audit.get("local_generation")
    config_path = root / "config/tyr-infinity-compat.json"
    if not local:
        terrain_provider({}, audit)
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
    terrain = terrain_provider(contract, audit)
    conflict = "tectonic" if terrain == "lithosphere" else "lithosphere"
    if (root / f"mods/{conflict}.pw.toml").exists():
        raise ValueError("Conflicting terrain pins")
    if len(contract["providers"]) != 5 or set(providers) != {"infinity-cave", terrain, "lithostitched", "alexs-caves-continued", "codxlib"}:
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
    cave_paths = sorted(path for path in (root / "mods").glob("*.pw.toml")
                        if tomllib.loads(path.read_text()).get("filename", "").lower().startswith(("infinity_cave", "infinity-cave")))
    verify_local_generation(root, receipt, cave_paths)
    local = audit.get("local_generation") or {}
    if local.get("terrain") == "lithosphere":
        # Upstream main covers the router but loads Tectonic for its native control.
        if not all(type(local.get(k)) is int and local[k] > 0
                   for k in ("native_registry_run", "native_registry_job")):
            raise ValueError("Missing separate native Lithosphere trial")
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
    return audit["run"]


def verify_contents(jar, local_generation=False, *, lithosphere=False, flags=None):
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
        features = {}
        if lithosphere:
            required.add("io/github/heatwaveqc/tyr/utilities/worldgen/LithosphereRouter.class")
            required.add("io/github/heatwaveqc/tmm/worldgen/mixin/PreserveInfinityTemperatureSeedMixin.class")
            features["tmm_worldgen.mixins.json"] = ("mixins", {"PreserveInfinityTemperatureSeedMixin"})
        for key, config, side, members in (
            ("inventoryBookFix", "inventory_book", "client", {"InventoryBookAccess", "InventoryBookDrawMixin"}),
            ("disableBackportPearlTickets", "pearls", "mixins", {"BackportPearlTicketMixin"}),
        ):
            if (flags or {}).get(key) is True:
                features[f"tyr_utilities_{config}.mixins.json"] = (side, members)
                required.update("io/github/heatwaveqc/tyr/utilities/mixin/" + m + ".class" for m in members)
        required.update(features)
        if any(names.count(p) != 1 for p in required):
            raise ValueError("Missing or duplicate Safe Spawn runtime content")
        if any(p.endswith(("AuditHarnessMod.class", "TectonicRegistryControl.class", ".jar")) for p in names):
            raise ValueError("Test harness or nested JAR in Utilities release")
        mixins = json.loads(z.read("tmm_worldgen.mixins.json"))
        metadata = tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())
        for config, (side, members) in features.items():
            data = json.loads(z.read(config))
            if ([m.get("config") for m in metadata.get("mixins", [])].count(config) != 1
                    or data.get("required") is not True or not members.issubset(data.get(side, []))):
                raise ValueError("Missing selected Utilities mixin registration: " + config)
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
    local = receipt['worldgen_registry_audit'].get('local_generation') or {}
    flags = tomllib.loads((ROOT / "config/tyr-utilities-compatibility.toml").read_text())
    verify_contents(jar, bool(local), lithosphere=local.get("terrain") == "lithosphere", flags=flags)
    print(f"PASS: exact Utilities artifact and pack provider parity with upstream audit {run}; no game boot")


if __name__ == "__main__":
    main()
