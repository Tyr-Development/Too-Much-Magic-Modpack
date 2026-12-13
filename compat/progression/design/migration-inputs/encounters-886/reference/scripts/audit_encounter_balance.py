"""Read-only exact-pin encounter research; no game boot or packaging."""
import hashlib, io, json, pathlib, re, subprocess, tempfile, tomllib, urllib.request, urllib.parse, zipfile
ROOT=pathlib.Path.cwd()
EXPECTED_AGE_SITES={"BadFeelingactivationProcedure":4,"KrampusSpawnProProcedure":1,"LifestealerSpawnProProcedure":1,"MissionarySpawnProProcedure":1,"NightmareStalkerDamProcedure":3,"NightmareStalkerGonProcedure":4,"NightmareStalkerNaturalnoieUsloviiePoiavlieniiaSushchnostiProcedure":1,"NightmareStalkerPriRanieniiSushchnostiProcedure":2,"TerrifyingPresenceKazhdyiTikVoVriemiaEffiektaProcedure":3,"WarningSoundProcedure":2}
seen_age_sites={}
for folder in ["compat/progression/src/main", "compat/economy/src/main", "compat/worldgen/src/main", "kubejs", "config", "defaultconfigs"]:
    for p in (ROOT/folder).rglob("*"):
        if p.is_file() and p.suffix in {".java",".js",".mcfunction",".toml",".json",".snbt"}:
            s=p.read_text(errors="replace")
            for n,l in enumerate(s.splitlines(),1):
                if re.search(r"setDifficulty|Difficulty\.HARD|difficulty hard|difficulty easy|difficulty normal|world.?difficulty|theappearanceoftheNightmareStalker",l,re.I):
                    print("TMM_DIFFICULTY",str(p.relative_to(ROOT)),n,l[:350])
