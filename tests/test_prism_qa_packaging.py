#!/usr/bin/env python3
"""Offline regression for QA-only options packaging.

Uses dummy first-party JARs and bootstrap only; never distributes them.
Actual downloader/server/client testing remains in the full workflow.
"""
from __future__ import annotations
import hashlib
import json
from unittest.mock import patch
import pathlib
import tomllib
import subprocess
import sys
import tempfile
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
BUILDER = ROOT / "scripts/build_full_integration_prism.py"

def test_verified_repository_context() -> None:
    sys.path.insert(0, str(ROOT / "scripts"))
    import build_full_integration_prism as builder

    commit = "a" * 40
    personal = {
        "id": 1457296889,
        "full_name": "heatwaveqc/Too-Much-Magic-Modpack",
        "owner": {"id": 22598785, "login": "heatwaveqc", "type": "User"},
    }
    organization = {
        "id": 1457296889,
        "full_name": "Tyr-Development/Too-Much-Magic-Modpack",
        "owner": {"id": 365746652, "login": "Tyr-Development", "type": "Organization"},
    }
    assert builder.packwiz_url(personal, commit) == (
        "https://raw.githubusercontent.com/heatwaveqc/Too-Much-Magic-Modpack/"
        + commit + "/pack.toml"
    )
    assert builder.packwiz_url(organization, commit) == (
        "https://raw.githubusercontent.com/Tyr-Development/Too-Much-Magic-Modpack/"
        + commit + "/pack.toml"
    )
    assert builder.RAW_GITHUB_CONTENTS == "https://raw.githubusercontent.com/"

    invalid = []
    for key, value in (
        ("id", 1),
        ("full_name", "attacker/Too-Much-Magic-Modpack"),
    ):
        candidate = dict(personal)
        candidate[key] = value
        invalid.append(candidate)
    for key, value in (("id", 365746652), ("login", "Tyr-Development"), ("type", "Organization")):
        candidate = {**personal, "owner": {**personal["owner"], key: value}}
        invalid.append(candidate)
    for candidate in invalid:
        try:
            builder.packwiz_url(candidate, commit)
        except RuntimeError:
            pass
        else:
            raise AssertionError("Mismatched repository identity was accepted")

    with tempfile.TemporaryDirectory(prefix="tmm-repository-context-") as temp:
        event_path = pathlib.Path(temp) / "event.json"
        event_path.write_text(json.dumps({"repository": organization}), encoding="utf-8")
        environment = {
            "GITHUB_REPOSITORY": organization["full_name"],
            "GITHUB_REPOSITORY_ID": str(organization["id"]),
            "GITHUB_REPOSITORY_OWNER": organization["owner"]["login"],
            "GITHUB_REPOSITORY_OWNER_ID": str(organization["owner"]["id"]),
        }
        assert builder.current_github_repository(str(event_path), environment) == organization
        environment["GITHUB_REPOSITORY_ID"] = "22598785"
        try:
            builder.current_github_repository(str(event_path), environment)
        except RuntimeError:
            pass
        else:
            raise AssertionError("Event/repository runner identity mismatch was accepted")
    try:
        builder.packwiz_url(personal, "not-an-immutable-sha")
    except RuntimeError:
        pass
    else:
        raise AssertionError("Mutable Packwiz source reference was accepted")


