#!/usr/bin/env python3
"""Compare independent native cave-provider control with two tall candidates."""
import argparse
import csv
import json
import math
from collections import Counter
from pathlib import Path

KEY = ("seed", "x", "y", "z", "field")

def read(path, fields, value):
    result = {}
    with path.open(newline="") as stream:
        for row in csv.DictReader(stream):
            key = tuple(row[k] for k in fields)
            if key in result:
                raise ValueError(f"duplicate native sample {key}: {path.name}")
            result[key] = row[value]
    if not result:
        raise ValueError(f"empty sample set: {path.name}")
    return result

def compare(root):
    baseline = read(root / "cave-density-infinity.csv", KEY, "value")
    baseline_biomes = read(root / "cave-biomes-infinity.csv", KEY[:-1], "biome")
    report = {}
    for mode in ("tectonic-caves", "lithosphere-caves"):
        candidate = read(root / f"cave-density-{mode}.csv", KEY, "value")
        biomes = read(root / f"cave-biomes-{mode}.csv", KEY[:-1], "biome")
        if candidate.keys() != baseline.keys() or biomes.keys() != baseline_biomes.keys():
            raise ValueError(f"unmatched native sample keys: {mode}")
        changes = Counter()
        max_delta = {}
        signs = 0
        for key, raw in baseline.items():
            a, b = float(raw), float(candidate[key])
            if not math.isfinite(a) or not math.isfinite(b):
                raise ValueError(f"nonfinite native sample: {key}")
            field = key[-1]
            delta = abs(a-b)
            if delta > 1e-8:
                changes[field] += 1
                max_delta[field] = max(max_delta.get(field,0),delta)
            if field == "finalDensity" and (a > 0) != (b > 0):
                signs += 1
        report[mode] = {
            "samples": len(baseline), "changed_fields": dict(changes),
            "max_absolute_delta": max_delta,
            "final_density_sign_changes": signs,
            "biome_sample_changes": sum(biomes[k]!=v for k,v in baseline_biomes.items()),
            "baseline_biome_counts": dict(Counter(baseline_biomes.values())),
            "candidate_biome_counts": dict(Counter(biomes.values())),
            "deep_density_parity": not changes,
        }
    (root / "tall-cave-comparison.json").write_text(json.dumps(report,indent=2,sort_keys=True)+"\n")
    for mode, result in report.items():
        print(f"TALL_CAVE_COMPARE {mode} density_parity={result['deep_density_parity']} "
              f"changed={sum(result['changed_fields'].values())}/{result['samples']} "
              f"sign_changes={result['final_density_sign_changes']} biome_changes={result['biome_sample_changes']}")
    # A changed cave router is a finding, not a compatibility pass. Retain the
    # full bounded report as the diagnostic artifact even on failure.
    return 0 if all(r["deep_density_parity"] and not r["biome_sample_changes"] for r in report.values()) else 1

def compare_addons(root):
    report = {}
    for mode in ("tectonic-caves", "lithosphere-caves"):
        for suffix, previous in (("-alex", ""), ("-alex-streams", "-alex")):
            label = mode + suffix
            a = read(root / f"cave-density-{mode+previous}.csv", KEY, "value")
            b = read(root / f"cave-density-{label}.csv", KEY, "value")
            ba = read(root / f"cave-biomes-{mode+previous}.csv", KEY[:-1], "biome")
            bb = read(root / f"cave-biomes-{label}.csv", KEY[:-1], "biome")
            if a.keys()!=b.keys() or ba.keys()!=bb.keys():
                raise ValueError(f"unmatched samples: {label}")
            density_changes = sum(not math.isfinite(float(b[k])) or not math.isfinite(float(v))
                                  or abs(float(b[k])-float(v))>1e-8 for k,v in a.items())
            biome_changes = sum(bb[k]!=v for k,v in ba.items())
            unexpected_biomes = sum(bb[k]!=v and (suffix.endswith("streams") or not bb[k].startswith("alexscaves:"))
                                    for k,v in ba.items())
            alex = read(root / f"alex-biomes-{label}.csv", KEY[:-1], "biome")
            alex_changes = None
            if previous:
                baseline_alex = read(root / f"alex-biomes-{mode+previous}.csv", KEY[:-1], "biome")
                alex_changes = sum(baseline_alex.get(k)!=alex.get(k) for k in baseline_alex.keys()|alex.keys())
            report[label] = {"density_changes":density_changes,"density_samples":len(a),
                             "biome_changes":biome_changes,"unexpected_biome_changes":unexpected_biomes,
                             "alex_biome_counts":dict(Counter(alex.values())), "streams_alex_sample_changes":alex_changes}
            print(f"ADDON_NATIVE_COMPARE {label}: density_changes={density_changes}, "
                  f"unexpected_biome_changes={unexpected_biomes}, alex_selection_changes={alex_changes}")
    (root / "tall-cave-addon-comparison.json").write_text(json.dumps(report,indent=2,sort_keys=True)+"\n")
    return 0 if all(not (r["density_changes"] or r["unexpected_biome_changes"] or r["streams_alex_sample_changes"])
                    for r in report.values()) else 1

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("report",type=Path)
    parser.add_argument("--addons",action="store_true")
    args=parser.parse_args()
    raise SystemExit(compare_addons(args.report) if args.addons else compare(args.report))