with tempfile.TemporaryDirectory() as tmp:
    for slug in ("born-in-chaos","mowzies-mobs"):
        pin=tomllib.loads((ROOT/f"mods/{slug}.pw.toml").read_text())
        cf=pin["update"]["curseforge"]
        num=cf["file-id"]
        fn=pin["filename"]
        suffix=f"/files/{num//1000}/{num%1000}/{urllib.parse.quote(fn,safe='')}"
        urls=[f"https://edge.forgecdn.net{suffix}",f"https://mediafilez.forgecdn.net{suffix}",f"https://cursemaven.com/curse/maven/{slug}-{cf['project-id']}/{num}/{slug}-{cf['project-id']}-{num}.jar"]
        raw=None
        for url in urls:
            try:
                data=urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":"TMM exact-pin QA/1.0"}),timeout=30).read()
                if hashlib.sha1(data).hexdigest()==pin["download"]["hash"]:
                    raw=data; break
                print("DOWNLOAD_HASH_MISMATCH",slug,url)
            except Exception as exc:
                print("DOWNLOAD_FAILURE",slug,url,str(exc))
        if raw is None:
            raise RuntimeError(f"Exact binary unavailable: {slug}")
        print("EXACT_BINARY_VERIFIED",slug,len(raw),hashlib.sha1(raw).hexdigest())
        f=pathlib.Path(tmp)/f"{slug}.jar"; f.write_bytes(raw)
        with zipfile.ZipFile(io.BytesIO(raw)) as z:
            assert z.testzip() is None
            names=z.namelist()
            for name in names:
                if name.endswith("/lang/en_us.json"):
                    lang=json.loads(z.read(name))
                    for k,v in lang.items():
                        if slug=="born-in-chaos" and re.search(r"gamerule|nightmare.stalker|world.*(age|day)|day.*(difficulty|spawn)|difficulty|chasing",k+" "+str(v),re.I):
                            print("LANG",k,str(v)[:300])
                if name.endswith(".json") and "/biome_modifier/" in name:
                    data=json.loads(z.read(name))
                    print("BIOME_MODIFIER",name,json.dumps(data,separators=(",",":"))[:800])
            if slug=="born-in-chaos":
                for name in names:
                    if not name.endswith(".class"): continue
                    b=z.read(name)
                    if any(x in b for x in (b"getDayTime",b"getDifficulty",b"theappearanceoftheNightmareStalker",b"theappearanceofthe_nightmare_stalker",b"NightmareStalkerSpawn",b"getDayCount",b"THEAPPEARANCEOFTHENIGHTMARESTALKER",b"getGameTime",b"dayTime",b"m_46468_",b"m_46467_",b"m_7292_",b"m_6106_")) or "GameRules" in name or ("/procedures/" in name and re.search(r"nightmare|day|time|spawn|world|tick|difficulty|slozh|den|noch",name,re.I)) :
                        if not any(x in name for x in ("/procedures/","GameRules","/entity/")): continue
                        cls=name[:-6].replace("/",".")
                        print("CLASS_MATCH",cls)
                        if "/procedures/" in name or "GameRules" in name:
                            out=subprocess.run(["javap","-p","-c","-classpath",str(f),cls],capture_output=True,text=True,timeout=25,check=True).stdout
                            lines=out.splitlines()
                            if "/procedures/" in name and "dayTime:()J" in out:
                                seen_age_sites[cls.rsplit(".",1)[1]]=sum("dayTime:()J" in l for l in lines)
                                print("AGE_PROCEDURE", cls)
                                print("AGE_SIGNATURES", " | ".join(l.strip() for l in lines if "static " in l and " execute(" in l))
                                for i,l in enumerate(lines):
                                    if "dayTime:()J" in l:
                                        print("AGE_SITE", " | ".join(x.strip() for x in lines[max(0,i-2):i+7]))
                            if cls.endswith(("BadFeelingactivationProcedure","WarningSoundProcedure","NightmareStalkerNaturalnoieUsloviiePoiavlieniiaSushchnostiProcedure","MissionarySpawnProProcedure","LifestealerSpawnProProcedure","KrampusSpawnProProcedure")):
                                print("SELECTED_SIGNATURES",cls, " | ".join(l.strip() for l in lines if " execute(" in l or "onPlayer" in l))
                            # Context around time, difficulty and gamerule calls; avoid dumping full vendor code.
                            matches=[i for i,l in enumerate(lines) if re.search(r"getDayTime|getDifficulty|getGameRules|getBoolean|THEAPPEARANCEOFTHENIGHTMARESTALKER|theappearanceofthe|GameRules.register|String .*Spawn|String .*difficulty|String .*day|String .*nightmare|m_46468_|m_46467_|240000|24000|72000|360000|600000|1200000|2400000|MISSIONARYSPAWN|LIFESTEALERSPAWN|KRAMPUSSPAWN",l,re.I)]
                            keep=set(j for i in matches for j in range(max(0,i-2),min(len(lines),i+9)))
                            for i in sorted(keep)[:220]: print("ABI",lines[i])
            else:
                for name in names:
                    if name.endswith("ConfigHandler$Naga.class") or name.endswith("ConfigHandler$SpawnConfig.class"):
                        cls=name[:-6].replace("/",".")
                        out=subprocess.run(["javap","-p","-c","-classpath",str(f),cls],capture_output=True,text=True,timeout=25).stdout
                        print("NAGA_ABI",cls)
                        for l in out.splitlines()[:115]: print(l)
assert seen_age_sites == EXPECTED_AGE_SITES, (seen_age_sites, EXPECTED_AGE_SITES)
print("VERIFIED_EXACT_AGE_SITES", json.dumps(seen_age_sites,sort_keys=True))
pin=tomllib.loads((ROOT/"mods/apotheosis.pw.toml").read_text())
raw=urllib.request.urlopen(urllib.request.Request(pin["download"]["url"],headers={"User-Agent":"TMM exact-pin QA/1.0"}),timeout=45).read()
assert hashlib.new(pin["download"]["hash-format"],raw).hexdigest()==pin["download"]["hash"]
with zipfile.ZipFile(io.BytesIO(raw)) as z:
    assert z.testzip() is None
    native=json.loads(z.read("data/apotheosis/advancement/progression/frontier.json"))
    patched=json.loads((ROOT/"kubejs/data/apotheosis/advancement/progression/frontier.json").read_text())
    assert patched["criteria"].pop("tmm_graduated")=={"trigger":"minecraft:impossible"}
    patched["requirements"].remove(["tmm_graduated"])
    assert patched==native, "Native Frontier advancement differs beyond additive graduation criterion"
