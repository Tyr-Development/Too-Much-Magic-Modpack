#!/usr/bin/env python3
"""Bounded candidate byte audit, separate from metadata discovery; never installs or executes JARs."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import tempfile
import tomllib
from urllib.parse import unquote, urlsplit, quote
from urllib.request import Request, build_opener
from zipfile import ZipFile

from survey_third_party_versions import ROOT, MR, NoRedirect, metadata, mr_version, inventory

MAX_FILE = 64 * 1024 * 1024
MAX_TOTAL = 512 * 1024 * 1024
MAX_TOML = 512 * 1024


def inspect(row, target, pin, remaining):
    if row["provider"] != "modrinth" or not all(re.fullmatch(r"[A-Za-z0-9]+", row[k]) for k in ("project", "version")):
        raise ValueError("unapproved provider identity")
    if pin["filename"] != row["from"] or pin["identities"].get("modrinth", {}).get("project") != row["project"]:
        raise ValueError("baseline identity mismatch")
    v = mr_version(metadata(MR + "/version/" + quote(row["version"], safe="")), target["minecraft"])
    if (v["project"], v["version"], v["filename"], v["hashes"]) != (row["project"], row["version"], row["to"], row["hashes"]) or not v["compatible"] or v["channel"] != "release":
        raise ValueError("candidate metadata changed")
    u = urlsplit(v["url"])
    expected = "/data/" + v["project"] + "/versions/" + v["version"] + "/" + v["filename"]
    if u.scheme != "https" or u.netloc != "cdn.modrinth.com" or unquote(u.path) != expected or u.query or u.fragment:
        raise ValueError("unapproved artifact URL")
    size = v["size"]
    if size > min(MAX_FILE, remaining):
        raise ValueError("size budget exceeded")
    digests = {name: hashlib.new(name) for name in ("sha1", "sha256", "sha512")}
    count = 0
    with tempfile.TemporaryFile() as jar:
        with build_opener(NoRedirect()).open(Request(v["url"], headers={"User-Agent":"heatwaveqc/TMM-provider-audit/1.0"}), timeout=20) as response:
            while True:
                block = response.read(65536)
                if not block:
                    break
                count += len(block)
                if count > size:
                    raise ValueError("artifact exceeds advertised size")
                for h in digests.values():
                    h.update(block)
                jar.write(block)
        hashes = {k: h.hexdigest() for k,h in digests.items()}
        if count != size or any(hashes[k] != val for k,val in row["hashes"].items()):
            raise ValueError("artifact digest or size mismatch")
        result = {"bytes": count, "hashes": hashes, "status": "hash_verified_native_unresolved"}
        try:
            jar.seek(0)
            with ZipFile(jar) as z:
                name = "META-INF/neoforge.mods.toml"
                info = z.getinfo(name)
                if info.file_size > MAX_TOML or sum(i.filename == name for i in z.infolist()) != 1:
                    raise ValueError("native metadata size or ambiguity")
                with z.open(info) as f:
                    native = tomllib.loads(f.read(MAX_TOML + 1).decode("utf-8"))
                if not isinstance(native.get("mods"), list) or not native["mods"]:
                    raise ValueError("missing native mod IDs")
                result.update(status="hash_verified_native_metadata_read",
                              mods=[{"modId":m.get("modId"),"version":m.get("version")} for m in native["mods"]],
                              dependencies=native.get("dependencies",{}),
                              loader_version=native.get("loaderVersion"))
        except (KeyError, ValueError, UnicodeError, OSError, RuntimeError, TypeError) as exc:
            result["native_hold"] = type(exc).__name__
        return result


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--output", type=Path, required=True)
    args = p.parse_args()
    doc = json.loads((ROOT / "docs/qa/provider-targets-20261204.json").read_text())
    if hashlib.sha256((ROOT / "index.toml").read_bytes()).hexdigest() != doc["index_sha256"]:
        raise SystemExit("baseline index changed; freeze a new target matrix")
    target, pins = inventory(ROOT)
    pins = {x["slug"]: x for x in pins}
    selected = [x for x in doc["candidates"] if x["status"] == "candidate_metadata_only"]
    if len(selected) != 23 or len({x["slug"] for x in selected}) != 23:
        raise SystemExit("unexpected audit scope")
    remaining = MAX_TOTAL
    results = []
    for row in selected:
        # Reserve advertised size before retrieval; even failed attempts count
        # against the maximum by reserving the maximum file size if uncertain.
        if remaining < MAX_FILE:
            result = {"status":"audit_hold","reason":"aggregate budget"}
        else:
            try:
                result = inspect(row, target, pins[row["slug"]], remaining)
                remaining -= result["bytes"]
            except Exception as exc:
                remaining -= MAX_FILE
                result = {"status":"audit_hold","reason":type(exc).__name__}
        results.append({"slug":row["slug"],"project":row["project"],"version":row["version"],**result})
        print(row["slug"],result["status"],json.dumps(result.get("hashes",{}),sort_keys=True),result.get("reason",""))
    args.output.write_text(json.dumps({"source_survey":doc["run"],"index_sha256":doc["index_sha256"],"rows":results,
                                     "limit":"native dependency declarations only; no ABI/range/side or reverse closure approval"},
                                    indent=2,sort_keys=True,default=str)+"\n")
    print("audit counts",json.dumps({k:sum(r["status"]==k for r in results) for k in sorted({r["status"] for r in results})}))


if __name__ == "__main__":
    main()
