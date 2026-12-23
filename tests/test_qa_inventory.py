import hashlib
import io
import zipfile
import json
from pathlib import Path
import sys
import subprocess
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from verify_qa_inventory import inventory, scheduled_report, target_report, for_side, verify_directory, verify_unique_native_ids, verify_utilities_defaults


def jar_bytes(mid=None, nested=False):
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w") as jar:
        if mid:
            jar.writestr(zipfile.ZipInfo("META-INF/neoforge.mods.toml"), f'[[mods]]\nmodId="{mid}"\nversion="1"\n')
        else:
            jar.writestr(zipfile.ZipInfo("META-INF/MANIFEST.MF"), "Manifest-Version: 1.0\n")
        if nested:
            jar.writestr(zipfile.ZipInfo("META-INF/jarjar/library.jar"), jar_bytes("nested_library"))
    return buffer.getvalue()


class ScheduledRosterTest(unittest.TestCase):
    def setUp(self):
        self.jar = dict(filename="terrain-1.9.jar", side="both", hash="a"*128)
        self.entry = dict(self.jar, status="included", issue=837, owner="Worldgen",
                          reason="Fresh-world trial", replaces="tectonic", requires=["library"],
                          evidence="https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/837#issuecomment-123")
        self.target = dict(scheduled_mods={"terrain": self.entry},
                           required_mod_ids=["terrain", "library"], required_first_party_mod_ids=[])
        self.rows = [dict(self.jar, mod_id="terrain"), dict(mod_id="library", side="both")]

    def report(self):
        return scheduled_report(self.target, self.rows, [])

    def test_included_requires_exact_pin_and_dependencies(self):
        self.assertEqual(len(self.report()["included"]), 1)
        for field, changed in (("filename", "terrain-old.jar"), ("side", "client"), ("hash", "b"*128)):
            with self.subTest(field=field), self.assertRaisesRegex(ValueError, "mismatched"):
                scheduled_report(self.target, [dict(self.rows[0], **{field: changed}), self.rows[1]], [])
        with self.assertRaisesRegex(ValueError, "mismatched"):
            scheduled_report(self.target, self.rows[1:], [])
        self.rows[1]["side"] = "client"
        with self.assertRaisesRegex(ValueError, "requires library"):
            self.report()
        self.rows.pop()
        with self.assertRaisesRegex(ValueError, "requires library"):
            self.report()

    def test_terrain_replacement_excludes_old_provider(self):
        self.rows.append(dict(mod_id="tectonic"))
        with self.assertRaisesRegex(ValueError, "must replace tectonic"):
            self.report()

    def test_first_party_update_cannot_use_previous_release(self):
        self.entry.update(supersedes="old.jar", requires=[])
        self.target.update(required_mod_ids=[], required_first_party_mod_ids=["terrain"])
        module = dict(mod_id="terrain", release=dict(filename=self.jar["filename"], sha256=self.jar["hash"]))
        self.assertEqual(len(scheduled_report(self.target, [], [module])["included"]), 1)
        module["release"]["filename"] = self.entry["filename"] = "old.jar"
        with self.assertRaisesRegex(ValueError, "mismatched"):
            scheduled_report(self.target, [], [module])

    def test_deferral_needs_decision_and_must_match_roster(self):
        self.entry["status"] = "owner-deferred"
        with self.assertRaisesRegex(ValueError, "active"):
            self.report()
        self.rows.pop(0)
        self.target["required_mod_ids"].remove("terrain")
        self.assertEqual(len(self.report()["owner-deferred"]), 1)
        self.entry.pop("evidence")
        with self.assertRaisesRegex(ValueError, "evidence"):
            self.report()

    def test_unknown_state_or_lost_selection(self):
        self.entry["status"] = "ready"
        with self.assertRaisesRegex(ValueError, "disposition"):
            self.report()
        for state in ("pending", "blocked"):
            self.entry["status"] = state
            with self.assertRaisesRegex(ValueError, "removed"):
                scheduled_report(dict(self.target, scheduled_mods={}), [], [], self.target)
        del self.target["scheduled_mods"]
        with self.assertRaisesRegex(ValueError, "scheduled_mods"):
            self.report()


