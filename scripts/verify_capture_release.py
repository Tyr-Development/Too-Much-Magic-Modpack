#!/usr/bin/env python3
"""Pack-owned capture policy and exact Utilities/provider ABI (no game boot).

Native probes migrated from the historical Economy capture/replication audits.
Use only indexed, hash-verified selected provider archives and immutable
Utilities release bytes. A pending Economy overlap remains a strict build hold.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import tomllib
import zipfile
from download_mods import fetch_verified
from first_party_runtime import ROOT, release_pins, selected, fetch_release_jar, verify_release_jar
from verify_safe_spawn_release import verify_receipt
from verify_first_party_dependency_closure import pinned_paths, jar_metadata
from verify_extracted_products import checked_mixins, mode as pair_mode, verify_receipts, verify_product_jar

CAPTURE = ("apothic-spawners","reliquary-reincarnations","ars-nouveau","occultism",
           "forbidden-arcanus","ars-ocultas","neovitae")
CONSUMERS = ["apothic_spawners:blacklisted_from_spawners","occultism:soul_gem_deny_list",
             "occultism:fragile_soul_gem_deny_list","ars_nouveau:jar_blacklist",
             "ars_nouveau:drygmy_blacklist","forbidden_arcanus:quantum_catcher_blacklisted"]
REPLICATION_CONSUMERS = {"apothic_spawners:blacklisted_from_spawners","ars_nouveau:drygmy_blacklist"}
WORKERS = {"occultism:afrit","occultism:djinni","occultism:foliot","occultism:marid"}
TARGETS = {
    "EvilCraftVengeanceSpiritMixin": (
        "org.cyclops.evilcraft.entity.monster.EntityVengeanceSpirit",
        "canSustain", "(Lnet/minecraft/world/entity/LivingEntity;)Z"),
    "EvilCraftRandomSpiritMixin": (
        "org.cyclops.evilcraft.entity.monster.EntityVengeanceSpiritData",
        "getRandomInnerEntity", "(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/entity/EntityType;"),
    "EvilCraftSpiritFurnaceMixin": (
        "org.cyclops.evilcraft.blockentity.tickaction.spiritfurnace.BoxCookTickAction",
        "canTick", "(Lorg/cyclops/evilcraft/blockentity/BlockEntitySpiritFurnace;Lnet/minecraft/world/item/ItemStack;II)Z"),
    "EvilCraftSpiritReanimatorMixin": (
        "org.cyclops.evilcraft.blockentity.tickaction.spiritreanimator.ReanimateTickAction",
        "canTick", "(Lorg/cyclops/evilcraft/blockentity/BlockEntitySpiritReanimator;Lnet/minecraft/world/item/ItemStack;II)Z"),
}

HOOKS = set(TARGETS) | {"ReliquaryCaptureMixin","ReliquaryFragmentEggMixin"}
FORBIDDEN = {"CapturingForemanMixin","NeoImprisonmentMixin"}

def require(condition,message):
    if not condition:
        raise ValueError(message)

def digest(path,algorithm):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream,algorithm).hexdigest()

def mode(root=ROOT):
    pin=release_pins(root).get("tmm_safe_spawn")
    if not pin:
        return "legacy"
    require(pin["repository"]=="Tyr-Development/Tyr-Utilities","Unexpected Utilities release owner")
    row=next(x for x in selected(root) if x[1]=="tmm_safe_spawn")
    require(row[0]==root/"compat/tyr-utilities","Unexpected Utilities runtime directory")
    return "release"

def tag_path(key):
    ns,name=key.split(":")
    return "kubejs/data/"+ns+"/tags/entity_type/"+name+".json"

def expected_tags(registry):
    require(registry["schema_version"]==1 and registry["registry_revision"]==6,"Unreviewed creature registry revision")
    entities=registry["entities"]
    require(len(entities)==registry["census"]["entity_count"]==1763,"Registry count drift")
    denied={i for i,e in entities.items() if e["capture"]["disposition"] in {"blacklist_target","approved_misc_default_deny"}}
    workers={i for i,e in entities.items() if e["capture"]["disposition"]=="transport_only"}
    require(len(denied)==1196 and workers==WORKERS and not denied & workers,"Capture/transport policy drift")
    require(not denied & {"neovitae:daemonium_doloris","minecraft:villager","minecraft:iron_golem","minecraft:snow_golem",
           "minecraft:warden","minecraft:elder_guardian","minecraft:vex","occultism:iesnium_golem","artifacts:mimic","goety:irk"},"Approved capture exception lost")
    require({"minecraft:wither","minecraft:ender_dragon","occultism:marid_unbound","occultism:afrit_wild","neovitae:necromancy_summon"}<=denied,"Required capture denial missing")
    require(not any(i.startswith(("occultism:possessed_","occultism:wild_")) for i in denied),"Unreviewed Occultism capture denial")
    def tag(values): return {"replace":False,"values":values}
    def entry(i): return i if i.startswith("minecraft:") else {"id":i,"required":False}
    result={tag_path("tmm:capture_blacklist"):tag([entry(i) for i in sorted(denied)]),
            tag_path("tmm:replication_blacklist"):tag(["#tmm:capture_blacklist"]+[entry(i) for i in sorted(workers)])}
    for key in CONSUMERS:
        result[tag_path(key)]=tag(["#tmm:replication_blacklist" if key in REPLICATION_CONSUMERS else "#tmm:capture_blacklist"])
    result[tag_path("neovitae:deny_imprisonment")]=tag([{"id":"#apothic_spawners:blacklisted_from_spawners","required":False}])
    return result

def verify_tags(root=ROOT):
    pinned_paths(root) # authenticate Packwiz root and metafiles
    registry=json.loads((root/"docs/creatures/registry-v1.json").read_text())
    expected=expected_tags(registry)
    index=tomllib.loads((root/"index.toml").read_text())["files"]
    def indexed(path):
        rows=[r for r in index if r["file"]==path]
        require(len(rows)==1 and not rows[0].get("metafile") and digest(root/path,"sha256")==rows[0]["hash"],"Missing/stale indexed capture resource: "+path)
    for path,tag in expected.items():
        indexed(path)
        require(json.loads((root/path).read_text())==tag,"Pack-owned capture tag differs: "+path)
    # Independent canonical projection tool, not the old Economy resource tree.
    for command,key in (("capture-tag","tmm:capture_blacklist"),("replication-tag","tmm:replication_blacklist")):
        projection=json.loads(subprocess.check_output([sys.executable,str(root/"docs/creatures/registry_tool.py"),command],text=True))
        require(projection==expected[tag_path(key)],"Registry projection mismatch: "+key)
    config="config/tyr-utilities-compatibility.toml"
    indexed(config)
    flags=tomllib.loads((root/config).read_text())
    require(flags.get("evilcraftCapture") is True and flags.get("reliquaryCapture") is True,"Utilities capture policy disabled")
    # Existing explicit vanilla exclusions remain deliberate pack settings;
    # do not silently adopt a new upstream default tag or add boss IDs
    # before the owner reviews the full registry census.
    charm_config="config/reliquary-common.toml"
    indexed(charm_config)
    charm=tomllib.loads((root/charm_config).read_text())["items"]["mobCharm"]["entityBlockList"]
    require(len(charm)==4 and set(charm)=={"minecraft:elder_guardian","minecraft:ender_dragon","minecraft:warden","minecraft:wither"},"Approved explicit Reliquary exclusions changed; review before deployment")
    print("PASS nine exact indexed additive tags; 1196 capture denials, 1200 replication denials, approved native exceptions retained")

def verify_utility_archive(jar,pin):
    verify_release_jar(jar,pin)
    with zipfile.ZipFile(jar) as z:
        metadata=tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())
        cfg=checked_mixins(z,metadata,"tyr_utilities_capture.mixins.json",HOOKS)
        require(cfg.get("required") is True and cfg.get("injectors",{}).get("defaultRequire")==1,"Non-strict Utilities capture config")
        require(set(cfg["mixins"])==HOOKS and len(cfg["mixins"])==len(HOOKS) and not cfg.get("client"),"Unexpected capture mixin inventory")
        require(cfg.get("plugin")=="io.github.heatwaveqc.tyr.utilities.compatgate.CaptureMixinPlugin","Incorrect capture gate")
        for path in ("io/github/heatwaveqc/tyr/utilities/compatgate/CaptureMixinPlugin.class",
                     "io/github/heatwaveqc/tyr/utilities/EvilCraftReplicationPolicy.class",
                     "io/github/heatwaveqc/tyr/utilities/CaptureInstancePolicy.class"):
            require(z.namelist().count(path)==1,"Missing Utilities capture class: "+path)
        for row in metadata.get("mixins",[]):
            names=json.loads(z.read(row["config"]))
            require(not FORBIDDEN & (set(names.get("mixins",[]))|set(names.get("client",[]))),"Foreman/native imprisonment exception overwritten")
    print("PASS immutable Utilities archive: six capture hooks, exact plugin and both policies")

def verify_provider_version(jar,mod,version):
    matches=[m for m in jar_metadata(jar)["mods"] if m["modId"]==mod]
    require(len(matches)==1 and matches[0]["_effective_version"]==version,"Utilities capture gate mismatch: "+mod)

def abi(jar, clazz, required):
    output = subprocess.check_output(["javap", "-p", "-s", "-c", "-classpath", str(jar), clazz], text=True)
    missing=[token for token in required if token not in output]
    if missing:
        print("ABI MISMATCH",jar.name,clazz,json.dumps(missing),flush=True)
        # Actual selected bytecode is diagnostic evidence, not a compatibility waiver.
        print(output,flush=True)
        return [f"{clazz}: {token}" for token in missing]
    print("PASS exact native ABI",jar.name,clazz,flush=True)
    return []

def verify_abi(jar, pin):
    lock = pin["download"]
    require(digest(jar, lock["hash-format"]) == lock["hash"], "wrong EvilCraft artifact bytes")
    def signature(target, method, descriptor):
        out = subprocess.check_output(["javap", "-classpath", str(jar), "-p", "-s", target], text=True)
        require(re.search(r"(?m)^  .*\b" + re.escape(method) + r"\([^\n]*\);\s*\n\s*descriptor: " + re.escape(descriptor) + r"\s*$", out),
                f"ABI changed: {target}.{method}{descriptor}")
        print(f"PASS exact ABI {target}.{method}{descriptor}")
    for target, method, descriptor in TARGETS.values():
        signature(target, method, descriptor)
    signature("org.cyclops.evilcraft.blockentity.BlockEntitySpiritFurnace", "getEntity", "()Lnet/minecraft/world/entity/Entity;")
    signature("org.cyclops.evilcraft.blockentity.BlockEntitySpiritReanimator", "getEntityType", "()Lnet/minecraft/world/entity/EntityType;")

def capture_abi(jars):
    apoth=jars["apothic-spawners"]
    reliq=jars["reliquary-reincarnations"]
    consumers=CONSUMERS
    failures=[]
    with zipfile.ZipFile(apoth) as z:
        native = json.loads(z.read("data/apothic_spawners/tags/entity_type/blacklisted_from_spawners.json"))
        print("Native blacklist:", native)
    failures.extend(abi(apoth, "dev.shadowsoffire.apothic_spawners.ASEvents", ["handleCapturing(net.neoforged.neoforge.event.entity.living.LivingDropsEvent)", "(Lnet/neoforged/neoforge/event/entity/living/LivingDropsEvent;)V", "SpawnEggItem.byId"]))
    failures.extend(abi(reliq, "reliquary.item.MobCharmRegistry", ["handleAddingFragmentDrops(net.neoforged.neoforge.event.entity.living.LivingDropsEvent)", "getCharmDefinitionFor(net.minecraft.world.entity.Entity)", "(Lnet/minecraft/world/entity/Entity;)Ljava/util/Optional;"]))
    failures.extend(abi(apoth, "dev.shadowsoffire.apothic_spawners.ASEvents", ["handleUseItem(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$RightClickBlock)", "SpawnEggItem.getType", "BLACKLISTED_FROM_SPAWNERS", "RightClickBlock.setCanceled"]))
    failures.extend(abi(apoth, "dev.shadowsoffire.apothic_spawners.block.ApothSpawnerTile$SpawnerLogicExt", ["setEntityId(net.minecraft.world.entity.EntityType", "SpawnData.\"<init>\"", "BaseSpawner.setEntityId", "spawnPotentials"]))
    failures.extend(abi(apoth, "dev.shadowsoffire.apothic_spawners.block.ApothSpawnerBlock", ["setPlacedBy(", "BlockEntity.saveToItem", "CustomData.loadInto"]))
    failures.extend(abi(reliq, "reliquary.item.MobCharmItem", ["onEntityTargetedEvent(", "onLivingUpdate(", "onLivingDeath(", "MobCharmRegistry.getCharmDefinitionFor:(Lnet/minecraft/world/entity/Entity;)Ljava/util/Optional;", "isMobCharmPresent", "pedestalWithCharmInRange"]))
    # 2.0.87.1606 moved native blocklist matching to an EntityType/tag
    # matcher. Exact-byte diagnostic run 47483903127 confirms the method
    # delegates and default supplier uses NOT_CHARMABLE_TAG. Our two
    # Utilities injections target registry/recipe methods, not this API.
    failures.extend(abi(reliq, "reliquary.reference.Config$Common$ItemSettings$MobCharmSettings",
        ["entityBlockList", "isBlockedEntity(net.minecraft.world.entity.EntityType<?>)",
         "(Lnet/minecraft/world/entity/EntityType;)Z",
         "Config$EntityBlockListMatcher.matches:(Lnet/minecraft/world/entity/EntityType;)Z",
         "NOT_CHARMABLE_TAG", "Config$EntityBlockListMatcher.reset:()V"]))
    failures.extend(abi(reliq, "reliquary.reference.Config$EntityBlockListMatcher",
        ["matches(net.minecraft.world.entity.EntityType<?>)", "(Lnet/minecraft/world/entity/EntityType;)Z", "reset()"]))
    with zipfile.ZipFile(reliq) as z:
        native_charm_tag=json.loads(z.read("data/reliquary/tags/entity_type/not_charmable.json"))
        print("Native tag-based default (not the pack override):", json.dumps(native_charm_tag,sort_keys=True))
        require(isinstance(native_charm_tag.get("values"),list) and native_charm_tag["values"],"Missing native charm denial tag")

    failures.extend(abi(reliq, "reliquary.crafting.FragmentRecipeHelper", ["public static java.util.Optional<net.minecraft.resources.ResourceLocation> getRegistryName(net.minecraft.world.item.crafting.CraftingInput)", "(Lnet/minecraft/world/item/crafting/CraftingInput;)Ljava/util/Optional;", "MobCharmFragmentItem.getEntityRegistryName", "SpawnEggItem.byId"]))
    failures.extend(abi(reliq, "reliquary.crafting.FragmentToSpawnEggRecipe", ["(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", "(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;", "FragmentRecipeHelper.hasOnlyOneFragmentType", "FragmentRecipeHelper.getRegistryName"]))
    for neo in (jars["neovitae"],):
        failures.extend(abi(neo, "com.breakinblocks.neovitae.common.entity.mob.DaemoniumDolorisEntity", ["public boolean isForeman()", "()Z", "Field isForeman:Z", "IsForeman", "addAdditionalSaveData", "readAdditionalSaveData"]))
        with zipfile.ZipFile(neo) as z:
            native_neo = json.loads(z.read("data/neovitae/tags/entity_type/deny_imprisonment.json"))
            assert {"minecraft:ender_dragon", "minecraft:wither", "minecraft:warden"} <= set(native_neo["values"])
        failures.extend(abi(neo, "com.breakinblocks.neovitae.common.event.ImprisonmentArrayHandler", ["static void onLivingDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent)", "(Lnet/neoforged/neoforge/event/entity/living/LivingDeathEvent;)V", "DENY_IMPRISONMENT", "SpawnerBlockEntity.setEntityId"]))
    consumer_jars = {"apothic_spawners": apoth, "ars_nouveau": jars["ars-nouveau"], "occultism": jars["occultism"], "forbidden_arcanus": jars["forbidden-arcanus"]}
    for key in consumers:
        ns, name = key.split(":")
        path = f"data/{ns}/tags/entity_type/{name}.json"
        with zipfile.ZipFile(consumer_jars[ns]) as z:
            native = json.loads(z.read(path))
            print("Exact native consumer tag", key, json.dumps(native, sort_keys=True))
    with zipfile.ZipFile(consumer_jars["forbidden_arcanus"]) as z:
        boss_tag = json.loads(z.read("data/forbidden_arcanus/tags/entity_type/boss_catcher_blacklisted.json"))
        quantum_tag = json.loads(z.read("data/forbidden_arcanus/tags/entity_type/quantum_catcher_blacklisted.json"))
        assert boss_tag.get("values") == ["minecraft:player"], "Boss Catcher native semantics changed"
        assert "#forbidden_arcanus:boss_catcher_blacklisted" in quantum_tag.get("values", [])
        assert "#c:bosses" in quantum_tag.get("values", [])
        for catcher in ("quantum_catcher", "boss_catcher"):
            path = "data/forbidden_arcanus/forbidden_arcanus/hephaestus_forge/ritual/" + catcher + ".json"
            print("Exact native catcher recipe", catcher, json.dumps(json.loads(z.read(path)), sort_keys=True))
    failures.extend(abi(consumer_jars["forbidden_arcanus"], "com.stal111.forbidden_arcanus.common.item.QuantumCatcherItem", ["isValidEntity(net.minecraft.world.entity.LivingEntity)", "calculateAurealCost(net.minecraft.world.entity.LivingEntity)", "blacklistedEntities"]))
    with zipfile.ZipFile(consumer_jars["ars_nouveau"]) as z:
        print("Exact native jar whitelist", z.read("data/ars_nouveau/tags/entity_type/jar_whitelist.json").decode())
    with zipfile.ZipFile(consumer_jars["occultism"]) as z:
        print("Exact native gem tag files", sorted(n for n in z.namelist() if "/tags/entity_type/" in n and "gem" in n))
    with zipfile.ZipFile(jars["ars-ocultas"]) as z:
        print("Transfer implementation candidates", sorted(n for n in z.namelist() if n.endswith(".class") and any(w in n.lower() for w in ("gem", "jar", "capture", "containment", "conversion"))))

    require(not failures,"Selected native ABI mismatch: "+"; ".join(failures))
    print("PASS selected native capture ABI and resource survey")

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("action",choices=("mode","capture","replication"))
    args=p.parse_args()
    if args.action=="mode":
        print(mode());return
    require(mode()=="release","Expected selected Utilities release")
    verify_tags()
    pins=release_pins()
    pin=pins["tmm_safe_spawn"]
    verify_receipt(ROOT,pin)
    directory,mod,jar=next(x for x in selected() if x[1]=="tmm_safe_spawn")
    fetch_release_jar(directory,mod,jar,pin)
    verify_utility_archive(jar,pin)
    # Do not infer ownership from an archive declaration: the old Economy
    # plugin may retain inactive donor classes. Its reviewed source/receipt
    # and actual release gate remain mandatory before strict assembly.
    if pair_mode()=="release":
        pair=verify_receipts()
        d,m,j=next(x for x in selected() if x[1]=="tmm_economy")
        fetch_release_jar(d,m,j,pair[m])
        verify_product_jar(j,m,pair)
    else:
        print("CUTOVER HELD: legacy Economy still selected; strict build hold unchanged")
    paths=pinned_paths(ROOT)
    slugs=CAPTURE if args.action=="capture" else ("evilcraft",)
    with tempfile.TemporaryDirectory(prefix="tmm-capture-abi-") as tmp:
        dest=Path(tmp)
        jars={}
        for slug in slugs:
            lock=tomllib.loads(paths[slug].read_text())
            require(lock["side"]=="both","Capture provider not available on both sides: "+slug)
            name=lock["filename"]
            require(Path(name).name==name and name.endswith(".jar"),"Unsafe provider filename")
            path=dest/name
            path.write_bytes(fetch_verified(lock))
            jars[slug]=path
            print("PASS selected provider bytes",slug,name,flush=True)
        if args.action=="capture":
            verify_provider_version(jars["reliquary-reincarnations"],"reliquary","2.0.87")
            capture_abi(jars)
        else:
            verify_provider_version(jars["evilcraft"],"evilcraft","1.2.103")
            verify_abi(jars["evilcraft"],tomllib.loads(paths["evilcraft"].read_text()))
    print("TYPE A PASS; not game boot, effective tag reload, native injection or gameplay acceptance")

if __name__=="__main__":
    main()
