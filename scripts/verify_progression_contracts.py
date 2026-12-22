#!/usr/bin/env python3
"""Pack-facing native Progression content contracts.

Shared by legacy source tests and the immutable selected-archive check. The
pack validates actual installed content; upstream owns Java behavior tests.
"""
import argparse
import json
from pathlib import Path
from first_party_runtime import ROOT, selected, fetch_release_jar
MXP = "tyr_progression:mxp"
MONK_RESOURCE = "data/tyr_progression/tyr_progression/paths/monk.json"
TRANSFORM = "io/github/heatwaveqc/tmm/transformations/"
BLOOD = TRANSFORM + "vampire/JAWRBottleInterop"
BLOOD_POLICY = TRANSFORM + "vampire/BloodBottlePolicy"
BLOOD_PROBE = TRANSFORM + "adapters/JAWRVampireProbe"
TRANSFORMATION_CLASSES = tuple(TRANSFORM+x for x in ("core/FormResolver","core/TransitionPolicy","core/ProgressionNativeSnapshot","magic/MahouCatalystDustBridge","magic/MahouCatalystDustPolicy","mixin/MahouCatalystExchangeMixin"))

def require(value, message="Classic Monk contract changed"):
    if not value:
        raise ValueError(message)

def equal(expected, actual, message="Classic Monk contract changed"):
    require(expected == actual, message)

def not_in(item, collection):
    require(item not in collection)

def contains(item, collection):
    require(item in collection)

def greater(value, minimum):
    require(value > minimum)

def verify_classic_monk(path):
    skills = {s["id"]: s for s in path["skills"]}
    milestones = {m["id"] for m in path["milestones"]}
    equal(len(skills), len(path["skills"]))
    equal(len(milestones), len(path["milestones"]))
    equal(MXP, path["xp_channel"])
    conditions = path["mastery_completion"]["when"]["conditions"]
    paid = {c["id"]: c["minimum"] for c in conditions if c["type"] == "skill_rank"}
    deeds = {c["id"] for c in conditions if c["type"] == "milestone"}
    equal(53, len(conditions))
    equal(28, len(paid))
    equal(125, sum(paid.values()))
    equal(24, len(deeds))
    equal({"minecraft:end/kill_dragon"}, {c["id"] for c in conditions if c["type"] == "advancement"})
    contains("tyr_progression:classic/wither_trial", deeds)
    for sid, skill in skills.items():
        require(sid.startswith("tyr_progression:classic/"))
        equal(MXP, skill.get("level_system", path["xp_channel"]))
        equal(MXP, skill.get("xp_channel", path["xp_channel"]))
        greater(skill["max_rank"], 0)
        require(skill["effects"], "No no-op skill")
        require(set(skill.get("requires_skills", [])) <= skills.keys())
        require(set(skill.get("requires_milestones", [])) <= deeds)
        if skill["base_cost"] == 0:
            require(skill["auto_achievements"])
            require(set(skill["auto_achievements"]) <= deeds)
            not_in(sid, paid)
        else:
            equal(1, skill["base_cost"])
            equal(0, skill["step_cost"])
            equal(skill["max_rank"], paid[sid])
    equal(set(paid), {s["id"] for s in skills.values() if s["base_cost"] > 0})
    for name in ("iron_palm", "fist_tempo", "forceful_palm", "flying_kick", "aqua_affinity"):
        effect = skills["tyr_progression:classic/" + name]["effects"][0]
        require(effect["empty_hand"])
        require(effect["unarmored"])
    for name in ("swift_step", "natural_armor", "natural_toughness", "inner_reservoir"):
        require(skills["tyr_progression:classic/" + name]["effects"][0]["unarmored"])
    generator = path["harvest_generation"][0]
    equal(["minecraft:wooden_pickaxe", "minecraft:stone_pickaxe",
                      "minecraft:iron_pickaxe", "minecraft:diamond_pickaxe"], generator["prefer_tools"])
    contains("minecraft:netherite_pickaxe", generator["exclude_tools"])
    require(generator["unarmored"])
    equal(4, len(deeds - milestones))
    require(all(s.startswith("tyr_progression:harvest/") for s in deeds - milestones))
    equal(20, path["training_mxp"]["ordinary_kill_per_hp"])
    equal(100, path["training_mxp"]["strict_fist_kill_per_hp"])

    verify_mxp_monk(path)

def verify_mxp_monk(path):
    equal(MXP,path["training_mxp"]["system"])
    equal(MXP,path["mastery_stages"]["system"])
    require(all(row["system"]==MXP for row in path["unified_mxp_sources"]),"Noncanonical Monk XP source")
    ids={skill["id"] for skill in path["skills"]}
    not_in("tyr_progression:spirit_projectile",ids)
    not_in("tyr_progression:creative_flight",ids)

def verify_blood_source(root=ROOT):
    # Read the source that is actually selected, never archived transformations.
    native=root/"compat/progression/src/main/java"
    source=(native/(BLOOD+".java")).read_text()
    required=("Observation.PRESENT","JAWRVampireProbe","BloodBottlePolicy.isOrdinary",
              'resolveMarker("getCHICKEN_BLOOD")','resolveMarker("getVAMPIRE_BLOOD")')
    require(all(x in source for x in required),"Selected blood bridge lost strict component/probe guard")
    require(not any(x in source for x in ("VampireNativeAccess.jawrVampireData","MxpService.","com.teamlapen.")),"Blood bridge restores legacy faction or direct XP")
    require("JAWRBottleInterop.register();" in (native/(TRANSFORM+"TransformationsMod.java")).read_text(),"Selected blood bridge not registered")