def main() -> None:
    test_verified_repository_context()
    # Do not let personal files migrate into packwiz or a normal client builder.
    index = (ROOT / "index.toml").read_text(encoding="utf-8")
    for name in ("options.txt", "tmm-qa-preferences.ps1", "IMPORT-OLD-TMM-PREFERENCES.cmd"):
        assert name not in index, "Personal QA preferences must not be packwiz indexed"
    sys.path.insert(0, str(ROOT / 'scripts'))
    from first_party_runtime import selected, release_pins, verify_packaging_inputs, verify_trader_irons_pin, validate_jar_license, expected_license, trader_asset_blobs, git_blob_sha
    def add_donor_fixture(z, directory, case="valid"):
        if directory.name != "traders-vengeance":
            return
        for path in trader_asset_blobs(directory):
            if case == "missing_donor_license" and path.endswith("/caliberarms/LICENSE.txt"):
                continue
            if case == "missing_minigun_audio" and path.endswith("/minigun_stop.ogg"):
                continue
            if case == "missing_spinup_audio" and path.endswith("/minigun_spinup.ogg"):
                continue
            data = ("fixture:" + path).encode()
            if case == "wrong_donor_audio" and path.endswith("/guns/m1911/fire_1.ogg"):
                data += b"modified"
            if case == "wrong_minigun_audio" and path.endswith("/minigun/minigun.ogg"):
                data += b"modified"
            z.writestr(path, data)
        if case == "uncleared_hud_audio":
            z.writestr("assets/traders_vengeance/sounds/hud_init.ogg", b"not allowed")

    # Keep synthetic resource expectations local to this test, exactly as
    # synthetic full-JAR release pins are local to the packaging regression.
    actual = trader_asset_blobs(ROOT / "compat/traders-vengeance")
    synthetic = {p: git_blob_sha(("fixture:" + p).encode()) for p in actual}
    with patch("first_party_runtime.trader_asset_blobs", return_value=synthetic), tempfile.TemporaryDirectory(prefix="tmm-personal-qa-") as d:
        folder = pathlib.Path(d)
        bootstrap = folder / "bootstrap.jar"
        bootstrap.write_bytes(b"PK" + b"\x00" * (98989 - 2))
        addons = []
        for directory, mod, expected_path in selected():
            jar = folder / expected_path.name
            with zipfile.ZipFile(jar, "w") as z:
                z.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n")
                z.writestr("META-INF/neoforge.mods.toml", 'license = "' + expected_license(directory) + '"\n[[mods]]\nmodId = "' + mod + '"\n')
                prefix = "META-INF/" if mod == "tmm_economy" else ""
                z.writestr(prefix + "LICENSE", (directory / "LICENSE").read_bytes())
                z.writestr(prefix + "THIRD_PARTY_NOTICES.md", (directory / "THIRD_PARTY_NOTICES.md").read_bytes())
                if mod == "tmm_economy":
                    for name in ("ASSET-CREDITS.md", "BOTANIA-ASSET-LICENSE.md"):
                        z.writestr(prefix + name, (directory / name).read_bytes())
                if mod == "tyr_library":
                    z.writestr("third_party_licenses/Epiphany.txt", (directory / "third_party_licenses/Epiphany.txt").read_bytes())
                add_donor_fixture(z, directory)
            addons.append(jar)
        # Synthetic fixtures must satisfy the same pin gate without networking
        # or changing the production manifest. Only in-process test data changes.
        fixture_pins = release_pins()
        by_name = {p.name: p for p in addons}
        for pin in fixture_pins.values():
            fixture = by_name[pin["filename"]]
            pin["sha256"] = hashlib.sha256(fixture.read_bytes()).hexdigest()
            pin["size"] = fixture.stat().st_size
        with patch("first_party_runtime.release_pins", return_value=fixture_pins):
            verify_packaging_inputs(addons)
        for pin in fixture_pins.values():
            bad = dict(pin, sha256="0" * 64)
            with patch("first_party_runtime.release_pins", return_value={
                    mod: bad if value is pin else value for mod, value in fixture_pins.items()}):
                try:
                    verify_packaging_inputs(addons)
                except ValueError as exc:
                    assert "Pinned upstream release JAR identity mismatch" in str(exc)
                else:
                    raise AssertionError("Wrong external release bytes accepted")
        # Release license regression: accept exact bundled module license files, reject
        # incorrect metadata, omitted files and mismatched notices.
        for directory, mod, expected_path in selected():
            j = folder / ("license-test-" + expected_path.name)
            cases = ("valid", "wrong_license", "missing_license", "wrong_notice")
            if directory.name == "traders-vengeance":
                cases += ("missing_donor_license", "wrong_donor_audio", "missing_minigun_audio",
                          "wrong_minigun_audio", "missing_spinup_audio", "uncleared_hud_audio")
            for case in cases:
                with zipfile.ZipFile(j, "w") as z:
                    declared = "All Rights Reserved" if case == "wrong_license" else expected_license(directory)
                    z.writestr("META-INF/neoforge.mods.toml", 'license = "' + declared + '"\n[[mods]]\nmodId = "' + mod + '"\n')
                    prefix = "META-INF/" if mod == "tmm_economy" else ""
                    if case != "missing_license":
                        z.writestr(prefix + "LICENSE", (directory / "LICENSE").read_bytes())
                    notice = b"incorrect" if case == "wrong_notice" else (directory / "THIRD_PARTY_NOTICES.md").read_bytes()
                    z.writestr(prefix + "THIRD_PARTY_NOTICES.md", notice)
                    if mod == "tmm_economy":
                        for name in ("ASSET-CREDITS.md", "BOTANIA-ASSET-LICENSE.md"):
                            z.writestr(prefix + name, (directory / name).read_bytes())
                    if mod == "tyr_library":
                        z.writestr("third_party_licenses/Epiphany.txt", (directory / "third_party_licenses/Epiphany.txt").read_bytes())
                    add_donor_fixture(z, directory, case)
                try:
                    validate_jar_license(directory, j)
                except ValueError:
                    assert case != "valid", "Valid module license rejected"
                else:
                    assert case == "valid", "Invalid license accepted: " + case
        # Regression against the loader's actual native version, not its short
        # marketing version. Test the old failure, an exact pin and a future ABI.
        trader = folder / "trader-dependency-test.jar"
        irons_pin = tomllib.loads((ROOT / "mods/irons-spells-n-spellbooks.pw.toml").read_text())
        native = irons_pin["filename"].removeprefix("irons_spellbooks-").removesuffix(".jar")
        marketing = native.removeprefix("1.21.1-")
        wrong_native = "1.21.1-3.16.3" if native != "1.21.1-3.16.3" else "1.21.1-3.16.4"
        for version, valid in ((f"[{marketing},)", False), (f"[{native}]", True), (f"[{wrong_native}]", False)):
            with zipfile.ZipFile(trader, "w") as z:
                z.writestr("META-INF/neoforge.mods.toml", '[[mods]]\nmodId = "traders_vengeance"\n'
                           '[[dependencies.traders_vengeance]]\nmodId = "irons_spellbooks"\n'
                           'type = "required"\nordering = "AFTER"\nside = "BOTH"\n'
                           f'versionRange = "{version}"\n')
            try:
                verify_trader_irons_pin(trader)
            except ValueError:
                assert not valid, "Correct pinned native range rejected"
            else:
                assert valid, "Incorrect Iron's dependency accepted"
        for invalid in (addons[:-1], addons + [addons[0]]):
            try:
                verify_packaging_inputs(invalid)
            except ValueError:
                pass
            else:
                raise AssertionError('Missing or duplicate runtime JAR accepted')
        target = ROOT / "manifest/integration-lock.json"
        existing = target.read_bytes() if target.exists() else None
        try:
            target.write_text(json.dumps({
                "schema": 1, "channel": "INTEGRATION-NOT-STABLE",
                "workstreams": [], "pending_runtime_work": [],
            }), encoding="utf-8")
            commit = "a" * 40
            # Execute the production builder in-process so the synthetic pin
            # fixture remains local to this test, never a CLI or environment bypass.
            import build_full_integration_prism
            personal_context = {
                "id": 1457296889,
                "full_name": "heatwaveqc/Too-Much-Magic-Modpack",
                "owner": {"id": 22598785, "login": "heatwaveqc", "type": "User"},
            }
            with patch("first_party_runtime.release_pins", return_value=fixture_pins):
                with patch("build_full_integration_prism.current_github_repository",
                           return_value=personal_context):
                    build_full_integration_prism.main(
                        str(bootstrap), str(folder), commit, *(str(jar) for jar in addons))
            # The builder intentionally stages a DIRECTORY at this .zip-named
            # upload path. GitHub Actions wraps its contents in one ZIP. Previous
            # tests tried opening the staging directory as a ZIP and incorrectly
            # failed on Windows after we eliminated the nested ZIP.
            archive = folder / "Too-Much-Magic-Full-Integration-Prism.zip"
            assert archive.is_dir(), "GitHub upload must receive an instance directory"
            contents = sorted(p.relative_to(archive).as_posix()
                              for p in archive.rglob("*") if p.is_file())
            assert "instance.cfg" in contents and "mmc-pack.json" in contents
            assert not any(n.lower().endswith((".zip", ".mrpack"))
                           for n in contents), "No nested modpack archive allowed"
            github_download = folder / "github-artifact-download.zip"
            with zipfile.ZipFile(github_download, "w", zipfile.ZIP_DEFLATED) as out:
                for name in contents:
                    out.write(archive / name, name)
            # Assert the precise single-ZIP import shape players receive.
            with zipfile.ZipFile(github_download) as z:
                assert sorted(z.namelist()) == contents
                assert "instance.cfg" in z.namelist()
                assert "mmc-pack.json" in z.namelist()
                expected = {
                    "minecraft/options.txt",
                    "minecraft/tmm-qa-expected-mods.json",
                    "minecraft/tmm-qa-preferences.ps1",
                    "minecraft/IMPORT-OLD-TMM-PREFERENCES.cmd",
                }
                assert expected.issubset(z.namelist()), "QA settings missing from Prism import"
                opts = z.read("minecraft/options.txt").decode()
                assert opts.replace("\r\n", "\n").startswith("version:3955\n")
                assert opts.splitlines().count("onboardAccessibility:false") == 1
                assert [l for l in opts.splitlines() if l.startswith("tutorialStep:")] == ["tutorialStep:none"]
                assert not any(l.startswith("narrator:") for l in opts.splitlines()), "Never force narrator off"
                assert "guiScale:3" in opts
                assert "soundCategory_master:0.55" in opts
                assert opts.splitlines().count('resourcePacks:["vanilla","file/Faithful 64x - Release 6.zip"]') == 1
                assert "cathobb" not in opts.lower()
                assert not any(l.startswith("key_") for l in opts.splitlines())
                cfg = z.read("instance.cfg").decode()
                assert "PreLoadCommand=powershell.exe " in cfg
                assert "PostExitCommand=powershell.exe " in cfg
                expected_launch = (f'PreLaunchCommand="$INST_JAVA" -jar packwiz-installer-bootstrap.jar '
                                   f'-s client https://raw.githubusercontent.com/heatwaveqc/Too-Much-Magic-Modpack/{commit}/pack.toml')
                assert cfg.splitlines().count(expected_launch) == 1, "Prism must use direct frozen Packwiz prelaunch"
                assert "PreLaunchCommand=powershell.exe" not in cfg
                assert "tmm-qa-install-verify.ps1" not in cfg
                assert "minecraft/tmm-qa-install-verify.ps1" not in z.namelist()
                from verify_qa_inventory import inventory, for_side
                expected_mods = json.loads(z.read("minecraft/tmm-qa-expected-mods.json"))
                assert expected_mods == {"schema": 1, "source_commit": commit, "mods": for_side(inventory(ROOT), "client", addons)}
                assert "raw.githubusercontent.com" in cfg and commit in cfg
                guide = z.read("INSTALL-AND-TEST.txt").decode()
                assert "Faithful 64x Release 6" in guide and "https://faithfulpack.net/license" in guide
                assert "scripts/audit_client_inventory.py" in guide, "Optional manual QA audit instructions missing"
                assert "Windows QA pre-launch checks" not in guide
                meta = json.loads(z.read("BUILD-MANIFEST.json"))
                assert meta["personal_settings"]["public_release"] is False
                assert meta["first_party_releases"] == fixture_pins
                assert meta["dev_only_preferences"] if "dev_only_preferences" in meta else True
                assert sum(x.endswith(".jar") for x in z.namelist()) == len(addons) + 1
                assert not any(p.startswith("minecraft/saves/") for p in z.namelist())
                assert not any(p.startswith("minecraft/config/") for p in z.namelist())
            print("PASS: direct-import single GitHub ZIP root, QA-only seeded options, local sync hooks, immutable packwiz, all selected first-party JARs and no personal data or configs")
        finally:
            if existing is None:
                target.unlink(missing_ok=True)
            else:
                target.write_bytes(existing)

if __name__ == "__main__":
    main()
