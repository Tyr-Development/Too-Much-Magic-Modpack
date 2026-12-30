#!/usr/bin/env python3
"""Pack-facing release transition checks for the coupled Economy/Progression cutover.

Source evidence and release identity must be reviewed independently. Archive
inspection is not proof of mixin plugin activation or gameplay acceptance.
"""
import argparse
import hashlib
import json
import re
import tomllib
import zipfile
from pathlib import Path
from first_party_runtime import ROOT, release_pins, release_repository, selected, fetch_release_jar, verify_release_jar, git_blob_sha

PRODUCTS = ("tmm_economy", "tyr_progression")
ENCHANTING = {"ApothicPersonalFilterMixin", "EidolonPersonalFilterMixin", "PortableEnchantingOpenMixin",
              "PortableEnchantingLegacyMenuMixin", "PortableEnchantingLegacyBooksMixin", "PortableAnvilOpenMixin"}
CORE = {"MxpArsResolverMixin","MxpIronsCastMixin","ForgeRitualManagerMixin",
        "MalumTotemRitualMixin","MalumGeasRitualMixin","AstralPlayerAttunementMixin"}
NEWBIE = {"InventoryReservationMixin","MonkFortuneMixin","HunterLootingMixin","HunterRareLootMixin","VirtualElytraItemExtensionMixin"}
FORMS = {"GoetyDracolichAcquisitionMixin","ForbiddenMagicDracolichAcquisitionMixin","DragonSurvivalDeathRepeatMixin",
         "BotaniaThermalilyFiftyEndoflamesMixin","BotaniaThermalilyNoCooldownMixin","NewbieVampireAcquisitionMixin",
         "NewbieWerewolfAcquisitionMixin","NewbieDragonAcquisitionMixin","MahouCatalystExchangeMixin"}
REVIEW_FIELDS = {"upstream_checks","provider_lock_parity","ownership_review","rights_review"}
HEX = re.compile(r"[0-9a-f]{64}")

def mode(root=ROOT):
    pins = release_pins(root)
    present = set(PRODUCTS) & pins.keys()
    if not present:
        return "legacy"
    if present != set(PRODUCTS):
        raise ValueError("Economy and Progression must be selected as a reviewed pair")
    if any(not release_repository(mod, pins[mod]["repository"]) for mod in PRODUCTS):
        raise ValueError("Unexpected extracted product release repository")
    return "release"

DONOR_RECEIPT = "docs/qa/donor-reconciliation-20261204/economy-published-source-review.json"


def verify_pack_resource_retention(root=ROOT):
    receipt = json.loads((root / DONOR_RECEIPT).read_text())
    rows = [row for row in receipt["rows"] if row["disposition"] == "pack_exact_indexed"]
    if receipt.get("schema") != 1 or len(rows) != 29 or len({row["pack_path"] for row in rows}) != 29:
        raise ValueError("Missing or duplicate reviewed Economy pack resource retention evidence")
    indexed = {row["file"]: row for row in tomllib.loads((root / "index.toml").read_text())["files"]}
    revisions = receipt.get("pack_revisions", {})
    for row in rows:
        path = row["pack_path"]
        expected = row["donor_blob"]
        if path in revisions:
            revision = revisions[path]
            if revision["replaces"] != expected or not path.startswith("kubejs/data/tmm/tags/item/shop/"):
                raise ValueError("Mismatched Economy shop donor: " + path)
            expected = revision["pack_blob"]
        if not path.startswith("kubejs/data/") or ".." in Path(path).parts:
            raise ValueError("Invalid retained pack resource path")
        file = root / path
        if not file.is_file():
            raise ValueError("Missing retained Economy pack resource: " + path)
        data = file.read_bytes()
        lock = indexed.get(path, {})
        if (git_blob_sha(data) != expected or lock.get("metafile")
                or lock.get("hash") != hashlib.sha256(data).hexdigest()):
            raise ValueError("Changed or unindexed retained Economy pack resource: " + path)


def verify_receipts(root=ROOT):
    if mode(root) != "release":
        raise ValueError("Extracted product releases not selected")
    pins = release_pins(root)
    selected(root)  # enforce release metadata and absence of local build sources
    verify_pack_resource_retention(root)
    report = json.loads((root / "docs/qa/provider-refresh-20261204.json").read_text())
    library = pins["tyr_library"]
    for mod in ("tyr_library", *PRODUCTS):
        receipt = report["first_party_release_receipts"][mod]
        if (any(receipt.get(k) != v for k,v in pins[mod].items()) or receipt.get("immutable") is not True
                or type(receipt.get("main_ci")) is not int or receipt["main_ci"] <= 0
                or type(receipt.get("staging_run")) is not int or receipt["staging_run"] <= 0
                or type(receipt.get("public_verification_run")) is not int or receipt["public_verification_run"] <= 0
                or (mod in PRODUCTS and receipt.get("library_sha256") != library["sha256"])):
            raise ValueError("Unreviewed or mismatched extracted release receipt: "+mod)
        if mod == "tyr_library":
            continue
        review = receipt.get("pack_cutover_review", {})
        # Links are evidence pointers, not boolean substitutes for independent review.
        if set(review) != REVIEW_FIELDS or any(not isinstance(v,str) or not v.startswith("https://github.com/") for v in review.values()):
            raise ValueError("Missing source/check/ownership/rights review evidence: "+mod)
    return pins

