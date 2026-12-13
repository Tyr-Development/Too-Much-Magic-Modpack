# Classic Monk presentation reassignment — #721 / #806

Owner-approved Nov 28, 2026. Config-only change; depends on shared UI #859 (base a08882a5b85711a79f62e3f3f4a203f2e92917d3). The live and staged Monk JSON copies are identical. No Java in this PR.

| Discipline | Paid skills | Paid ranks | Authored automatic rewards |
|---|---:|---:|---:|
| Martial Arts | 6 | 18 | 3 |
| Tempering the Body | 8 | 45 | 2 |
| Lightness Arts | 7 | 25 | 6 |
| Earthly Arts | 2 | 12 | 8 |
| Magical Cultivation | 5 | 25 | 1 |
| Spiritual Journey | 0 | 0 | 7 |
| Total | 28 | 125 | 27 |

All 55 authored skills explicitly use phase classic; generated native material rewards inherit the Classic default and Earthly Arts lane. Generated harvest rules remain unchanged: Classic stops at Diamond. Unlimited phase is gated by the existing mastery receipt; future advanced nodes require server purchase gates separately and explicit phase unlimited. No speculative capstone node.

Left rail: Spiritual Journey (First Light and ten ordered Journey trials), Otherworldly Discoveries (Demon's Dream Fruit and Nether entry).
Right rail: Harvesting Trials (underwater cultivation, Wooden Hands and generated material trials), Tool Forms (Silk Touch, shears, shovel, hoe, axe).
First Light text follows the actual timed enrollment, including sunrise OR sunset. Its existing permanent receipt and zero reward are unchanged; normal enrolled Monk will already have it. Existing activation controls stay on the central canvas as specified in #859. The existing graduation banner reflects the unchanged 53-condition mastery gate.

The lane order is presentation-only, not runtime iteration order. Original skill, milestone, effect and requirement arrays are preserved in exact order, along with IDs, activation, XP, cost, values, completion aliases and gates. Dodge moves from Movement to Tempering the Body; Iesnium Palm is Earthly Arts even though its Nether discovery challenge remains left. No skill ownership migration or reset.

A: compared JSON structurally after removing ONLY presentation fields touched by this patch; all remaining fields and array order equal the immutable base. 55 IDs, 28 paid skills, 125 paid ranks, 27 authored auto rewards; generated trials remain separate. Live/draft equal. The identical transformation was also applied in-memory to current magic branch #836 at d5481ec6d54504cf014b6ca8c1c3a557570bf48a; both magic copies remain equal and retain all magic effect values. No edits on that active branch. Reconcile presentation fields by ID, never restore a stale whole file. Merge order: #859 then retarget this PR to dev/progression; coordinate #836 and preserve its exact updated mechanics if it merges first or later. No full build.
C: on authorized combined candidate, confirm left/right rails, First Light complete, generated tiers to Diamond, central discipline order, toggles and Classic/Unlimited navigation for an existing Monk and new Monk, unchanged rank balances and graduation. Check actual width/layout at multiple GUI scales. No gameplay acceptance yet.

Migration donor reconciliation: replayed only lane/phase, HUD/title/menu-side and lane-order metadata by stable row ID on the current engine baseline. Companion tool/harvest selectors and every nonpresentation field preserved; live/draft copies byte-identical. Combined module CI pending.