class InventoryTest(unittest.TestCase):
    def test_reviewed_assembly_pins_match_current_pack_without_downloads(self):
        from pin_next_test_mods import DRAGON_FILE_ID, verify_existing_pins
        root = Path(__file__).resolve().parents[1]
        verify_existing_pins(root)
        with tempfile.TemporaryDirectory() as directory:
            fixture = Path(directory)
            (fixture / "mods").mkdir()
            for mod_id in ("dragon-survival", "comforts", "colorful-hearts"):
                name = f"mods/{mod_id}.pw.toml"
                (fixture / name).write_bytes((root / name).read_bytes())
            dragon = fixture / "mods/dragon-survival.pw.toml"
            dragon.write_text(dragon.read_text().replace(
                f"file-id = {DRAGON_FILE_ID}", f"file-id = {DRAGON_FILE_ID + 1}"))
            with self.assertRaisesRegex(ValueError, "Dragon Survival assembly pin differs"):
                verify_existing_pins(fixture)

    def test_safe_spawn_toggle_matches_independent_target(self):
        import shutil
        import tomllib
        source = Path(__file__).resolve().parents[1]
        modules = json.loads((source / "manifest/first-party-runtime.json").read_text())["modules"]
        index = tomllib.loads((source / "index.toml").read_text())
        names = ["config/tyr-utilities-compatibility.toml",
                 "defaultconfigs/tmm-safe-spawn-server.toml",
                 "config/tmm-safe-spawn-server.toml",
                 "kubejs/data/apothic_spawners/tags/entity_type/blacklisted_from_spawners.json",
                 "kubejs/data/ars_elemental/tags/item/blacklist_bag_item.json",
                 "kubejs/data/tmm/tags/entity_type/capture_blacklist.json",
                 "kubejs/data/tmm/tags/entity_type/replication_blacklist.json",
                 "kubejs/data/tmm/tags/item/non_nestable_embedded_containers.json",
                 "kubejs/data/tmm/tags/item/reference_backed_storage.json"]
        if not any(m.get("mod_id") == "tmm_safe_spawn" and m.get("release") for m in modules):
            self.skipTest("No selected Utilities release")
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "manifest").mkdir()
            for name in names:
                path = root / name
                path.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(source / name, path)
            def set_case(expected, server, global_server, extra_change=False):
                for name, value in zip(names[1:3], (server, global_server)):
                    path = root / name
                    content = (source / name).read_text()
                    import re
                    content = re.sub(r"(?m)^enabled = (true|false)$", "enabled = " + str(value).lower(), content)
                    if extra_change and name == names[1]:
                        content = content.replace("searchRadius = 10000", "searchRadius = 9999")
                    path.write_text(content)
                (root / "manifest/next-qa-target.json").write_text(json.dumps(expected))
                (root / "index.toml").write_text('hash-format = "sha256"\n' + "\n".join(
                    f'[[files]]\nfile = "{name}"\nhash = "{hashlib.sha256((root/name).read_bytes()).hexdigest()}"\n'
                    for name in names))
            common = root / names[0]
            original = "".join(line for line in common.read_text().splitlines(keepends=True)
                               if not line.strip().startswith("disableBackportPearlTickets"))
            common.write_text(original)
            for target, enabled in (({}, True), ({"safe_spawn_enabled": True}, True), ({"safe_spawn_enabled": False}, False)):
                set_case(target, enabled, enabled)
                self.assertEqual(verify_utilities_defaults(root, modules), [])
            backport = {"required_mod_ids": ["vanilla-backport"]}
            set_case(backport, True, True)
            with self.assertRaisesRegex(ValueError, "compatibility defaults"):
                verify_utilities_defaults(root, modules)
            with common.open("a") as config:
                config.write("\ndisableBackportPearlTickets = true\n")
            set_case(backport, True, True)
            self.assertEqual(verify_utilities_defaults(root, modules), [])
            common.write_text(original)
            for target, server, global_server, drift in (
                ({}, False, False, False),
                ({"safe_spawn_enabled": False}, True, False, False),
                ({"safe_spawn_enabled": False}, False, True, False),
                ({"safe_spawn_enabled": False}, False, False, True),
                ({"safe_spawn_enabled": "false"}, False, False, False),
            ):
                set_case(target, server, global_server, drift)
                with self.assertRaises(ValueError):
                    verify_utilities_defaults(root, modules)
            # Re-hash a tampered config to prove the policy check is independent
            # of the Packwiz digest chain.
            for field, replacement in (("maxSearchMillis = 60000", "maxSearchMillis = 120000"),
                                       ("searchUnderground = false", "searchUnderground = true")):
                set_case({"safe_spawn_enabled": True}, True, True)
                config = root / names[1]
                text = config.read_text()
                if field not in text:
                    continue  # Historical pre-deadline release fixture.
                old_hash = hashlib.sha256(config.read_bytes()).hexdigest()
                config.write_text(text.replace(field, replacement))
                lock = root / "index.toml"
                lock.write_text(lock.read_text().replace(old_hash, hashlib.sha256(config.read_bytes()).hexdigest(), 1))
                with self.assertRaisesRegex(ValueError, "Safe Spawn defaults differ"):
                    verify_utilities_defaults(root, modules)

            # Exercise the previous configuration even after the update lands.
            common = root / names[0]
            common.write_text("".join(line for line in common.read_text().splitlines(keepends=True)
                                      if not line.strip().startswith("inventoryBookFix")))
            previous = [{"mod_id":"tmm_safe_spawn", "release":{"tag":"v0.1.3-dev"}}]
            set_case({}, True, True)
            self.assertEqual(verify_utilities_defaults(root, previous), [])
            with self.assertRaisesRegex(ValueError, "compatibility defaults"):
                verify_utilities_defaults(root, modules)
            scheduled = {"scheduled_mods": {"tmm_safe_spawn": {"status": "included"}}}
            set_case(scheduled, True, True)
            with self.assertRaisesRegex(ValueError, "compatibility defaults"):
                verify_utilities_defaults(root, modules)
            with (root / names[0]).open("a") as config:
                config.write("\ninventoryBookFix = true\n")
            set_case(scheduled, True, True)
            self.assertEqual(verify_utilities_defaults(root, modules), [])

    def test_native_duplicate_even_with_different_filenames(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            a, b = root / "old.jar", root / "new.jar"
            a.write_bytes(jar_bytes("same"))
            b.write_bytes(jar_bytes("same"))
            with self.assertRaisesRegex(ValueError, "Duplicate native mod provider same"):
                verify_unique_native_ids([a, b])

    def test_dual_metadata_prefers_neoforge_like_actual_aquaculture_delight(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "aquaculturedelight-1.2.0-neoforge-1.21.1.jar"
            with zipfile.ZipFile(path, "w") as jar:
                jar.writestr("META-INF/neoforge.mods.toml",
                             '[[mods]]\nmodId="aquaculturedelight"\nversion="1.2.0"\n')
                jar.writestr("META-INF/mods.toml",
                             '[[mods]]\nmodId="aquaculturedelight"\nversion="1.1.0"\n')
            result = verify_unique_native_ids([path])
            self.assertEqual(result["native_ids"], {"aquaculturedelight": path.name})
            self.assertEqual(result["dual_metadata_neoforge_selected"], [path.name])
            other = Path(directory) / "different-name.jar"
            other.write_bytes(jar_bytes("aquaculturedelight"))
            with self.assertRaisesRegex(ValueError, "Duplicate native mod provider aquaculturedelight"):
                verify_unique_native_ids([path, other])

    def test_inactive_legacy_ids_do_not_create_phantom_neoforge_collisions(self):
        with tempfile.TemporaryDirectory() as directory:
            a, b = Path(directory) / "dual.jar", Path(directory) / "other.jar"
            with zipfile.ZipFile(a, "w") as jar:
                jar.writestr("META-INF/neoforge.mods.toml", '[[mods]]\nmodId="active"\n')
                jar.writestr("META-INF/mods.toml", '[[mods]]\nmodId="other"\n')
            b.write_bytes(jar_bytes("other"))
            self.assertEqual(verify_unique_native_ids([a, b])["native_ids"],
                             {"active": a.name, "other": b.name})

    def test_invalid_active_descriptor_never_falls_back_to_legacy(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "broken.jar"
            with zipfile.ZipFile(path, "w") as jar:
                jar.writestr("META-INF/neoforge.mods.toml", 'not valid toml')
                jar.writestr("META-INF/mods.toml", '[[mods]]\nmodId="valid"\n')
            with self.assertRaises(ValueError):
                verify_unique_native_ids([path])

    def test_duplicate_descriptor_member_still_rejected(self):
        import warnings
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "ambiguous.jar"
            for location in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml"):
                with zipfile.ZipFile(path, "w") as jar:
                    for name in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml"):
                        jar.writestr(name, '[[mods]]\nmodId="valid"\n')
                    with warnings.catch_warnings():
                        warnings.simplefilter("ignore", UserWarning)
                        jar.writestr(location, '[[mods]]\nmodId="other"\n')
                with self.assertRaisesRegex(ValueError, "Ambiguous native metadata"):
                    verify_unique_native_ids([path])

    def test_legacy_only_preserves_conservative_duplicate_audit(self):
        with tempfile.TemporaryDirectory() as directory:
            a, b = Path(directory) / "legacy.jar", Path(directory) / "native.jar"
            with zipfile.ZipFile(a, "w") as jar:
                jar.writestr("META-INF/mods.toml", '[[mods]]\nmodId="legacy"\n')
            result = verify_unique_native_ids([a])
            self.assertEqual(result["legacy_only_metadata_audit"], [a.name])
            b.write_bytes(jar_bytes("legacy"))
            with self.assertRaisesRegex(ValueError, "Duplicate native mod provider legacy"):
                verify_unique_native_ids([a, b])

    def test_library_containers_are_reported_without_false_top_level_duplicate(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            a, b = root / "library.jar", root / "mod.jar"
            a.write_bytes(jar_bytes(nested=True))
            b.write_bytes(jar_bytes("main_mod", nested=True))
            result = verify_unique_native_ids([a, b])
            self.assertEqual(result["native_ids"], {"main_mod": "mod.jar"})
            self.assertEqual(result["no_top_level_metadata"], ["library.jar"])
            self.assertEqual(result["nested_archive_owners"], ["library.jar", "mod.jar"])

    def test_invalid_archive_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "bad.jar"
            path.write_bytes(b"not a zip")
            with self.assertRaisesRegex(ValueError, "not a JAR"):
                verify_unique_native_ids([path])

    def test_missing_wrong_bytes_and_side(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "mods").mkdir()
            (root / "manifest").mkdir()
            rows, entries = [], []
            for mid, side in (("dragon", "both"), ("hearts", "client"), ("serveronly", "server")):
                rows.append({"id": mid, "desired": True, "enabled_in_pack": True})
                pin = root / "mods" / (mid + ".pw.toml")
                h = hashlib.sha256(jar_bytes(mid)).hexdigest()
                pin.write_text(f'filename = "{mid}.jar"\nside = "{side}"\n[download]\nhash-format = "sha256"\nhash = "{h}"\n')
                entries.append(f'[[files]]\nfile = "mods/{mid}.pw.toml"\nmetafile = true\nhash = "{hashlib.sha256(pin.read_bytes()).hexdigest()}"\n')
            index = root / "index.toml"
            index.write_text('hash-format = "sha256"\n' + "\n".join(entries))
            (root / "pack.toml").write_text('[index]\nfile = "index.toml"\nhash-format = "sha256"\nhash = "' + hashlib.sha256(index.read_bytes()).hexdigest() + '"\n')
            (root / "manifest/mods.json").write_text(json.dumps({"mods": rows + [{"id":"missing", "desired":True, "enabled_in_pack":False}]}))
            (root / "manifest/first-party-runtime.json").write_text('{"modules":[{"mod_id":"custom"}]}')
            target = {"schema":1, "required_mod_ids":["dragon","hearts","serveronly","missing"],"required_first_party_mod_ids":["custom"], "scheduled_mods":{}}
            (root / "manifest/next-qa-target.json").write_text(json.dumps(target))
            self.assertEqual(target_report(root)["missing"], ["missing"])
            with self.assertRaisesRegex(ValueError, "target incomplete"):
                target_report(root, strict_pins=True)
            with self.assertRaises(ValueError):
                target_report(root, True)
            target["required_mod_ids"].remove("missing")
            (root / "manifest/next-qa-target.json").write_text(json.dumps(target))
            self.assertTrue(target_report(root, True)["ready"])
            output = root / "step-output"
            cli = [sys.executable, str(Path(__file__).resolve().parents[1] / "scripts/verify_qa_inventory.py"),
                   "--root", str(root), "--readiness-output", str(output)]
            subprocess.run(cli, check=True, capture_output=True)
            self.assertEqual(output.read_text(), "ready=true\n")
            for state in ("pending", "blocked"):
                target["scheduled_mods"] = {"new-mod": dict(issue=431, owner="Intake", status=state,
                                                         reason="Awaiting provider", side="both")}
                (root / "manifest/next-qa-target.json").write_text(json.dumps(target))
                report = target_report(root)
                self.assertFalse(report["ready"])
                self.assertIn("Awaiting provider", report["scheduled_mods"]["holds"][0])
                with self.assertRaisesRegex(ValueError, "Scheduled mods unresolved: new-mod"):
                    target_report(root, True)
            subprocess.run(cli + ["--strict-pins"], check=True, capture_output=True)
            self.assertEqual(output.read_text(), "ready=true\nready=false\n")
            self.assertNotEqual(subprocess.run(cli + ["--strict-target"], capture_output=True).returncode, 0)
            mods = root / "installed"
            mods.mkdir()
            extra = root / "custom.jar"
            extra.write_bytes(jar_bytes("custom"))
            server = for_side(inventory(root), "server", [extra])
            self.assertEqual({x["filename"] for x in server}, {"dragon.jar","serveronly.jar","custom.jar"})
            self.assertEqual({x["filename"] for x in for_side(inventory(root),"client")}, {"dragon.jar","hearts.jar"})
            for name in ("dragon","serveronly","custom"):
                (mods / (name + ".jar")).write_bytes(jar_bytes(name))
            verify_directory(mods, server)
            (mods / "dragon.jar").unlink()
            with self.assertRaises(ValueError):
                verify_directory(mods, server)
            (mods / "dragon.jar").write_bytes(b"incorrect")
            with self.assertRaises(ValueError):
                verify_directory(mods, server)
            (mods / "dragon.jar").write_bytes(jar_bytes("dragon"))
            (mods / "hearts.jar").write_bytes(jar_bytes("hearts"))
            with self.assertRaises(ValueError):
                verify_directory(mods, server)
            (root / "mods/dragon.pw.toml").unlink()
            with self.assertRaises(ValueError):
                inventory(root)


if __name__ == "__main__":
    unittest.main()
