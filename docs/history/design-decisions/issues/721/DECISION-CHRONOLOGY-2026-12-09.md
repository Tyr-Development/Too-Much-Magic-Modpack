# Issue #721 decision chronology

> **HISTORICAL, NOT IMPLEMENTATION AUTHORITY.** This is a navigation aid. The exact source snapshot is preserved in [original-body-sha256-7fca13ad98d9a957c6a3547da1bda1132d5ddff40ad6d70d6de17e3a209b7894.md](original-body-sha256-7fca13ad98d9a957c6a3547da1bda1132d5ddff40ad6d70d6de17e3a209b7894.md). SHA-256 of the original UTF-8 body: `7fca13ad98d9a957c6a3547da1bda1132d5ddff40ad6d70d6de17e3a209b7894` (54,381 bytes). Captured from live [issue #721](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/721) during the 2026-12-09 America/Phoenix maintenance cycle. The active issue, latest owner decisions, current PR heads and any later verified implementation remain authoritative.

## Decisions and explicitly superseded values

| Date | Earlier/current value or direction | Later explicit decision / disposition |
| --- | --- | --- |
| 2026-11-25 | Initial Classic Monk scope used an approximate 100–120 paid-point budget; several endpoint and rank details were expressly provisional. | Owner-directed later format is 125 paid Classic ranks, 875 paid Unlimited ranks, and a separate 1-point capstone (1,001 total). The initial approximate budget is historical, not the current budget. |
| 2026-11-25 to 2026-11-30 | Early allocation tables and example ranks were planning proposals; separate options for challenges, caps, effects and gate semantics remained open. | Later owner comments explicitly lock selected endpoints and challenge rules, but preserve remaining numerical endpoints, point allocations, capstone effects and provider/engine questions as unresolved. A proposal or source checkpoint is not blanket approval of those values. |
| 2026-11-28 | Unlimited direction was accepted after the skill-screen work, with no approval of arbitrary per-rank values or capstone effects. | Keep the 125/875/1 budget and current graduation gate; follow the staged implementation order in the live issue and current Progression workstreams. Do not restore superseded numeric allocation drafts. |
| 2026-11-29 | Candidate 139-point allocation and several alternative gate/rite proposals were discussed. | Cultivation (195 ranks), Spiritual Journey (18 ranks), and the free Golden Nectar direction were explicitly locked for that candidate; other allocation proposals remained proposals unless separately approved. |
| 2026-11-30 onward | Additional rank-gating, elemental, mastery, equipment, effect and skill ideas were added in dated checkpoints. Some are source-ready, some draft-only, and some still need owner decisions or research. | Preserve each live slice's current status and owner. Do not treat a documented candidate as active runtime config or infer merge/build/gameplay acceptance from source checks. |
| 2026-12-09 (comment timestamp 2026-12-10T03:35Z) | Monk/Unlimited tree work and its separate engine/config dependencies remain in their existing workstreams. | Owner selected Wind's Spellbooks 1.0.5 research item ADD-07 from #1085; investigation must coordinate with the Monk/Progression owner. No tree changes or new innate abilities were approved by that comment. |

## Source pointers

- Live design and acceptance ledger: [TMM #721](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/721).
- Current engine, config, UI and integration dependencies are linked from #721; retain their individual exact-head/base and B/C gates.
- Shared progression source and migration evidence remain owned by the active Progression PRs and the exact pinned provider sources named in the live issue.
- This archive records historical decisions only; it neither changes approved scope nor authorizes code, integration, build, runtime QA, release or issue closure.
