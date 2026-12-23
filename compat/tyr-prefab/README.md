# Tyr Prefab — pinned external release

See [first-party runtime](../../manifest/first-party-runtime.json) for the active Tyr Prefab release and digest. The original migration used [v0.1.0-dev](https://github.com/heatwaveqc/Tyr-Prefab/releases/tag/v0.1.0-dev), source [691767f7a407fd32ca72c986c017e4a5d42d9959](https://github.com/heatwaveqc/Tyr-Prefab/tree/691767f7a407fd32ca72c986c017e4a5d42d9959), native ID tyr_prefab, MIT. Public verification run [47027756101](https://github.com/heatwaveqc/Tyr-Prefab/actions/runs/47027756101), SHA-256 dca47c3f59cbfbd54d9d5c35b8dd0e7e3a5c25d9c23441bbafe9ff068feaad7e, 35972 bytes. No local build or fallback. Original TMM source at [51c8326a](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/tree/51c8326af08c74f19bee6376f899a6182cd40c28/compat/tyr-prefab); 23/24 files exactly matched released source, only README differed. Preserve consumer metadata and notices.

TMM owns the indexed catalog and configuration in `config/tyr_prefab`, authored donors in `research/prefab-donors` and conversion tools here. The [equipment matrix](../../research/prefab-donors/STARTER-EQUIPMENT.md) describes the stock and placement checks. The legacy preview set is separate from native-only entries. To rebuild the native candidate, run these commands from this directory with Node.js and Python available.

```sh
python -m pip install nbtlib==2.0.4
python -m unittest discover -s tools -p 'test_convert_structure.py'
python tools/convert_tmm_catalog.py /new/output
```

Review the candidate before indexing. Conversion does not launch Minecraft. Native Prefab 1.0.9 is unchanged. Test catalog placement (#804/#852) and the personal Progression reward (#867) separately.
