# Questbook handoff for #820

## December 22 follow-up · two encounter chapters

The book now has **1,126 entries, 1,125 authored** across 60 chapters. [Cataclysm](mod-capabilities/mods/cataclysm.md) has 38 quests and [Deeper and Darker](mod-capabilities/mods/deeper-and-darker.md) has 30. They replace two overviews in place. Gateways to Eternity is the remaining overview. No decision to move or remove its saved IDs is part of this change.

The eight Cataclysm hunts work independently. The native crafting-table root is orientation only. The Otherside route distinguishes a first portal from an existing crossing. Together these chapters use 31 native advancement tasks, 12 non-consuming inventory checks and 25 manual lessons. No automatic task requires a checkmark or another claim. The two original paper and XP claims retain their ordered IDs. All 66 new quests award personal XP and ordinary supplies. The three ProjectE and Occultism offering groups discussed here remain gameplay costs. See the [live checks](qa/LIVE-TEST-INCLUSION-REGISTER.md).

## Earlier checkpoint

At [#1151](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/pull/1151), the book grows from 691 to 1,060 entries. There are 1,057 authored quests and three single-page placeholders. This is an authoring checkpoint. Player acceptance remains open under #431 and #274.

## Coverage

The existing [Atlas](mod-capabilities/mods/) and the pack recipes on the integration branch supply the instructions. The chapter manifest places Storage & Logistics with Progression, companion and expedition maps with Exploration & Combat, and Aura Cascade and Corail Tombstone with Magic. The five current UI groups remain in use. No provider, gate, release or Studio migration is part of this pass.

| Part of the book | Walkthroughs and entry counts |
| --- | --- |
| Shared progression | Road to the Endgame 43, Storage & Logistics 19 |
| Endgame | Draconic Evolution 22, ProjectE 27, Replication 16 |
| Magic | Aura Cascade 18, Corail Tombstone 17 |
| Equipment and the courts | Artifacts 13, Enigmatic Legacy+ 17, Apotheosis 16, Feywild 14 |
| Companions | But I Want to Be a Horse Girl 18, Disney Princess 16, Friends Like These 13 |
| Overworld exploration | Alex’s Caves 16, Aquamirae 14 |
| Other worlds | The End 15, The Aether 14, The Twilight Forest 17, The Bumblezone 16, The Aurorian 13, Eternal Starlight 17, Dive Into the Abyss 16, Voidscape 15 |

Of the 24 maps above, 16 are new chapters. Five former overviews and two short chapters now have walkthroughs. Road combines three chapters under the existing Endgame Roadmap identity per [the December 22 decision](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/820#issuecomment-7959101905). Skills & Factions and A Sufficiently Advanced Magic also have authored introductions now. The former directs players to Tyr Progression. The latter shares the reactor route with Draconic Evolution. No enrollment or equipment rules change.

## Evidence and limits

- The [quest manifest](../manifest/quest_chapters.json), [Magic counts](../manifest/magic_walkthroughs.json), [authored actions and gifts](../manifest/quest_content.json) and [ID bindings](../manifest/quest_content_resolved.json) describe the live files. Rebuild the locale and layouts with `python3 scripts/rebuild_quest_ui.py` after changing source and chapter SNBT together. Keep the separate #1142 provider work on its own PR and regenerate shared projections from the merged base.
- Read [Draconic Evolution](mod-capabilities/mods/draconic-evolution.md), [ProjectE](mod-capabilities/mods/projecte.md) and [Replication](mod-capabilities/mods/replication.md) alongside the current recipes. The Stone lesson uses the Marid ritual and twelve groups of alternatives. Red Power Flowers require Chaos. A manual lesson neither settles a kill nor creates a trophy. The generator and energy bank are separate from a working reactor.
- See [Arcane Archives](mod-capabilities/mods/arcane-archives-reborn.md), [SWEM](mod-capabilities/mods/swem.md), [the equestrian addons](mod-capabilities/mods/equestrian-addons.md) and the related Atlas dossiers. The branches teach representative setups and alternatives. They confer no Newbie exception or permission. The companion maps reuse the Friendship art and other maps reuse the Magic background. Check text, icons and links in the client.
- The [Abyss](mod-capabilities/mods/dive-into-the-abyss.md) page covers preparation, an established crossing and travel after obtaining local materials. A safe, independent first crossing still needs confirmation. Keep the two Warden drops and the [Voidscape](mod-capabilities/mods/voidscape.md) bedrock route distinct. Do not require a void fall, intentional death or shared portal replacement.
- At #1151 Cataclysm, Deeper and Darker and Gateways to Eternity retained overview tasks. The follow-up above supersedes the first two. Proposed chapters outside the current inventory remain separate scope. The historical [player results](USER-TEST-LEDGER-2026-11-14.md) do not establish detection or tooltip acceptance for this book.

## Migration and checks

Against `64f1f2b012e758fd04efc6e57b308f4477b9217a`, all 691 quest blocks retain their ordered quest, task and reward IDs. The 676 previously authored criteria match. The two former chapter container IDs `544D202000100000` and `544D202000200000` retire. Their quests remain. The 16 commodity contracts have unchanged payloads apart from position. Existing claims should stay spent. Verify this on a copy of a save before sign-off.

The 24 maps contain 257 manual lessons and 165 item tasks, including 16 deliberate sales. Checkmarks are self-reports. Ordinary item checks leave the item in inventory. All new fixed supplies are personal, with no added commands. The offline item audit used the repository’s 2026-11-29 registry snapshot. Confirm loaded IDs, recipes and advancement effects on the candidate.

Run from the repository root.

```sh
python3 scripts/validate_quests.py
python3 scripts/validate_newbie_integration.py
python3 scripts/verify_quick_repairs.py
python3 scripts/feature_checklist.py render --check
python3 -m unittest discover -s tests -p 'test_quest_walkthroughs.py'
python3 -m unittest discover -s tests -p 'test_*_a.py'
```

See [next live-test inclusion](qa/LIVE-TEST-INCLUSION-REGISTER.md) for client acceptance. Revert this PR as a unit and regenerate the two Packwiz locks over any later changes if a rollback is needed. Back up the world and quest progress first.