print("VERIFIED_FRONTIER_NATIVE_PARITY",pin["download"]["hash"])
# Exact Graveyard horde and replacement mod checks (no game boot).
def exact_jar(slug):
    pin=tomllib.loads((ROOT/f"mods/{slug}.pw.toml").read_text())
    if "url" in pin["download"]:
        urls=[pin["download"]["url"]]
    else:
        cf=pin["update"]["curseforge"]
        num=cf["file-id"]
        filename=urllib.parse.quote(pin["filename"],safe="")
        urls=[f"https://{host}/files/{num//1000}/{num%1000}/{filename}" for host in ("edge.forgecdn.net","mediafilez.forgecdn.net")]
    for url in urls:
        try:
            data=urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":"TMM exact-pin QA/1.0"}),timeout=30).read()
            if hashlib.new(pin["download"]["hash-format"],data).hexdigest()==pin["download"]["hash"]:
                print("VERIFIED_EXACT_PIN",slug,pin["download"]["hash"])
                return data
        except Exception as exc:
            print("PIN_FETCH_ERROR",slug,str(exc))
    raise RuntimeError(f"Could not verify {slug}")
with tempfile.TemporaryDirectory() as tmp:
    raw=exact_jar("the-graveyard")
    f=pathlib.Path(tmp)/"graveyard.jar";f.write_bytes(raw)
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        assert z.testzip() is None
        print("GRAVEYARD_METADATA",z.read("META-INF/neoforge.mods.toml").decode()[:3000])
    cls="com.lion.graveyard.entities.horde.GraveyardHordeSpawner"
    out=subprocess.run(["javap","-p","-c","-s","-classpath",str(f),cls],capture_output=True,text=True,check=True).stdout
    for l in out.splitlines():
        if re.search(r"descriptor:|isSpectator:|addFreshEntityWithPassengers:|spawnHordeEntity\(|finalizeSpawn:|Field.*PATROL",l):
            print("GRAVEYARD_ABI",l.strip())
    assert out.count("net/minecraft/world/entity/player/Player.isSpectator:()Z")==1
    assert out.count("net/minecraft/server/level/ServerLevel.addFreshEntityWithPassengers:(Lnet/minecraft/world/entity/Entity;)V")==1
    assert "(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;ZZ)Z" in out
    assert "(Lnet/minecraft/server/level/ServerLevel;ZZ)I" in out
    print("VERIFIED_GRAVEYARD_HORDE_ABI")
for slug, namespace in (("creeper-overhaul","creeperoverhaul"),("enderman-overhaul","endermanoverhaul")):
    with zipfile.ZipFile(io.BytesIO(exact_jar(slug))) as z:
        assert z.testzip() is None
        names=z.namelist()
        assert any(n.startswith("data/"+namespace+"/") or n.startswith("assets/"+namespace+"/") for n in names), namespace
        print("VERIFIED_REPLACEMENT_NAMESPACE",namespace)
