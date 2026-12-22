# Newbie boundary repair (#928, #813; BUG-006/007)

Owner approved 2026-11-30. Minecraft 1.21.1 NeoForge 21.1.265 / Java 21. Separate bug-only review boundary, no native physiology or housing changes. One authoritative stage predicate (NewbieMode.isNewbie). No new persistent stage or XP ledger. Normal Core enrollment still occurs in reconcileBaselines after personal graduation.

## Config
Generated world serverconfig/tyr_progression-newbie-server.toml:
```toml
allowed_dimensions = [
    "minecraft:overworld",
    "aether:the_aether",
    "the_bumblezone:the_bumblezone",
    "twilightforest:twilight_forest",
    "theaurorian:the_aurorian",
    "eternal_starlight:starlight",
    "unicornacademy:unicorn_island"
]
```
Exact IDs only. Deny all unlisted destinations, including future mods, unless explicitly added. Overworld remains the mandatory safe return destination. Owner decision 2026-11-30 supersedes the earlier #236 three-realm policy and unifies Newbie access and Weeping Angels destination eligibility (#387): all seven IDs above. #389/#527 registry evidence and #742 verify the IDs. The native Angel config is a negative list; #392 owner must remove Unicorn Island from banned_dimensions and confirmed exclusions, add it to the audit allowlist, and update 19-realm census assertions to 7 permitted / 12 excluded; compare the exact runtime census again for every candidate. Preserve native teleport, no custom patch. The integration writer must verify both policies match before promotion; future policy edits must update both representations together. Native school/physiology/MXP restrictions remain; no additional dimension-specific resource gates authorized. No privileged/game-mode implicit bypass; operator stage command remains available. Same-dimension movement and departure to an allowed dimension stay legal, even for a character already in a blocked dimension. No forced relocation of saved players on login, no rollback or cure of existing specialist/form data.

NeoForge cancellable EntityTravelToDimensionEvent covers changeDimension; both vanilla ServerPlayer teleportTo overloads guarded before movement as defense for direct command/mod paths. PlayerRespawnPositionEvent substitutes vanilla Overworld spawn for blocked destinations; preserves existing spawn-copy policy. NeoForge respawn event occurs after native respawn-anchor selection, so it does not promise an unused charge for a legacy forbidden anchor. Modded code directly bypassing all native entrypoints is not proven covered; identify such providers in gameplay tests rather than invent broad unsafe relocation.

Manual/automatic/potion/food/timed enrollment all require NewbieMode.mayInitiate first. Timers clear while ineligible and at trusted stage changes; no pending rite carries across graduation or admin reset. Native consumption and existing final ProgressionApi.join authority remain unchanged; no automatic removal of already joined characters. Future enrollment adapters must use the same stage gate. Native physiology is separate #468.

## Acceptance
A: compile/schema, dimension policy and stage/timer regression tests, source readback. C: fresh Newbie Nether portal and End portal, command/direct teleport and modded travel, same-dimension commands, each approved destination, unknown/unlisted dimensions denied, allowed custom destination, blocked respawn from prior stage, ordinary mob travel; graduated control, two players, relog/clone, admin stage transition, no denied destination advancement/MXP, genuine food/potion remains functional. Partial/full sunrise and sunset before graduation, graduate in same window and require full fresh 200 ticks; first complete legitimate rite and one receipt; Core and Normie correct, no unexpected MXP loss. Verify actual mixin application on authorized candidate. No full build or gameplay claim.