def checked_mixins(z, metadata, name, required, client=()):
    if [m.get("config") for m in metadata.get("mixins", [])].count(name) != 1 or z.namelist().count(name) != 1:
        raise ValueError("Missing or duplicate mixin declaration: "+name)
    cfg = json.loads(z.read(name))
    if not set(required) <= set(cfg.get("mixins", [])) or not set(client) <= set(cfg.get("client", [])):
        raise ValueError("Missing reviewed mixin coverage: "+name)
    prefix = cfg["package"].replace(".","/") + "/"
    for item in set(required) | set(client):
        if z.namelist().count(prefix+item.replace(".","/")+".class") != 1:
            raise ValueError("Missing or duplicate mixin class: "+item)
    return cfg

SCROLL_SLOTS = frozenset(["an_focus","back","belt","body","bracelet","brooch","bundle","charm","curio","face","feet","hands","head","klein_star","mount","necklace","pigment_palette","pin","poppet","ring","transmutation_tablet"])


def verify_scroll_ownership(z, metadata, mod):
    names = z.namelist()
    catalogue = "tyr_progression/curious_scroll_catalogue.json"
    marker_classes = {"CuriousScrollRegistration.class", "CuriousPlayerLayout.class", "CuriousScrollItem.class"}
    if mod == "tyr_progression":
        if (catalogue in names or any(n.rsplit("/", 1)[-1] in marker_classes for n in names)
                or any(n.startswith("assets/tyr_progression/models/item/curious_scroll_") for n in names)):
            raise ValueError("Progression still owns transferred Curious Scroll implementation/resources")
        return
    if names.count(catalogue) != 1:
        raise ValueError("Missing or duplicate Economy Curious Scroll catalogue")
    data = json.loads(z.read(catalogue))
    slots = [row["slot"] for row in data["entries"]]
    if data.get("schema") != 1 or data.get("coin_emc") != 16 or len(slots) != len(SCROLL_SLOTS) or set(slots) != SCROLL_SLOTS:
        raise ValueError("Curious Scroll catalogue differs from approved 21 slots and base coin")
    for cls in marker_classes:
        if names.count("io/github/heatwaveqc/tmm/economy/runtime/curios/" + cls) != 1:
            raise ValueError("Missing or duplicate Economy scroll class: " + cls)
    for slot in SCROLL_SLOTS:
        if names.count("assets/tyr_progression/models/item/curious_scroll_" + slot + ".json") != 1:
            raise ValueError("Missing or duplicate Economy scroll model: " + slot)
    cfg = checked_mixins(z, metadata, "tmm_economy_curious_layout.mixins.json",
                         {"CuriosPlayerDefinitionsMixin", "CataclysmCuriousAliasMixin", "CuriosLegacyInventoryMixin"})
    if cfg.get("plugin") != "io.github.heatwaveqc.tmm.economy.runtime.curios.mixin.CuriousLayoutMixinPlugin":
        raise ValueError("Missing exact Economy Curious Layout provider gate")


def verify_enchanting_locale(z, mod, root=ROOT):
    """Keep the exact transferred user-facing strings in the sole active owner."""
    review = json.loads((root / DONOR_RECEIPT).read_text())["resource_review"]["progression"]
    path = review["locale_path"]
    expected = review["locale_keys"]
    if path != "assets/tmm_economy/lang/en_us.json" or len(expected) != 16:
        raise ValueError("Missing reviewed enchanting locale contract")
    if z.namelist().count(path) != 1:
        raise ValueError("Missing or duplicate Economy namespace locale: " + mod)
    actual = json.loads(z.read(path))
    if mod == "tyr_progression":
        if any(actual.get(k) != v for k, v in expected.items()):
            raise ValueError("Missing or changed transferred enchanting locale in Progression")
    elif set(actual) & set(expected):
        raise ValueError("Economy still owns transferred enchanting locale")


STORAGE_TAGS = ("ars_elemental/tags/item/blacklist_bag_item.json",
                "tmm/tags/item/non_nestable_embedded_containers.json",
                "tmm/tags/item/reference_backed_storage.json")


def verify_storage_archive(z, root=ROOT):
    for name in STORAGE_TAGS:
        entry = "data/" + name
        pack = root / "kubejs/data" / name
        if z.namelist().count(entry) != 1 or json.loads(z.read(entry)) != json.loads(pack.read_text(encoding="utf-8")):
            raise ValueError("Released Economy storage tag differs from retained pack copy: " + name)