# Focused second encounter census: native spawning and conversion pathways.
with tempfile.TemporaryDirectory() as tmp:
    for slug in ("sons-of-sins","creature-feature"):
        raw=exact_jar(slug)
        f=pathlib.Path(tmp)/f"{slug}.jar"; f.write_bytes(raw)
        with zipfile.ZipFile(io.BytesIO(raw)) as z:
            assert z.testzip() is None
            for name in z.namelist():
                if name.endswith(".json") and ("/biome_modifier/" in name or "/loot_table/entities/" in name or "/loot_tables/entities/" in name):
                    j=json.loads(z.read(name))
                    if "/biome_modifier/" in name:
                        print("ENCOUNTER_BIOME",slug,name,json.dumps(j,separators=(",",":"))[:900])
                    else:
                        items=sorted(set(re.findall(r'"name"\s*:\s*"([^"]+)"',json.dumps(j))))
                        print("ENCOUNTER_LOOT",slug,name,",".join(items))
                if not name.endswith(".class"): continue
                b=z.read(name)
                if not (any(t in b for t in (b"addFreshEntity",b"addFreshEntityWithPassengers",b"finalizeSpawn",b"SpawnPlacement",b"MobSpawnType",b"EntityJoinLevelEvent",b"LivingDeathEvent",b"PlayerTickEvent",b"LevelTickEvent",b"CustomSpawner",b"convertTo")) or re.search(r"(Config|LivingEntityGoopMixin|MonsterEntityMixin|OminousItemSpawnerMixin|EntityInit|EntityRegistry)",name)): continue
                cls=name[:-6].replace("/",".")
                out=subprocess.run(["javap","-p","-c","-s","-classpath",str(f),cls],capture_output=True,text=True,check=True,timeout=25).stdout
                lines=out.splitlines()
                # Emit method signatures and narrowly bounded spawn/convert/config callsite windows.
                indexes=[i for i,l in enumerate(lines) if re.search(r"addFreshEntity|finalizeSpawn|convertTo|MobSpawnType\.(NATURAL|PATROL|EVENT|MOB_SUMMONED|TRIGGERED|CONVERSION|SPAWNER|CHUNK_GENERATION)|SpawnPlacement|String .*([Ss]pawn|[Pp]athogen|[Ff]lesh|[Gg]oop|[Gg]uzzler|[Dd]evourer)|EntityJoinLevelEvent|LivingDeathEvent|PlayerTickEvent|LevelTickEvent",l)]
                if not indexes: continue
                print("ENCOUNTER_CLASS",slug,cls)
                keep=set()
                for i in indexes:
                    keep.update(range(max(0,i-12),min(len(lines),i+9)))
                    for j in range(i,-1,-1):
                        if re.match(r"^  (public|private|protected|static).*\(.*\).*[;]$",lines[j]):
                            keep.update(range(j,min(j+3,len(lines))));break
                for i in sorted(keep)[:240]: print("ENCOUNTER_ABI",lines[i].strip())
# Verify precisely which infection paths attach the Pathogen to the host.
with tempfile.TemporaryDirectory() as tmp:
    raw=exact_jar("creature-feature")
    f=pathlib.Path(tmp)/"creature-feature.jar"; f.write_bytes(raw)
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        classes=[n for n in z.namelist() if n.endswith(("LivingEntityGoopMixin.class","MonsterEntityMixin.class"))]
        assert len(classes)==2,classes
        for name in classes:
            cls=name[:-6].replace("/",".")
            out=subprocess.run(["javap","-p","-c","-s","-classpath",str(f),cls],capture_output=True,text=True,check=True).stdout
            print("PATHOGEN_CLASS",cls)
            if "MonsterEntityMixin" in cls:
                print(out)
            else:
                lines=out.splitlines()
                for i,l in enumerate(lines):
                    if re.search(r"^  (public|private|protected|static).*[(].*[)].*;$",l):
                        end=next((j for j in range(i+1,len(lines)) if re.search(r"^  (public|private|protected|static).*[(].*[)].*;$",lines[j])),len(lines))
                        block=lines[i:end]
                        if any(re.search(r"Bacterial|PATHOGEN|Bacterial|bacterial|Pathogenesis|setDelay|getDelay",t) for t in block):
                            print("\n".join(block[:280]))
# Assert provisional ambient tier tags only use actual pinned biome-spawn IDs.
with zipfile.ZipFile(io.BytesIO(raw)) as z:
    natural=set()
    for n in z.namelist():
        if "/biome_modifier/" in n and n.endswith(".json"):
            j=json.loads(z.read(n))
            if j.get("type")=="neoforge:add_spawns": natural.add(j["spawners"]["type"])
    for tier in ("frontier","ascent"):
        j=json.loads((ROOT/f"compat/economy/src/main/resources/data/tmm/tags/entity_type/encounters/{tier}.json").read_text())
        ids={v["id"] if isinstance(v,dict) else v for v in j["values"]}
        selected={v for v in ids if v.startswith("creaturefeature:")}
        assert selected<=natural, selected-natural
        print("VERIFIED_CF_TIER_TAG",tier,sorted(selected))
print("AUDIT_FINISHED")
