import copy
import csv
import hashlib
import subprocess
import sys
import tempfile
from collections import Counter
import importlib.util
import json
import unittest
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location("bounty",ROOT/"scripts/compile_bountiful_contracts.py")
m=importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)
C=json.loads((ROOT/"manifest/bountiful-contract-candidates.json").read_text())
A={"bountiful":{"hashes":{"sha512":"fixture"}}}
R={"baseline":C["baseline"],"audit_hash":"fixture","settlement":"approved_item_barter","registered_items":["minecraft:wheat","minecraft:bread"],"effective_emc":{"minecraft:wheat":2,"minecraft:bread":6},"approved_reward_items":["minecraft:bread"],"approved_entries":{"farming":{"reward":{"item":"minecraft:bread","count":1},"objectives":[{"item":"minecraft:wheat","count":4}]}}}

class TestBountifulCompiler(unittest.TestCase):
    def test_closed_single_delivery(self):
        files=m.compile_candidate(C,A,R)
        self.assertEqual(len(files),5)
        d=json.loads(files["config/bountiful/bounty_decrees/tmm_farming.json"])
        self.assertTrue(d["replace"])
        self.assertFalse(d["canWanderBuy"])
        p=json.loads(files["config/bountiful/bounty_pools/tmm_farming_objs.json"])
        self.assertEqual(next(iter(p["content"].values()))["amount"],{"min":4,"max":4})
        self.assertFalse(json.loads(files["config/bountiful/bountiful.json"])["bounty"]["allowDecreeMixing"])
    def test_profitable_delivery_is_allowed(self):
        r=copy.deepcopy(R)
        r["approved_entries"]["farming"]["objectives"][0]["count"]=2
        self.assertTrue(m.compile_candidate(C,A,r))
    def test_no_unknown_registry(self):
        r=copy.deepcopy(R)
        r["registered_items"].remove("minecraft:wheat")
        with self.assertRaises(ValueError):m.compile_candidate(C,A,r)
    def test_no_held_decree(self):
        r=copy.deepcopy(R)
        r["approved_entries"]["vampire"]=r["approved_entries"].pop("farming")
        with self.assertRaises(ValueError):m.compile_candidate(C,A,r)
    def test_removed_theurgy(self):
        r=copy.deepcopy(R)
        r["approved_entries"]["theurgy"]=r["approved_entries"].pop("farming")
        with self.assertRaises(ValueError):m.compile_candidate(C,A,r)
    def test_locked_occultism_rewards(self):
        expected={"minecraft:skeleton_skull","minecraft:wither_skeleton_skull","occultism:spirit_attuned_gem","occultism:afrit_essence","occultism:marid_essence"}
        occ=next(f for f in C["schools"] if f["id"]=="occultism")
        self.assertEqual(set(occ["reward_item_candidates"]),expected)
        r=copy.deepcopy(R)
        r["registered_items"]=sorted(expected | {"minecraft:gold_ingot","occultism:chalk_gold"})
        r["effective_emc"]={item:1 for item in r["registered_items"]}
        r["approved_reward_items"]=sorted(expected | {"occultism:chalk_gold"})
        r["approved_entries"]={"occultism":{"rewards":[{"item":item,"count":1} for item in sorted(expected)],"objectives":[{"item":"minecraft:gold_ingot","count":4}]}}
        files=m.compile_candidate(C,A,r)
        pool=json.loads(files["config/bountiful/bounty_pools/tmm_occultism_rews.json"])
        self.assertEqual({e["content"] for e in pool["content"].values()},expected)
        r["approved_entries"]["occultism"]["rewards"].append({"item":"occultism:chalk_gold","count":1})
        with self.assertRaisesRegex(ValueError,"owner-locked"):m.compile_candidate(C,A,r)
    def test_no_unapproved_settlement(self):
        r=copy.deepcopy(R)
        r["settlement"]="unknown"
        with self.assertRaises(ValueError):m.compile_candidate(C,A,r)
    def test_no_unapproved_reward(self):
        r=copy.deepcopy(R)
        r["approved_reward_items"]=[]
        with self.assertRaises(ValueError):m.compile_candidate(C,A,r)
    def test_no_wrong_artifact(self):
        r=copy.deepcopy(R)
        r["audit_hash"]="wrong"
        with self.assertRaises(ValueError):m.compile_candidate(C,A,r)

    def test_multiple_material_rewards(self):
        r=copy.deepcopy(R)
        r["settlement"]="approved_thematic_materials"
        r["registered_items"].append("minecraft:carrot")
        r["effective_emc"]["minecraft:carrot"]=4
        r["approved_reward_items"].append("minecraft:carrot")
        r["approved_entries"]["farming"]["rewards"]=[{"item":"minecraft:bread","count":1},{"item":"minecraft:carrot","count":2}]
        files=m.compile_candidate(C,A,r)
        p=json.loads(files["config/bountiful/bounty_pools/tmm_farming_rews.json"])
        self.assertEqual(len(p["content"]),2)
        r["approved_entries"]["farming"]["rewards"][1]["count"]=3
        self.assertTrue(m.compile_candidate(C,A,r))
    def test_native_kill_objective(self):
        r=copy.deepcopy(R)
        r["registered_entities"]=["minecraft:zombie"]
        r["approved_kill_entities"]=["minecraft:zombie"]
        r["approved_kill_emc_budget"]={"minecraft:zombie":3}
        r["approved_entries"]={"hunting":{"reward":{"item":"minecraft:bread","count":1},"objectives":[{"type":"entity","entity":"minecraft:zombie","count":2}]}}
        files=m.compile_candidate(C,A,r)
        p=json.loads(files["config/bountiful/bounty_pools/tmm_hunting_objs.json"])
        self.assertEqual(next(iter(p["content"].values()))["type"],"entity")
        r["approved_kill_entities"]=[]
        with self.assertRaises(ValueError):m.compile_candidate(C,A,r)

    def test_native_reputation_and_pair_exclusions(self):
        r=copy.deepcopy(R)
        r["balance_profile"]="native_v1"
        r["registered_items"]+=["minecraft:golden_carrot","minecraft:carrot"]
        r["effective_emc"].update({"minecraft:golden_carrot":100,"minecraft:carrot":16})
        r["approved_reward_items"].append("minecraft:golden_carrot")
        r["approved_entries"]={"farming":{"rewards":[{"item":"minecraft:bread","min":1,"max":2,"rarity":"COMMON"},{"item":"minecraft:golden_carrot","min":1,"max":1,"rarity":"UNCOMMON"}],"objectives":[{"item":"minecraft:wheat","min":1,"max":180},{"item":"minecraft:carrot","min":1,"max":64}]}}
        files=m.compile_candidate(C,A,r)
        cfg=json.loads(files["config/bountiful/bountiful.json"])["bounty"]
        self.assertEqual(cfg["fillerDifficultyModifierPercent"],75)
        rews=json.loads(files["config/bountiful/bounty_pools/tmm_farming_rews.json"])["content"]
        objs=json.loads(files["config/bountiful/bounty_pools/tmm_farming_objs.json"])["content"]
        self.assertEqual(rews["item_minecraft_bread"]["repRequired"],-30)
        self.assertEqual(rews["item_minecraft_golden_carrot"]["repRequired"],0)
        self.assertIn({"type":"item","content":"minecraft:wheat"},rews["item_minecraft_golden_carrot"]["forbids"])
        for rew in rews.values():
            for obj in objs.values():
                if {"type":obj["type"],"content":obj["content"]} in rew.get("forbids",[]):continue
                for count in range(rew["amount"]["min"],rew["amount"]["max"]+1):
                    for rep in range(rew["repRequired"],31):
                        import math
                        target=rew["unitWorth"]*count*1.75*(1-rep/75)
                        n=min(obj["amount"]["max"],max(obj["amount"]["min"],math.ceil(target/obj["unitWorth"])))
                        self.assertGreaterEqual(n*obj["unitWorth"]+1e-8,target)
    def test_native_rejects_no_feasible_objective(self):
        r=copy.deepcopy(R)
        r["balance_profile"]="native_v1"
        r["approved_entries"]["farming"]["reward"]["rarity"]="EPIC"
        with self.assertRaisesRegex(ValueError,"no feasible objective"):m.compile_candidate(C,A,r)
    def test_native_premium_only_has_no_rep_deadlock(self):
        r=copy.deepcopy(R)
        r["balance_profile"]="native_v1"
        r["registered_items"]=["astralsorcery:constellation_paper","minecraft:gold_ingot"]
        r["effective_emc"]={"astralsorcery:constellation_paper":512,"minecraft:gold_ingot":144}
        r["approved_reward_items"]=["astralsorcery:constellation_paper"]
        r["approved_entries"]={"astral_sorcery":{"rewards":[{"item":"astralsorcery:constellation_paper","count":1,"rarity":"EPIC"}],"objectives":[{"item":"minecraft:gold_ingot","min":1,"max":128}]}}
        files=m.compile_candidate(C,A,r)
        rew=next(iter(json.loads(files["config/bountiful/bounty_pools/tmm_astral_sorcery_rews.json"])["content"].values()))
        self.assertEqual(rew["repRequired"],-30)
        self.assertEqual(rew["unitWorth"],256)
        r["approved_entries"]["astral_sorcery"]["rewards"][0]["rarity"]="COMMON"
        with self.assertRaisesRegex(ValueError,"premium"):m.compile_candidate(C,A,r)

    def test_iron_all_ink_tiers_in_balance_draft(self):
        family=next(f for f in C["schools"] if f["id"]=="irons_spells")
        payouts={row["item"]:row for row in family["balance_reward_draft"]}
        for tier in ("common","uncommon","rare","epic","legendary"):
            item="irons_spellbooks:"+tier+"_ink"
            self.assertIn(item,family["reward_item_candidates"])
            self.assertEqual(payouts[item]["rarity"],tier.upper())
        self.assertIn("irons_spellbooks:arcane_essence",payouts)

    def test_board_worldgen_disabled(self):
        files=m.compile_candidate(C,A,R)
        cfg=json.loads(files["config/bountiful/bountiful.json"])
        self.assertEqual(cfg["board"]["villageGenFrequency"],0)
        self.assertEqual(C["board_distribution"]["inn"]["starting_decree"],"tmm_hunting")
    def test_gateway_criteria_native_and_group_safe(self):
        r=copy.deepcopy(R)
        r["balance_profile"]="native_v1"
        r["registered_items"]=["minecraft:bone","minecraft:arrow","minecraft:emerald"]
        r["effective_emc"]={"minecraft:bone":32,"minecraft:arrow":4,"minecraft:emerald":512}
        r["approved_reward_items"]=["minecraft:arrow","minecraft:emerald"]
        gates=["tmm:mob_ars_wilden_hunter","tmm:mob_irons_pyromancer"]
        r["registered_finite_gateways"]=gates
        r["approved_gateway_ids"]=gates
        r["approved_gateway_effort_emc"]={gates[0]:512,gates[1]:2048}
        r["approved_entries"]={"hunting":{"rewards":[{"item":"minecraft:arrow","count":16,"rarity":"COMMON"},{"item":"minecraft:emerald","count":1,"rarity":"RARE"}],"objectives":[{"type":"gateway","gateway":g,"min":1,"max":1} for g in gates]+[{"item":"minecraft:bone","min":4,"max":128}]}}
        files=m.compile_candidate(C,A,r)
        obs=json.loads(files["config/bountiful/bounty_pools/tmm_hunting_objs.json"])["content"]
        gate_entries=[e for e in obs.values() if e["type"]=="criteria"]
        self.assertEqual({e["conditions"]["gateway"] for e in gate_entries},set(gates))
        self.assertTrue(all(e["content"]=="gateways:finish_gateway" and e["amount"]=={"min":1,"max":1} for e in gate_entries))
        rewards=json.loads(files["config/bountiful/bounty_pools/tmm_hunting_rews.json"])["content"]
        self.assertIn({"type":"criteria","content":"gateways:finish_gateway"},rewards["item_minecraft_emerald"]["forbids"])
        self.assertNotIn({"type":"criteria","content":"gateways:finish_gateway"},rewards["item_minecraft_arrow"].get("forbids",[]))
        r["approved_gateway_ids"]=[]
        with self.assertRaisesRegex(ValueError,"unreviewed finite gateway"):m.compile_candidate(C,A,r)

    def test_candidate_objectives_and_locked_gateway_scope(self):
        excluded=set(C["gateway_objective_policy"]["excluded"])
        for family in C["general"]+C["schools"]+C["transformations"]:
            rewards={r["item"] for r in family.get("balance_reward_draft",[])}
            for row in family.get("balance_objective_draft",[]):
                if row["type"]=="item":
                    self.assertNotIn(row["item"],rewards)
                    self.assertIn(row["item"],family["items"])
                elif row["type"]=="entity":
                    self.assertIn(row["entity"],family["kill_candidates"])
                    self.assertIn(row["entity"],C["balance_draft"]["kill_budget_emc_proposal"])
                elif row["type"]=="gateway":
                    self.assertNotIn(row["gateway"],excluded)
                    self.assertEqual((row["min"],row["max"]),(1,1))
        occ=next(f for f in C["schools"] if f["id"]=="occultism")
        self.assertEqual(set(r["item"] for r in occ["balance_reward_draft"]),set(occ["reward_item_candidates"]))

    def test_all_school_reward_drafts_and_safe_lich_items(self):
        self.assertEqual(len(C["schools"]),24)
        self.assertTrue(all(f["balance_reward_draft"] for f in C["schools"]))
        forms={f["id"]:f for f in C["transformations"]}
        soul="witchery_forbidden_magic:soul_in_a_bottle"
        for name in ("lich_jawr","archlich","abomination"):
            self.assertIn(soul,{r["item"] for r in forms[name]["balance_reward_draft"]})
        for f in forms.values():
            self.assertNotIn("goety:soul_jar",{r["item"] for r in f.get("balance_reward_draft",[])})
            self.assertNotIn("goety:totem_of_souls",{r["item"] for r in f.get("balance_reward_draft",[])})
        self.assertFalse(forms["dracolich"].get("balance_reward_draft"))
        self.assertEqual(len(C["gateway_objective_policy"]["excluded"]),6)

    def test_easy_recipe_catalog_and_bound_output(self):
        families=C["general"]+C["schools"]
        self.assertEqual(len(families),30)
        reagents=[f["test_decree_recipe_reagent"] for f in families]
        self.assertEqual(len(set(reagents)),30)
        self.assertEqual(next(f for f in families if f["id"]=="irons_spells")["test_decree_recipe_reagent"],"irons_spellbooks:arcane_essence")
        self.assertEqual(next(f for f in families if f["id"]=="ars_nouveau")["test_decree_recipe_reagent"],"ars_nouveau:source_gem")
        self.assertTrue(all("test_decree_recipe_reagent" not in f for f in C["transformations"] if f["id"] not in C["decree_recipe_policy"]["specialist"]["supported_ids"]))
        for f in families:
            recipe=m.test_decree_recipe(C,f,{"minecraft:paper","bountiful:decree",f["test_decree_recipe_reagent"]})
            self.assertEqual(recipe["type"],"minecraft:crafting_shapeless")
            self.assertEqual(recipe["ingredients"],[{"item":"minecraft:paper"},{"item":f["test_decree_recipe_reagent"]}])
            self.assertEqual(recipe["result"]["components"]["bountiful:decree_data"],{"ids":["tmm_"+f["id"]],"rank":1})
        r=copy.deepcopy(R)
        r["decree_recipe_profile"]="test_paper_reagent_v1"
        with self.assertRaisesRegex(ValueError,"unregistered test decree"):m.compile_candidate(C,A,r)
        r["registered_items"]+=["minecraft:paper","bountiful:decree"]
        files=m.compile_candidate(C,A,r)
        self.assertEqual(len(files),6)
        recipe=json.loads(files["kubejs/data/tmm/recipe/bountiful/tmm_farming.json"])
        self.assertEqual(recipe["result"]["id"],"bountiful:decree")
        self.assertEqual(recipe["result"]["components"]["bountiful:decree_data"]["ids"],["tmm_farming"])
        self.assertFalse(any("tmm_hunting.json" in path for path in files))

    def test_specialist_signed_applications_fail_closed(self):
        forms={x["id"]:x for x in C["transformations"]}
        self.assertEqual(set(C["decree_recipe_policy"]["specialist"]["supported_ids"]),
            {"vampire","werewolf","lich_goety","lich_jawr","archlich","abomination","hunter","monk"})
        for name in C["decree_recipe_policy"]["specialist"]["supported_ids"]:
            form=forms[name]
            recipe=m.specialist_decree_application(C,form,{"minecraft:paper","bountiful:decree",form["test_decree_recipe_reagent"]})
            self.assertNotIn("bountiful:decree_data",recipe["result"]["components"])
            self.assertEqual(recipe["result"]["components"]["minecraft:custom_data"]["tmm_bountiful_decree_application"],"tmm_"+name)
        self.assertNotIn("test_decree_recipe_reagent",forms["dracolich"])
        r=copy.deepcopy(R)
        r["approved_form_decrees"]=["vampire"]
        with self.assertRaisesRegex(ValueError,"engine required"):m.compile_candidate(C,A,r)
        r["specialist_seal_engine"]="tmm_progression:signed_form_decree_v1"
        with self.assertRaisesRegex(ValueError,"without an approved bounty pool"):m.compile_candidate(C,A,r)
        r["registered_items"] += ["minecraft:paper","bountiful:decree","minecraft:bone","minecraft:glass_bottle","hexerei:blood_bottle"]
        r["effective_emc"].update({"minecraft:bone":4,"minecraft:glass_bottle":8,"hexerei:blood_bottle":32})
        r["approved_reward_items"].append("hexerei:blood_bottle")
        r["approved_entries"]["vampire"]={
            "reward":{"item":"hexerei:blood_bottle","count":1},
            "objectives":[{"item":"minecraft:bone","count":8}]}
        files=m.compile_candidate(C,A,r)
        key="kubejs/data/tmm/recipe/bountiful/tmm_vampire_application.json"
        self.assertIn(key,files)
        application=json.loads(files[key])
        self.assertEqual(application["result"]["components"]["minecraft:custom_data"],
            {"tmm_bountiful_decree_application":"tmm_vampire"})
        self.assertNotIn("bountiful:decree_data",application["result"]["components"])
        r["approved_form_decrees"]=["dracolich"]
        with self.assertRaisesRegex(ValueError,"unreviewed form family"):m.compile_candidate(C,A,r)


