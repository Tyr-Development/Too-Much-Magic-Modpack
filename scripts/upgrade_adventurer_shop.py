"""Prepare an offline Q Shop upgrade from a copy of an existing world shop.

Never edit the input, world files, balances or limits. Decline unrecognized
customizations rather than silently replacing them with a pack template.
"""
import argparse
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TEMPLATE = ROOT / "config/qshop/shops/tmm.json"
EQUIPMENT = "tmm-generated-buy-enchanted_diamond"
LEGACY = "708c64d77748785d84ad55e942f6a737c77aedd3e47d91db643e09127615cb83"


def static_digest(shop):
    # Ignore generated equipment only. Changing static entries, prices,
    # stages or tabs requires a deliberate merge against the new template.
    copy = json.loads(json.dumps(shop))
    copy.pop("dataVersion", None)
    tab = next(t for t in copy["tabs"] if t["uuid"] == EQUIPMENT)
    if any(not e["uuid"].startswith("tmm-diamond-") for e in tab["entries"]):
        raise ValueError("Custom equipment stock needs review")
    tab["entries"] = []
    tab.pop("description", None)
    raw = json.dumps(copy, sort_keys=True, separators=(",", ":")).encode()
    return hashlib.sha256(raw).hexdigest()


def prepare(source, destination):
    if static_digest(json.loads(source.read_text())) != LEGACY:
        raise ValueError("Not the unmodified December 20 catalogue. Review world-specific changes first.")
    with destination.open("xb") as out:
        out.write(TEMPLATE.read_bytes())


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("saved_copy", type=Path)
    parser.add_argument("new_file", type=Path)
    args = parser.parse_args()
    prepare(args.saved_copy, args.new_file)
