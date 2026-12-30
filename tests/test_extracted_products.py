"""Offline transition invariants; synthetic release identity never claims real acceptance."""
import hashlib
import json
import shutil
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
import zipfile
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"scripts"))
from verify_extracted_products import mode, verify_product_jar, verify_receipts, verify_pack_resource_retention, DONOR_RECEIPT, CORE, NEWBIE, FORMS, ENCHANTING, SCROLL_SLOTS
from verify_progression_contracts import MONK_RESOURCE, BLOOD, BLOOD_POLICY, BLOOD_PROBE, TRANSFORM, TRANSFORMATION_CLASSES
from first_party_runtime import git_blob_sha, release_pins
from verify_extracted_products import STORAGE_TAGS, verify_library_dependency

ROOT = Path(__file__).resolve().parents[1]
LOCALE_REVIEW = json.loads((ROOT / DONOR_RECEIPT).read_text())["resource_review"]["progression"]

class ExtractedProductsTest(unittest.TestCase):
    def test_retained_pack_resources(self):
        root = Path(__file__).resolve().parents[1]
        verify_pack_resource_retention(root)
        report = json.loads((root / DONOR_RECEIPT).read_text())
        rows = [row for row in report["rows"] if row["disposition"] == "pack_exact_indexed"]
        with tempfile.TemporaryDirectory() as tmp:
            dest = Path(tmp)
            for path in [DONOR_RECEIPT, "index.toml", *[row["pack_path"] for row in rows]]:
                target = dest / path
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(root / path, target)
            verify_pack_resource_retention(dest)
            path = dest / rows[0]["pack_path"]
            path.unlink()
            with self.assertRaisesRegex(ValueError, "Missing retained"):
                verify_pack_resource_retention(dest)
            shutil.copyfile(root / rows[0]["pack_path"], path)
            path.write_bytes(path.read_bytes() + b"\n")
            with self.assertRaisesRegex(ValueError, "Changed or unindexed"):
                verify_pack_resource_retention(dest)

    def test_runtime_library_floor(self):
        dep = {"modId": "tyr_library", "versionRange": "[0.2.1,)", "ordering": "AFTER",
               "side": "BOTH", "type": "required"}
        for tag in ("v0.2.1", "v0.3.0", "v0.10.0", "v1.0.0"):
            verify_library_dependency([dep], tag, "tmm_economy")
        for tag in ("v0.2.0", "v0.2.1-dev", "v0.3", "vlatest"):
            with self.subTest(tag=tag), self.assertRaises(ValueError):
                verify_library_dependency([dep], tag, "tmm_economy")
        for deps in ([], [dep, dep], [dict(dep, type="optional")], [dict(dep, side="CLIENT")],
                     [dict(dep, ordering="NONE")], [dict(dep, versionRange="[0.2.1]")],
                     [dict(dep, versionRange="[0.2.0,)")], [dict(dep, versionRange="(0.2.1,)")]):
            with self.subTest(deps=deps), self.assertRaises(ValueError):
                verify_library_dependency(deps, "v0.3.0", "tmm_economy")

    def test_attribution_requires_library_040(self):
        dep = {"modId": "tyr_library", "versionRange": "[0.4.0,)", "ordering": "AFTER",
               "side": "BOTH", "type": "required"}
        for tag in ("v0.4.0", "v0.10.0"):
            verify_library_dependency([dep], tag, "tyr_progression")
        for tag in ("v0.3.9", "v0.4.0-dev"):
            with self.subTest(tag=tag), self.assertRaises(ValueError):
                verify_library_dependency([dep], tag, "tyr_progression")
        with self.assertRaises(ValueError):
            verify_library_dependency([dict(dep, versionRange="[0.2.1,)")], "v0.4.0", "tyr_progression")
        with self.assertRaises(ValueError):
            verify_library_dependency([dep], "v0.4.0", "tmm_economy")

    def test_transferred_release_owners(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            path = root / "manifest/first-party-runtime.json"
            path.parent.mkdir()
            data = json.loads((ROOT / "manifest/first-party-runtime.json").read_text())
            pins = {row["mod_id"]: row["release"] for row in data["modules"] if "release" in row}
            for owner in ("heatwaveqc", "Tyr-Development"):
                for mod in ("tyr_library", "tyr_progression", "tmm_economy", "traders_vengeance", "tyr_prefab"):
                    pins[mod]["repository"] = owner + "/" + pins[mod]["repository"].split("/")[1]
                path.write_text(json.dumps(data))
                self.assertEqual(mode(root), "release")
            pins["tmm_safe_spawn"]["repository"] = "heatwaveqc/Tyr-Utilities"
            path.write_text(json.dumps(data))
            with self.assertRaises(ValueError):
                release_pins(root)
            pins["tmm_safe_spawn"]["repository"] = "Tyr-Development/Tyr-Utilities"
            for repo in ("Tyr-Development/Tyr-Economy", "other/Tyr-Library", "heatwaveqc/unrelated"):
                pins["tyr_library"]["repository"] = repo
                path.write_text(json.dumps(data))
                with self.assertRaises(ValueError):
                    release_pins(root)

    def test_runtime_receipts_must_match_published_pins(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            manifest = "manifest/first-party-runtime.json"
            report = "docs/qa/provider-refresh-20261204.json"
            for path in (manifest, report):
                (root / path).parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(ROOT / path, root / path)
            for row in json.loads((root / manifest).read_text())["modules"]:
                path = Path(row["directory"]) / "gradle.properties"
                (root / path).parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(ROOT / path, root / path)
            with patch("verify_extracted_products.verify_pack_resource_retention"):
                verify_receipts(root)
                for mod, key, bad in (("tyr_library", "sha256", "0" * 64),
                                      ("tyr_library", "immutable", False),
                                      ("tyr_progression", "public_verification_run", None),
                                      ("tmm_economy", "library_sha256", "0" * 64)):
                    data = json.loads((ROOT / report).read_text())
                    data["first_party_release_receipts"][mod][key] = bad
                    (root / report).write_text(json.dumps(data))
                    with self.subTest(mod=mod, key=key), self.assertRaises(ValueError):
                        verify_receipts(root)

    def test_atomic_pair(self):
        with patch("verify_extracted_products.release_pins",return_value={}):
            self.assertEqual(mode(),"legacy")
        with patch("verify_extracted_products.release_pins",return_value={"tmm_economy":{"repository":"heatwaveqc/Tyr-Economy"}}):
            with self.assertRaisesRegex(ValueError,"reviewed pair"):
                mode()
        with patch("verify_extracted_products.release_pins",return_value={"tmm_economy":{"repository":"heatwaveqc/Tyr-Economy"},"tyr_progression":{"repository":"heatwaveqc/Tyr-Progression"}}):
            self.assertEqual(mode(),"release")
        with self.assertRaises(ValueError):
            # Current legacy fixture must never be accepted as reviewed releases.
            with patch("verify_extracted_products.mode",return_value="legacy"):
                verify_receipts()

    def test_economy_archive_ownership(self):
        with tempfile.TemporaryDirectory() as tmp:
            jar=Path(tmp)/"economy.jar"
            for case in ("valid","wrong_library","duplicate_recipe","transferred_mixin","bundled_library","duplicate_locale","missing_locale","missing_storage_tag","changed_storage_tag"):
                with zipfile.ZipFile(jar,"w") as z:
                    version="0.1.0" if case=="wrong_library" else "0.2.0"
                    z.writestr("META-INF/neoforge.mods.toml",'[[mods]]\nmodId="tmm_economy"\n[[dependencies.tmm_economy]]\nmodId="tyr_library"\ntype="required"\nside="BOTH"\nordering="AFTER"\nversionRange="['+version+']"\n[[mixins]]\nconfig="tmm_economy.mixins.json"\n[[mixins]]\nconfig="tmm_economy_curious_layout.mixins.json"\n')
                    z.writestr("tyr_progression/curious_scroll_catalogue.json",json.dumps({"schema":1,"coin_emc":16,"entries":[{"slot":slot} for slot in sorted(SCROLL_SLOTS)]}))
                    for slot in SCROLL_SLOTS:
                        z.writestr("assets/tyr_progression/models/item/curious_scroll_"+slot+".json","{}")
                    runtime="io/github/heatwaveqc/tmm/economy/runtime/curios/"
                    for cls in ("CuriousScrollRegistration","CuriousPlayerLayout","CuriousScrollItem"):
                        z.writestr(runtime+cls+".class",b"fixture")
                    layout_mixins=["CuriosPlayerDefinitionsMixin","CataclysmCuriousAliasMixin","CuriosLegacyInventoryMixin"]
                    pkg="io.github.heatwaveqc.tmm.economy.runtime.curios.mixin"
                    z.writestr("tmm_economy_curious_layout.mixins.json",json.dumps({"package":pkg,"plugin":pkg+".CuriousLayoutMixinPlugin","mixins":layout_mixins}))
                    for name in layout_mixins:
                        z.writestr(runtime+"mixin/"+name+".class",b"fixture")
                    if case != "missing_locale":
                        z.writestr(LOCALE_REVIEW["locale_path"],json.dumps(LOCALE_REVIEW["locale_keys"] if case=="duplicate_locale" else {}))
                    names=["StoredResourceGuardMixin"]
                    if case=="transferred_mixin": names.append("PortableAnvilOpenMixin")
                    z.writestr("tmm_economy.mixins.json",json.dumps({"package":"test.mixin","mixins":names,"plugin":"io.github.heatwaveqc.tmm.economy.mixin.EconomyEnchantingMixinPlugin"}))
                    z.writestr("test/mixin/StoredResourceGuardMixin.class",b"fixture")
                    if case=="duplicate_recipe": z.writestr("data/tmm_economy/recipe/arcane_discrimination.json","{}")
                    if case=="bundled_library": z.writestr("io/github/heatwaveqc/tyr/library/Duplicate.class",b"fixture")
                    for name in STORAGE_TAGS:
                        if case=="missing_storage_tag" and name==STORAGE_TAGS[0]: continue
                        data=(ROOT/"kubejs/data"/name).read_bytes()
                        if case=="changed_storage_tag" and name==STORAGE_TAGS[0]: data=b'{"replace":true,"values":[]}'
                        z.writestr("data/"+name,data)
                pins={"tyr_library":{"tag":"v0.2.0"},"tmm_economy":{"filename":jar.name,"size":jar.stat().st_size,"sha256":hashlib.sha256(jar.read_bytes()).hexdigest()}}
                if case=="valid": verify_product_jar(jar,"tmm_economy",pins)
                else:
                    with self.assertRaises(ValueError): verify_product_jar(jar,"tmm_economy",pins)

    def test_progression_archive_coverage(self):
        with tempfile.TemporaryDirectory() as tmp:
            jar=Path(tmp)/"progression.jar"
            fixture=json.loads((Path(__file__).parent/"fixtures/classic-monk-cutover-reference.json").read_text())
            path_blobs={"monk.json":git_blob_sha(json.dumps(fixture).encode())}
            for case in ("valid","missing_recipe","missing_mixin_class","missing_monk","wrong_mxp","missing_bio_mutagen","wrong_bio_mutagen","missing_blood","unsafe_blood","missing_transform","active_preview","missing_locale","changed_locale"):
                with zipfile.ZipFile(jar,"w") as z:
                    header='[[mods]]\nmodId="tyr_progression"\n[[dependencies.tyr_progression]]\nmodId="tyr_library"\ntype="required"\nside="BOTH"\nordering="AFTER"\nversionRange="[0.2.0]"\n'
                    for k,(name,mixins,client,plugin) in enumerate((
                        ("tyr_progression_mxp.mixins.json",CORE,set(),None),
                        ("tyr_progression.mixins.json",NEWBIE,set(),None),
                        ("tmm_transformations.mixins.json",FORMS,{"DracolichModelLoadMixin","DracolichDragonModelMixin","DracolichGlowLayerMixin","DracolichArmorLayerMixin"},"io.github.heatwaveqc.tmm.transformations.mixin.DracolichMixinPlugin"),
                        ("tyr_progression_enchanting.mixins.json",ENCHANTING,set(),None))):
                        header+='[[mixins]]\nconfig="'+name+'"\n'
                        cfg={"package":"test.mixin"+str(k),"mixins":sorted(mixins),"client":sorted(client),"plugin":plugin}
                        z.writestr(name,json.dumps(cfg))
                        for m in mixins | client:
                            if case=="missing_mixin_class" and m=="PortableAnvilOpenMixin": continue
                            z.writestr("test/mixin"+str(k)+"/"+m+".class",b"fixture")
                    z.writestr("META-INF/neoforge.mods.toml",header)
                    monk=json.loads((Path(__file__).parent/"fixtures/classic-monk-cutover-reference.json").read_text())
                    if case=="wrong_mxp": monk["training_mxp"]["system"]="tmm_mxp:legacy"
                    if case!="missing_monk": z.writestr(MONK_RESOURCE,json.dumps(monk))
                    if case!="missing_blood":
                        markers=" ".join((BLOOD_POLICY,BLOOD_PROBE,"PRESENT","isOrdinary","getCHICKEN_BLOOD","getVAMPIRE_BLOOD"))
                        if case=="unsafe_blood": markers+=" MxpService"
                        z.writestr(BLOOD+".class",markers.encode())
                    z.writestr(BLOOD_POLICY+".class",b"fixture")
                    z.writestr(BLOOD_PROBE+".class",b"fixture")
                    z.writestr(TRANSFORM+"TransformationsMod.class",BLOOD.encode())
                    for name in TRANSFORMATION_CLASSES:
                        if case=="missing_transform" and name.endswith("/TransitionPolicy"): continue
                        z.writestr(name+".class",b"fixture")
                    catalog={"status":"source_ready_not_active","skillCount":37,
                             "skills":[{"id":str(i),"active":case=="active_preview" and i==0} for i in range(37)]}
                    z.writestr("tyr-form-skills.json",json.dumps(catalog))
                    if case != "missing_locale":
                        locale = dict(LOCALE_REVIEW["locale_keys"])
                        if case == "changed_locale": locale[next(iter(locale))] = "changed"
                        z.writestr(LOCALE_REVIEW["locale_path"],json.dumps(locale))
                    z.writestr("io/github/heatwaveqc/tyr/progression/enchanting/EnchantingModule.class",b"fixture")
                    z.writestr("io/github/heatwaveqc/tyr/progression/core/ProgressionApi.class",b"fixture")
                    if case!="missing_recipe": z.writestr("data/tmm_economy/recipe/arcane_discrimination.json","{}")
                    from verify_quick_repairs import BIO_MUTAGEN
                    recipe={"type":"minecraft:crafting_shapeless","ingredients":[{"item":"minecraft:moss_block"}]*4+[{"item":"minecraft:rotten_flesh"}]*4+[{"item":"minecraft:spider_eye"}],"result":{"id":"tyr_progression:bio_mutagen","count":1}}
                    if case=="wrong_bio_mutagen": recipe["ingredients"][0]={"item":"minecraft:dirt"}
                    if case!="missing_bio_mutagen": z.writestr(BIO_MUTAGEN,json.dumps(recipe))
                pins={"tyr_library":{"tag":"v0.2.0"},"tyr_progression":{"filename":jar.name,"size":jar.stat().st_size,"sha256":hashlib.sha256(jar.read_bytes()).hexdigest()}}
                if case=="valid": verify_product_jar(jar,"tyr_progression",pins,path_blobs=path_blobs)
                else:
                    with self.assertRaises((ValueError, AssertionError)): verify_product_jar(jar,"tyr_progression",pins,path_blobs=path_blobs)

if __name__=="__main__": unittest.main()
