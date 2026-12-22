"""Stage a single disposable EMI comparison or summarize its local evidence. Never boots a game."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import re
import tomllib
import urllib.request
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
SCRIPT = "client_scripts/tmm_emi_trial.js"
CONFIG = "config/tmm-emi-trial.json"
EXPORT = "export/tmm-emi"
PINS = ("emi", "emisemble", "extra-mod-integrations", "rhino", "kubejs",
        "primal-magick", "arcane-archives-reborn", "goety", "irons-spells-n-spellbooks")
# #1121 disposable comparison, independent of production Packwiz membership.
BRIDGES = {
    "jemi": ("https://cdn.modrinth.com/data/u6dRKJwZ/versions/RI8WCow6/",
             "jei-1.21.1-neoforge-19.57.0.451.jar",
             "fe1f0d431135e91123e3b2acb33ff7d3e3690520c797fee5976d08f399052cba"
             "35bc79b8a3f425e431b97a9651e160d8e22c9a2502d80730f28ba5ae5467b31c",
             {"jei"}),
    "tmrv": ("https://mediafilez.forgecdn.net/files/9600/357/",
             "toomanyrecipeviewers-0.9.4-mc.21.1.jar",
             "09995f9397e03020ab8dcff47a907c6841af336f9889a851d2d15d72f901715e"
             "1eefe67b5b26f6c18100e09fa82940e3fb665ba378d0e4f9efb36386d4aeb2ab",
             {"toomanyrecipeviewers", "jei"}),  # The second ID is the bundled stub.
}
EXAMPLES = ("primalmagick:earthshatter_hammer", "primalmagick:wand_glamour_table")


def verified(data, algorithm, digest, label):
    if hashlib.new(algorithm, data).hexdigest() != digest.lower():
        raise ValueError(f"{label}: {algorithm} mismatch")
    return data


def mod_ids(jar):
    with zipfile.ZipFile(jar) as z:
        path = "META-INF/neoforge.mods.toml"
        if path not in z.namelist():
            return set()
        meta = tomllib.loads(z.read(path).decode("utf-8-sig"))
        return {m["modId"] for m in meta.get("mods", [])}


def baseline(mc):
    build = (mc.parent / "BUILD-MANIFEST.json").read_bytes()
    source = json.loads(build)["integration_commit"]
    if not re.fullmatch("[0-9a-f]{40}", source):
        raise ValueError("Missing exact integration commit")
    mods = mc / "mods"
    lock = tomllib.loads((ROOT / "pack.toml").read_text("utf-8"))
    index = verified((ROOT / "index.toml").read_bytes(), "sha256", lock["index"]["hash"], "index")
    files = {f["file"]: f["hash"] for f in tomllib.loads(index.decode())["files"]}
    for slug in PINS:
        key = f"mods/{slug}.pw.toml"
        pin = tomllib.loads(verified((ROOT / key).read_bytes(), "sha256", files[key], key).decode())
        d = pin["download"]
        verified((mods / pin["filename"]).read_bytes(), d["hash-format"], d["hash"], slug)
    exmi = "config/exmi/enable_config.json"
    if json.loads((mc / exmi).read_bytes()) != json.loads((ROOT / exmi).read_bytes()):
        raise ValueError("ExMI overrides differ from the control")
    for jar in mods.glob("*.jar"):
        if (re.match(r"(?i)(jei[-_.]|toomanyrecipeviewers|tmrv)", jar.name)
                or mod_ids(jar) & {"jei", "tmrv", "toomanyrecipeviewers"}):
            raise ValueError(f"Start from stock, found an installed bridge: {jar.name}")
    return {"source": source, "manifest": hashlib.sha256(build).hexdigest(),
            "lock": lock["index"]["hash"]}


def provider(profile, jar=None):
    if profile == "stock":
        if jar:
            raise ValueError("Stock cannot have a bridge")
        return None, None
    url, name, digest, expected = BRIDGES["jemi" if profile == "guarded" else profile]
    if jar:
        data = jar.read_bytes()
    else:
        with urllib.request.urlopen(url + name, timeout=45) as response:
            data = response.read(20 * 1024 * 1024)
    verified(data, "sha512", digest, name)
    if mod_ids(io.BytesIO(data)) != expected:
        raise ValueError(f"{name}: unexpected NeoForge mod IDs")
    return name, data


def stage(mc, profile, jar=None):
    root = mc / "kubejs"
    if any((root / name).exists() for name in (CONFIG, SCRIPT, EXPORT)):
        raise ValueError("Existing trial files or evidence. Use a fresh disposable copy.")
    config = baseline(mc)
    name, data = provider(profile, jar)
    script = (HERE / SCRIPT).read_bytes()
    config.update(schema=1, profile=profile, bridge=name, script=hashlib.sha256(script).hexdigest(),
                  sha512=hashlib.sha512(data).hexdigest() if data else None)
    files = {root / CONFIG: json.dumps(config, indent=2).encode(), root / SCRIPT: script}
    if name:
        files[mc / "mods" / name] = data
    written = []
    try:
        for path, content in files.items():
            path.parent.mkdir(parents=True, exist_ok=True)
            with path.open("xb") as f:
                written.append(path)
                f.write(content)
    except Exception:
        for path in written:
            path.unlink()
        raise
    print(f"Staged {profile}, {name or 'no bridge'}, source {config['source']}. Client not run.")


def compare(paths):
    """Compare captures per profile. Never treat a screenshot, staging receipt or empty run as a pass."""
    builds, runs = set(), {}
    for path in paths:
        for file in sorted(path.glob("*.json")) if path.is_dir() else [path]:
            r = json.loads(file.read_bytes())
            cfg = r["trial"]
            profile = cfg["profile"]
            if cfg.get("schema") != 1 or profile not in ("stock", "jemi", "tmrv", "guarded"):
                raise ValueError(f"Unknown capture: {file.name}")
            expected = None if profile == "stock" else BRIDGES["tmrv" if profile == "tmrv" else "jemi"][2]
            if cfg["sha512"] != expected or r.get("error"):
                raise ValueError(f"{profile}: {r.get('error', 'wrong bridge')}")
            builds.add(tuple(cfg[k] for k in ("source", "manifest", "lock", "script")))
            runs.setdefault(profile, []).append(r)
    if "stock" not in runs or len(builds) != 1:
        raise ValueError("Include the stock control and use the same build, lock and script")
    indexes = {p: [s for s in reports if s.get("categories")] for p, reports in runs.items()}
    if not all(indexes.values()):
        raise ValueError("Missing index capture")
    stock = indexes["stock"][0]["categories"]
    failed, partial = False, not {"jemi", "tmrv"} <= runs.keys()
    for profile, reports in runs.items():
        findings, gaps = set(), []
        for s in indexes[profile]:
            findings.update(s["problems"])
            findings.update("Lost " + k for k, count in stock.items()
                            if count and not s["categories"].get(k))
        for id_ in EXAMPLES:
            transitions = {}
            for s in sorted(indexes[profile], key=lambda x: x["sample"]):
                transitions.setdefault(s["session"], []).append(s["checks"].get(id_, {}).get("unlocked"))
            if not any(False in v and True in v[v.index(False)+1:] for v in transitions.values()):
                gaps.append("no in-session unlock " + id_)
            if not any(r.get("result", {}).get(id_) == "cannot fill" and r["empty"] for r in reports):
                gaps.append("no negative simulation " + id_)
            if not any(r.get("initial", {}).get(id_) == "can fill" and r["matches"] == [id_]
                       and r["wandUnchanged"] for r in reports):
                gaps.append("no matching grid with unchanged wand " + id_)
        for r in reports:
            if "matches" in r and (not r["wandUnchanged"] or len(r["matches"]) != 1):
                findings.add("Unexpected grid or changed wand")
            for key, result in r.get("result", {}).items():
                if result in ("unsupported", "missing or duplicate"):
                    findings.add(f"{key} transfer {result}")
        print(f"{profile}: {len(indexes[profile])} snapshots, {len(findings)} findings, {len(gaps)} gaps")
        for issue in (sorted(findings) + gaps)[:8]:
            print("  " + issue[:160])
        if profile != "stock":
            failed |= bool(findings)
            partial |= bool(gaps)
    if partial:
        print("Partial comparison. Supply stock, JEMI and TMRV captures including unlock and transfer cases.")
    print("Review UI, actual clicks, player separation and crafting separately.")
    return 1 if failed else (2 if partial else 0)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    s = sub.add_parser("stage")
    s.add_argument("profile", choices=["stock", "jemi", "tmrv", "guarded"])
    s.add_argument("minecraft", type=Path)
    s.add_argument("--jar", type=Path)
    c = sub.add_parser("compare")
    c.add_argument("captures", nargs="+", type=Path)
    args = parser.parse_args()
    if args.command == "compare":
        return compare(args.captures)
    stage(args.minecraft, args.profile, args.jar)


if __name__ == "__main__":
    raise SystemExit(main())