def verify_blood_archive(z):
    # Constant-pool markers are structural corroboration, not proof of
    # conditional execution. The exact release source review and product
    # tests must cover strict component gates and no direct MXP award.
    for name in (BLOOD,BLOOD_POLICY,BLOOD_PROBE,TRANSFORM+"TransformationsMod"):
        require(z.namelist().count(name+".class")==1,"Missing/duplicate selected blood class: "+name)
    data=z.read(BLOOD+".class")
    required=(BLOOD_POLICY,BLOOD_PROBE,"PRESENT","isOrdinary","getCHICKEN_BLOOD","getVAMPIRE_BLOOD")
    require(all(x.encode() in data for x in required),"Released blood bridge marker/reference missing")
    require(not any(x in data for x in (b"VampireNativeAccess",b"MxpService",b"com/teamlapen/")),"Released blood bridge references retired faction or direct XP")
    require(BLOOD.encode() in z.read(TRANSFORM+"TransformationsMod.class"),"Released transformations missing blood bridge reference")

def verify_inert_catalog(data):
    # A retired Tyz preview is not a live Path definition. If retained,
    # it must remain inert; approved native Path content is validated
    # separately and is not constrained by this historical preview.
    require(data.get("status")=="source_ready_not_active","Historical form preview activated")
    skills=data["skills"]
    require(len(skills)==data["skillCount"]==37,"Historical form preview inventory changed")
    require(len({row["id"] for row in skills})==37 and all(row["active"] is False for row in skills),"Historical preview duplicate/active skill")

def verify_transformation_source(root=ROOT):
    base=root/"compat/progression/src/main"
    for name in TRANSFORMATION_CLASSES:
        require((base/"java"/(name+".java")).is_file(),"Selected transformation source missing: "+name)
    cfg=json.loads((base/"resources/tmm_transformations.mixins.json").read_text())
    require(cfg["mixins"].count("MahouCatalystExchangeMixin")==1,"Selected native Mahou hook missing/duplicate")
    catalog=base/"resources/tyr-form-skills.json"
    if catalog.is_file():
        data=json.loads(catalog.read_text())
        verify_inert_catalog(data)
        equal(data,json.loads((root/"compat/progression/design/jawr-forms/catalog.json").read_text()),"Historical catalog and preview differ")

def verify_transformations_archive(z):
    for name in TRANSFORMATION_CLASSES:
        require(z.namelist().count(name+".class")==1,"Selected transformation archive missing/duplicate: "+name)
    catalog="tyr-form-skills.json"
    if catalog in z.namelist():
        require(z.namelist().count(catalog)==1,"Duplicate historical form preview")
        verify_inert_catalog(json.loads(z.read(catalog)))

def verify_archive(z, path_blobs=None):
    require(z.namelist().count(MONK_RESOURCE)==1,"Missing/duplicate selected Monk JSON")
    if path_blobs is None:
        verify_classic_monk(json.loads(z.read(MONK_RESOURCE)))
    else:
        # Released content is the product-owned, exact reviewed nine-Path source.
        # Do not apply the historical Classic-only inventory to the expanded Monk.
        from first_party_runtime import git_blob_sha
        prefix = "data/tyr_progression/tyr_progression/paths/"
        names = [n for n in z.namelist() if n.startswith(prefix) and n.endswith(".json")]
        require(bool(path_blobs) and len(names)==len(set(names)) and set(names)=={prefix+n for n in path_blobs}, "Released Path inventory differs from reviewed source")
        for name, expected in path_blobs.items():
            require(git_blob_sha(z.read(prefix+name))==expected, "Released Path differs from reviewed source: "+name)
        verify_mxp_monk(json.loads(z.read(MONK_RESOURCE)))
    require(not any(n.endswith("/TyzMonkBridge.class") for n in z.namelist()),"Retired Tyz Monk class bundled")
    verify_blood_archive(z)
    verify_transformations_archive(z)

def main():
    from verify_extracted_products import mode, verify_receipts, verify_product_jar
    from verify_unified_progression import verify_selection
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("action",choices=("blood","monk","unified","transformations"))
    args=p.parse_args()
    verify_selection()
    if mode()=="legacy":
        if args.action in ("unified","transformations"):
            verify_transformation_source()
        if args.action=="blood":
            verify_blood_source()
        elif args.action=="monk":
            base=ROOT/"compat/progression"
            monk=json.loads((base/"src/main/resources"/MONK_RESOURCE).read_text())
            equal(monk,json.loads((base/"design/tree-drafts/classic-monk-v1/monk.json").read_text()))
            verify_classic_monk(monk)
        print("PASS selected source contracts; runtime untested")
    else:
        pins=verify_receipts()
        directory,mod,jar=next(x for x in selected() if x[1]=="tyr_progression")
        fetch_release_jar(directory,mod,jar,pins[mod])
        verify_product_jar(jar,mod,pins)
        print("PASS actual selected release archive contracts; upstream source/behavior review and runtime QA remain distinct")

if __name__=="__main__":
    main()
