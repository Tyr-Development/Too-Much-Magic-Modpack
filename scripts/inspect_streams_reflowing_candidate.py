#!/usr/bin/env python3
"""Fetch and inspect a public, exact-version Streams candidate; no mod execution."""
import argparse
import hashlib
import json
import subprocess
import tomllib
import urllib.request
import zipfile
from pathlib import Path

VERSION = "7KEOHG7c"
SHA512 = "51c87a6011ee8fae6c29c695a5c11bdd6f160e820b2a1029a8fde242763368b2d2a505177fb4dba8f75293bce136bad9a93652c6861be09d0e3cfcc5cae17521"
FILENAME = "StreamsReflowing-1.21.1-neoforge-2.17.4.jar"
URL = "https://cdn.modrinth.com/data/oLS8HdJ1/versions/" + VERSION + "/" + FILENAME

def download(url):
    request = urllib.request.Request(url, headers={"User-Agent": "TooMuchMagic/worldgen-audit (github.com/heatwaveqc/Too-Much-Magic-Modpack)"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return response.read()

def inspect(work, report):
    version = json.loads(download("https://api.modrinth.com/v2/version/" + VERSION))
    if version["id"] != VERSION or "1.21.1" not in version["game_versions"] or "neoforge" not in version["loaders"]:
        raise ValueError("unexpected provider version metadata")
    files = [f for f in version["files"] if f["filename"] == FILENAME and f["url"] == URL]
    if len(files) != 1:
        raise ValueError("unexpected provider download identity")
    expected = files[0]["hashes"]["sha512"]
    data = download(URL)
    actual = hashlib.sha512(data).hexdigest()
    if expected != SHA512 or actual != SHA512:
        raise ValueError("Streams archive does not match publisher digest")
    work.mkdir(parents=True,exist_ok=True)
    report.mkdir(parents=True,exist_ok=True)
    path = work / FILENAME
    path.write_bytes(data)
    with zipfile.ZipFile(path) as jar:
        if jar.testzip() is not None:
            raise ValueError("Streams archive CRC failure")
        native = tomllib.loads(jar.read("META-INF/neoforge.mods.toml").decode())
        configs = [n for n in jar.namelist() if n.endswith(".mixins.json") or n.endswith("mixins.json")]
        mixins = {}
        for name in configs:
            cfg = json.loads(jar.read(name))
            package = cfg.get("package","")
            mixins[name] = {"package":package, **{side:cfg.get(side,[]) for side in ("mixins","server","client")}}
        # Keep only names/annotation target metadata, not disassembly or binaries.
        # This is a discovery inventory; no claim that listed injections apply.
        targets = {}
        for cfg in mixins.values():
            for relative in cfg["mixins"]+cfg["server"]:
                cls = cfg["package"]+"."+relative
                result = subprocess.run(["javap","-v","-p","-classpath",str(path),cls],capture_output=True,text=True,check=True)
                lines = result.stdout.splitlines()
                target_lines = []
                for i,line in enumerate(lines):
                    if "org.spongepowered.asm.mixin.Mixin(" in line:
                        target_lines.extend(s.strip() for s in lines[i:i+8] if "value=" in s or "targets=" in s)
                targets[cls] = target_lines
        receipt = {"version":VERSION,"filename":FILENAME,"sha512":actual,
                   "mods":native.get("mods",[]),"dependencies":native.get("dependencies",{}),
                   "modrinth_dependencies":version.get("dependencies",[]),
                   "mixins":mixins,"common_server_mixin_targets":targets}
        (report/"streams-candidate-inventory.json").write_text(json.dumps(receipt,indent=2,sort_keys=True)+"\n")
    print(f"STREAMS_CANDIDATE {VERSION} sha512={actual} mixin_configs={len(configs)} common_server_classes={len(targets)}; discovery only, no application test")

if __name__ == "__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--work",type=Path,required=True)
    parser.add_argument("--report",type=Path,required=True)
    args=parser.parse_args()
    inspect(args.work,args.report)
