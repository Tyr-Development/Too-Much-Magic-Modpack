#!/usr/bin/env python3
"""Verify issue #304's exact pins and active QA preset.

This is a source-only check. It does not resolve registries, create a world, or
establish that Lithosphere and BetterEnd generate together at runtime.
"""

from pathlib import Path
import json
import tomllib


ROOT = Path(__file__).resolve().parents[1]
CANDIDATE = ROOT / "docs" / "qa" / "candidates" / "worldweaver-304"

EXPECTED_PINS = {
    "worldweaver-new-dawn.pw.toml": (
        "worldweaver-21.0.34.jar",
        "bf35f02d4fbdc4c0a46b3ac5d8a22aa35863de70b42fe3a763181341e15752293b4e93d220547e7278da02df26ce04eb12bec613823efbcb526680cd81fca74a",
    ),
    "betterend-new-dawn.pw.toml": (
        "BetterEnd-21.0.39.jar",
        "41cbcc3e104269ac9330747018a4e6a130647d4df598d59307f33520764f22146dfafdfcd3971cefb344d610e71f832f345c01370658374a553568af53a32257",
    ),
    "lithosphere.pw.toml": (
        "lithosphere-1.9.jar",
        "7dc6b4d03091c63dcaf238948120236c72c67167516ae0148c31d371e7d8776c6e62da5e6e8549397b20f78c39f8a4f4c77057eecf4bf135c1bf8da574b0444a",
    ),
    "bclib-new-dawn.pw.toml": (
        "bclib-21.0.31.jar",
        "591fcb57f5e661a56ca8d73007330a95abe4d977b014d428d35728e890da70c4d8c9b1602094bd450871f2167a5acc3daea8342ea8ac0257030ed731ae1e2ccb",
    ),
    "wunderlib-new-dawn.pw.toml": (
        "wunderlib-21.0.11.jar",
        "05e70d969d52d4c970d2914d767cce30f083cd1a2ce25c38da222435946d43074d2b998b611d6a867c90401c88e6305505c6ffb91543af9015ff35c3d53f76eb",
    ),
}


def load_json(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


for pin_name, (filename, sha512) in EXPECTED_PINS.items():
    with (ROOT / "mods" / pin_name).open("rb") as handle:
        pin = tomllib.load(handle)
    assert pin["filename"] == filename
    assert pin["side"] == "both"
    assert pin["download"]["hash-format"] == "sha512"
    assert pin["download"]["hash"] == sha512

client = load_json(CANDIDATE / "client.json")
assert client == {
    "internal": {"did_present_welcome_screen": True},
    "general": {"force_betterx_world_type": True},
}
main = load_json(CANDIDATE / "main.json")
assert main == {"server": {"force_default_world_preset": True}}

runtime_client = load_json(ROOT / "config" / "wover" / "client.json")
assert runtime_client["internal"]["did_present_welcome_screen"] is True
runtime_selected = runtime_client["general"]["force_betterx_world_type"] is True
assert runtime_selected, "The active QA preset must select the source-reviewed BetterX composition"
runtime_main = load_json(ROOT / "config" / "wover" / "main.json")
assert runtime_main == main, "Active server world preset must match reviewed candidate"

with (ROOT / "index.toml").open("rb") as handle:
    index = tomllib.load(handle)
indexed = {row["file"] for row in index["files"]}
assert not any(path.startswith("docs/qa/candidates/worldweaver-304/") for path in indexed)
assert {"config/wover/client.json", "config/wover/main.json"} <= indexed, "Both active WorldWeaver configurations must be in Packwiz"
assert not any(ROOT.rglob("worldweaver-*.jar")), "third-party JAR must not be committed"

state = "runtime already selects BetterX" if runtime_selected else "candidate awaits integration"
print(
    "PASS: exact WorldWeaver/BetterEnd/Lithosphere dependency pins and welcome/preset "
    f"candidate; {state}; SOURCE ONLY, no world-generation acceptance"
)