def verify_library_dependency(dependencies, tag, mod):
    """Accept legacy exact pins or the reviewed minimum for this product."""
    library = [d for d in dependencies if d["modId"] == "tyr_library"]
    if (len(library) != 1 or library[0].get("type") != "required"
            or library[0].get("side") != "BOTH" or library[0].get("ordering") != "AFTER"):
        raise ValueError("Expected one required Tyr Library dependency on both sides")
    version = tag.removeprefix("v")
    declared = library[0].get("versionRange")
    if declared == f"[{version}]":
        return
    # Shared damage attribution first shipped in Library 0.4.0.
    floor = {"tyr_progression": "0.4.0", "tmm_economy": "0.2.1"}[mod]
    if (declared != f"[{floor},)" or not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", version)
            or tuple(map(int, version.split("."))) < tuple(map(int, floor.split(".")))):
        raise ValueError("Extracted product Library dependency differs from selected release")


def verify_product_jar(jar, mod, pins, *, path_blobs=None):
    verify_release_jar(jar,pins[mod])
    with zipfile.ZipFile(jar) as z:
        metadata = tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())
        if [m["modId"] for m in metadata["mods"]] != [mod]:
            raise ValueError("Unexpected extracted product native ID")
        verify_library_dependency(metadata["dependencies"][mod], pins["tyr_library"]["tag"], mod)
        if any(n.startswith("io/github/heatwaveqc/tyr/library/") and n.endswith(".class") for n in z.namelist()):
            raise ValueError("Bundled duplicate Library classes")
        verify_scroll_ownership(z, metadata, mod)
        verify_enchanting_locale(z, mod)
        if mod == "tyr_progression":
            from verify_progression_contracts import verify_archive
            from verify_quick_repairs import BIO_MUTAGEN, verify_bio_mutagen
            if z.namelist().count(BIO_MUTAGEN) != 1:
                raise ValueError("Missing or duplicate Bio-Mutagen recipe in Progression release")
            verify_bio_mutagen(json.loads(z.read(BIO_MUTAGEN)))
            if path_blobs is None:
                receipt = json.loads((ROOT / "docs/qa/provider-refresh-20261204.json").read_text())["first_party_release_receipts"][mod]
                path_blobs = receipt["path_git_blob_sha1"]
            verify_archive(z, path_blobs)
            checked_mixins(z,metadata,"tyr_progression_mxp.mixins.json",CORE)
            checked_mixins(z,metadata,"tyr_progression.mixins.json",NEWBIE)
            cfg=checked_mixins(z,metadata,"tmm_transformations.mixins.json",FORMS,
                    {"DracolichModelLoadMixin","DracolichDragonModelMixin","DracolichGlowLayerMixin","DracolichArmorLayerMixin"})
            if cfg.get("plugin")!="io.github.heatwaveqc.tmm.transformations.mixin.DracolichMixinPlugin":
                raise ValueError("Missing reviewed transformation plugin")
            checked_mixins(z,metadata,"tyr_progression_enchanting.mixins.json",ENCHANTING)
            for path in ("io/github/heatwaveqc/tyr/progression/enchanting/EnchantingModule.class",
                         "io/github/heatwaveqc/tyr/progression/core/ProgressionApi.class",
                         "data/tmm_economy/recipe/arcane_discrimination.json"):
                if z.namelist().count(path)!=1:
                    raise ValueError("Missing or duplicate Progression resource: "+path)
        else:
            verify_storage_archive(z)
            cfg=checked_mixins(z,metadata,"tmm_economy.mixins.json",{"StoredResourceGuardMixin"})
            if ENCHANTING & (set(cfg.get("mixins",[])) | set(cfg.get("client",[]))):
                raise ValueError("Economy still declares transferred enchanting mixins")
            if cfg.get("plugin")!="io.github.heatwaveqc.tmm.economy.mixin.EconomyEnchantingMixinPlugin":
                raise ValueError("Missing reviewed early Economy activation policy")
            # Utilities donors may remain declared but disabled through that plugin.
            # Its exact source and tests must be reviewed in the ownership receipt;
            # class/declaration presence alone cannot prove activation.
            if z.namelist().count("data/tmm_economy/recipe/arcane_discrimination.json"):
                raise ValueError("Duplicate Economy-owned Arcane Discrimination recipe")

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("action",choices=("mode","verify"))
    a=p.parse_args()
    if a.action=="mode":
        print(mode());return
    pins=verify_receipts()
    for directory, mod, jar in selected():
        if mod in PRODUCTS:
            fetch_release_jar(directory,mod,jar,pins[mod])
            verify_product_jar(jar,mod,pins)
    print("PASS: reviewed extracted release pair, Library range, archive ownership and mixin coverage; runtime acceptance pending")

if __name__=="__main__":
    main()