paired_spec = importlib.util.spec_from_file_location("offers", ROOT / "scripts/bountiful_offers.py")
offers = importlib.util.module_from_spec(paired_spec)
paired_spec.loader.exec_module(offers)


class TestPairedOffers(unittest.TestCase):
    def setUp(self):
        self.data = offers.ledger()
        self.routes = {h["id"]: h["source"] for h in self.data["hunts"]}  # simulated full access
        self.limits = {lot["id"]: 64 for lot in self.data["orders"]}
        self.gates = {g["id"]: 101 for g in self.data["gateways"]}  # fixture, never a real allowance
        self.cli = [sys.executable, str(ROOT / "scripts/compile_bountiful_contracts.py"), "--paired"]

    def test_reviewed_ledger_and_historical_ids(self):
        digest = hashlib.sha256(json.dumps(self.data, sort_keys=True).encode()).hexdigest()
        self.assertEqual(digest, "4dd5e5a826e487dd8342aeaad99764e3687041466936f684210ea970a124174d")
        offers.review_creatures(self.data)
        hunts = self.data["hunts"]
        self.assertEqual(len({h["id"] for h in hunts}), 206)
        self.assertEqual(len({h["egg"] for h in hunts}), 206)
        self.assertEqual(Counter(h["pool"] for h in hunts),
                         dict(Zombie=1, Skeleton=1, Local=11, Field=86, Danger=29, Reserve=78))
        namespaces = Counter(h["id"].split(":")[0] for h in hunts if h["qty"])
        self.assertEqual((len(namespaces), sum(namespaces.values()) - namespaces["minecraft"]), (16, 101))
        with (ROOT / "docs/qa/surveys-2026-11-18/items.csv").open(encoding="utf-8-sig", newline="") as f:
            registry = {row["id"] for row in csv.DictReader(f)}
        self.assertFalse(({h["egg"] for h in hunts} | set(self.limits)) - registry)
        hunts[0]["id"] = "minecraft:wither"
        with self.assertRaises(ValueError):
            offers.review_creatures(self.data)

    def test_opt_in_native_staples_only(self):
        payload = json.loads(subprocess.check_output(self.cli + ["staples"]))
        self.assertEqual(payload, offers.pilot())
        self.assertEqual(payload["schema"], 1)
        self.assertEqual([(o["id"], o["target"], o["count"], o["coins"], o["minutes"]) for o in payload["offers"]],
                         [("tmm:zombie", "minecraft:zombie", 8, 1200, 20),
                          ("tmm:skeleton", "minecraft:skeleton", 6, 1200, 20)])
        for o in payload["offers"]:
            self.assertEqual((o["kind"], o["slot"], o["decree"]), ("hunt", "staple", "tmm_hunting"))
        invalid = subprocess.run(self.cli + ["staples", "--out", "config"], capture_output=True)
        self.assertNotEqual(invalid.returncode, 0)
        self.data["hunts"][0]["coins"] += 1
        with self.assertRaisesRegex(ValueError, "unreviewed staple"):
            offers.pilot(self.data)

    def test_rotation_and_inn_split(self):
        def rotate(turn, seed=97):
            return offers.board(self.data, seed, turn * 120, 0, self.routes, self.limits, gateways=self.gates)
        self.assertEqual(rotate(0), rotate(0))
        self.assertNotEqual(rotate(0), rotate(0, 98))
        counts = Counter()
        previous = {}
        for turn in range(43):
            row = rotate(turn)
            self.assertEqual(Counter(o["decree"] for o in row), dict.fromkeys(offers.INN, 7))
            self.assertEqual(len({o["target"] for o in row}), 21)
            self.assertEqual([o["slot"] for o in row[:7]],
                             ["staple", "staple", "local", "field", "field", "danger", "gateway"])
            self.assertEqual([o["minutes"] for o in row], [20] * 3 + [40] * 4 + [60] * 14)
            for o in row[:6]:
                counts[o["target"]] += 1
                if o["slot"] != "staple":
                    self.assertNotEqual(previous.get(o["slot"]), o["target"])
                    previous[o["slot"]] = o["target"]
        self.assertEqual(set(counts), {h["id"] for h in self.data["hunts"] if h["qty"]})
        self.assertEqual(counts.pop("minecraft:zombie"), 43)
        self.assertEqual(counts.pop("minecraft:skeleton"), 43)
        self.assertEqual(max(counts.values()), 4)
        self.assertNotEqual(rotate(42)[4]["target"], rotate(43)[3]["target"])

    def test_access_substitution_and_per_player_premium(self):
        routes = {"minecraft:witch": "Overworld", "minecraft:phantom": "Overworld"}
        def row(seconds, level, access=routes):
            return offers.board(self.data, 3, seconds, level, access, {})
        self.assertEqual(row(0, 0, {}), offers.pilot()["offers"])
        self.assertEqual(row(0, 0), row(119, 0))
        first = row(0, 0)
        self.assertEqual({o["target"] for o in first[2:]}, set(routes))
        self.assertIsNone(offers.premium_key(first[0], "p"))
        key = offers.premium_key(first[2], "p")
        self.assertEqual(key, offers.premium_key(row(119, 25)[2], "p"))
        self.assertNotEqual(key, offers.premium_key(first[2], "q"))
        renewed = next(o for o in row(120, 0) if o["id"] == first[2]["id"])
        self.assertNotEqual(key, offers.premium_key(renewed, "p"))
        self.assertEqual(first[2]["coins"], 3000)
        self.assertEqual(row(0, 25)[2]["coins"], 24000)

    def test_native_egg_match_is_not_sufficient(self):
        target = "ars_nouveau:wilden_hunter"
        egg = next(h["egg"] for h in self.data["hunts"] if h["id"] == target)
        snapshot = {"schema": 1, "tag": "apothic_spawners:blacklisted_from_spawners",
                    "native_eligible_pairs": {target: egg}, "blocked_entity_ids": [], "held_noncanonical_eggs": []}
        tested = {target: dict(egg=egg, hostile=True, survival=True, spawner=True, timing={"seconds": 20})}
        def checked(**updates):
            return offers.verified_repeats(self.data, {**snapshot, **updates}, tested)
        self.assertFalse(checked(blocked_entity_ids=[target]))
        self.assertFalse(checked(held_noncanonical_eggs=[egg]))
        self.assertFalse(checked(native_eligible_pairs={target: "minecraft:cow_spawn_egg"}))
        self.assertFalse(offers.verified_repeats(self.data, snapshot, {}))
        reserve = next(h for h in self.data["hunts"] if h["pool"] == "Reserve")
        snapshot["native_eligible_pairs"][reserve["id"]] = reserve["egg"]
        self.assertNotIn(reserve["id"], offers.eligible_eggs(self.data, snapshot))
        self.assertIn(reserve["id"], offers.eligible_eggs(self.data, snapshot, reserve=True))
        repeats = checked()
        self.assertEqual(offers.requested_repeat(repeats, egg=egg), target)
        self.assertEqual(offers.requested_repeat(repeats, completed=target), target)
        def hunts(routes):
            return offers.hunting(self.data, 1, 0, 0, routes, repeats=repeats, request=target)
        self.assertEqual(len(hunts({})), 2)
        row = hunts(self.routes)
        self.assertEqual(row[0:2], offers.pilot()["offers"])
        self.assertEqual((row[4]["slot"], row[4]["target"], row[4]["coins"]), ("repeat", target, 1200))
        self.assertIsNone(offers.premium_key(row[4], "p"))
        repeats[target]["timing"]["outside"] = 8000
        posted = offers.hunting(self.data, 1, 0, 0, {target: "verified"}, repeats=repeats)
        self.assertEqual(posted[2]["coins"], 4000)
        self.assertEqual(hunts(self.routes)[4]["coins"], 4000)

    def test_one_trip_distinct_production_and_spare_slots(self):
        self.assertEqual(len(self.limits), 59)
        self.assertEqual(offers.stack_count(1024, 64), 16)
        self.assertEqual(offers.stack_count(128, 16), 8)
        lot = self.data["orders"][0]
        self.assertIsNone(offers.shipment(lot, 16))
        self.assertEqual(offers.shipment(lot, 64)["decree"], "tmm_salvage")
        decrees = ("tmm_mining", "tmm_farming", "tmm_crafting_forestry")
        row = offers.board(self.data, 17, 120, 25, {}, self.limits, decrees=decrees)
        self.assertEqual(len({o["target"] for o in row}), 21)
        distribution = Counter(o["decree"] for o in row)
        self.assertEqual(distribution["tmm_mining"], 5)
        self.assertGreaterEqual(min(distribution[k] for k in decrees[1:]), 7)
        self.assertTrue(all(o["kind"] == "delivery" and o["minutes"] == 60 for o in row))
        self.assertEqual(row, offers.board(self.data, 17, 120, 0, {}, self.limits, decrees=decrees))
        with self.assertRaises(ValueError):
            offers.board(self.data, 0, 0, 0, {}, {}, decrees=(*decrees, "tmm_hunting"))

    def test_weak_or_duplicate_material_falls_back_to_coins(self):
        def preview(materials):
            return offers.board(self.data, None, 0, 0, {}, self.limits,
                                decrees=("tmm_culinary",), materials=materials)
        coins = preview({})
        def reward(item, count, emc):
            return {"item": "minecraft:" + item, "count": count, "max_stack": 64, "unit_emc": emc}
        alternatives = [reward("carrot", 1, 64), reward("golden_carrot", 1, 1880),
                        reward("golden_carrot", 16, 1880), reward("golden_carrot", 32, 1880),
                        reward("emerald", 2, 16384)]
        row = preview({offer["target"]: reward for offer, reward in zip(coins, alternatives)})
        self.assertEqual([o["target"] for o in row], [o["target"] for o in coins])
        self.assertEqual([o["material"]["item"] for o in row if "material" in o],
                         ["minecraft:golden_carrot", "minecraft:emerald"])
        self.assertEqual(row[2]["opportunityCost"], coins[2]["coins"])
        self.assertEqual(sum(o["coins"] > 0 for o in row[:7]), 5)

    def test_current_store_and_industrial_competition(self):
        self.assertEqual(offers.review_shop(self.data), {"starterGear": 1073, "remaining": 127, "staleBenchmarks": []})
        prices = {item: coins / count for item, count, coins, _ in self.data["shop"]}
        self.assertEqual(len(prices), 228)
        industrial = {"minecraft:" + k + "_block": (k, blocks, prior, unit)
                      for k, blocks, prior, unit in self.data["bulk"]}
        chapter = (ROOT / "config/ftbquests/quests/chapters/endgame_roadmap.snbt").read_text()
        for lot in self.data["orders"]:
            item = lot["id"]
            prior = 0
            if item in industrial:
                name, blocks, prior, emc = industrial[item]
                self.assertIsNone(offers.shipment(lot, 64))
                self.assertEqual((lot["qty"], lot["emc"]), (blocks, emc * 9))
                product = name + ("_ingot" if name in ("copper", "iron") else "")
                direct = 9 * prices["minecraft:" + product]
                quest, = (q for q in chapter.split("\n\t\t{") if "can_repeat: true" in q and item in q)
                self.assertIn(f"qshop currency give {{p}} coins {prior}\"", quest)
                self.assertIn(f"count: {blocks}L, consume_items: true", quest)
            else:
                direct = prices.get(item, 0)
            self.assertEqual(lot["shop"], direct)
            price = offers.delivery_quote(lot["qty"], lot["emc"], max(prior, direct * lot["qty"]))
            self.assertEqual(lot["coins"], price, item)

    def test_whole_cycles_and_earnings(self):
        self.assertEqual([offers.reputation(level) for level in (-30, 0, 4, 5, 14, 15, 24, 25, 30)],
                         [1, 1, 1, 2, 2, 4, 4, 8, 8])
        trials = offers.trials(self.data)
        self.assertEqual([(round(t["huntNet"]), round(t["deliveryNet"]), t["meetsLead"]) for t in trials.values()],
                         [(753, 118, True), (5640, 1620, True), (28590, 18500, True), (28590, 92500, False)])
        self.assertEqual(trials["stress"]["requiredAtLedgerPrices"], 46320)
        self.assertEqual(trials["stress"]["tunedHunt"], 46320)
        self.assertEqual(offers.delivery_quote(1, 1, 1, costs=30, outside=81, minutes=10), 1002)
        trial = offers.compare(self.data["hunts"][0], self.data["orders"][0], 0, 90, 70, 40,
                               handling=20, loot=10000, outside=3000)
        self.assertEqual(trial["huntNet"], 753.33)
        self.assertEqual(trial["requiredAtLedgerPrices"], 6820)
        self.assertGreater(trial["tunedHunt"], 6820)

    def test_gateway_fee_never_multiplies_ingredient_allowance(self):
        gates = self.data["gateways"]
        for turn in (0, 1):
            g = gates[turn]
            self.assertIn(g["id"], offers.read("manifest/bountiful-current-economy-review.json")["approved_gateway_ids"])
            quote = offers.pearl(g, {}, 16)
            self.assertIsNone(quote["allowance"])
            self.assertEqual(quote["ingredients"]["minecraft:iron_ingot"], 2)
            self.assertEqual(sum(quote["ingredients"].values()), 5)
            self.assertEqual(offers.pearl(g, {k: 17 for k in quote["ingredients"]}, 16)["allowance"], 6)
            posted = offers.hunting(self.data, None, turn, 25, {}, gateways=self.gates)[-1]
            self.assertEqual((posted["target"], posted["coins"], posted["allowance"]), (g["id"], 8 * g["fee"], 101))

    def test_legacy_recipes_and_specialists_held(self):
        result = offers.report()
        self.assertFalse(result["installReady"])
        self.assertFalse(result["nativeMatchesAwaitingSurvivalTest"])
        self.assertTrue(all(r["oneTrip"] is None and r["mappedFloorCoins"] is None for r in result["orders"]))
        decrees = result["decreeReview"]
        self.assertEqual((len(decrees["heldSchools"]), len(decrees["heldFormsAndClasses"])), (24, 13))
        self.assertEqual(decrees["specialistConflicts"], {"minecraft:bone": ["hunting", "werewolf"],
                                                         "goety:ectoplasm": ["goety", "lich_goety"]})
        for decree in offers.INN:
            recipe = offers.read(f"kubejs/data/tmm/recipe/bountiful/{decree}.json")
            self.assertEqual(recipe["ingredients"][1]["item"], decrees["paperPlus"][decree[4:]])

    def test_same_export_stack_and_denomination_checks(self):
        with tempfile.TemporaryDirectory() as folder:
            sha = "e" * 40
            values = {"tmm:coin": 1600, "tmm:penny": 100, "minecraft:rotten_flesh": 3200}
            common = dict(schema_version=1, registry_items=3, mapped_positive=3, mapped_zero=0, unmapped=0)
            info = dict(source_sha_label=sha, projecte_map_generation=12)
            facts = {k: dict(max_stack=16, food=False, spawn_egg=False, block_item=False,
                             relic_template=False, tags=[]) for k in values}
            raw = json.dumps(dict(schema_version=2, items=facts, gem_provider=False, gem_variants=[], **info)).encode()
            Path(folder, "shop-items.json").write_bytes(raw)
            payloads = {"items": list(values), "emc": values,
                        "status": dict(**common, unmapped_ids=[], mapped_zero_ids=[]),
                        "metadata": dict(**common, **info, shop_items_sha256=hashlib.sha256(raw).hexdigest())}
            for name, payload in payloads.items():
                Path(folder, name + ".json").write_text(json.dumps(payload))
            args = self.cli + ["report", "--snapshot", folder, "--expected-source-sha", sha,
                               "--expected-denomination-multiplier"]
            report = json.loads(subprocess.check_output(args + ["100"]))
            self.assertFalse(report["installReady"])
            lot = report["orders"][0]
            self.assertEqual((lot["mappedFloorCoins"], lot["stacks"], lot["oneTrip"]), (3072, 64, False))
            bad = subprocess.run(args + ["1"], text=True, capture_output=True)
            self.assertIn("Mapped currency anchor differs", bad.stderr)
            self.assertNotEqual(bad.returncode, 0)


if __name__ == "__main__":
    unittest.main()
