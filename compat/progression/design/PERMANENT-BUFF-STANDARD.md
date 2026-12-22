# Permanent Progression buffs — owner decision 2026-11-30 (#532, #902)

The engine derives innate, toggleable and conditional powers from existing authoritative ownership, activation and eligibility. Client snapshots persist until an explicit changed/revoked state or connection, player or dimension replacement. Heartbeats repair synchronization; they are not expiration timers. Temporary effects keep native duration, HUD, particles and cleansing semantics. Ephemeral mining prediction is not a permanent buff and retains its freshness bound.

## Config-only grant

Add this effect to any ordinary Path skill in the existing JSON schema (no Java or provider dependency required):

```json
{
  "type": "permanent_buff",
  "params": {
    "effect": "minecraft:speed",
    "amplifier": 1
  }
}
```

Use the exact registered effect ID from any installed mod, e.g. a verified provider's effect ID in place of minecraft:speed. An explicit ID is pack-author opt-in; Hunter's separate brew whitelist/blacklist remains unchanged. Amplifier is zero-based (1 = Speed II), default 0, bounded 0–9. Optional per_rank increments amplifier after rank one, capped at 9; rank zero grants nothing. Existing skill activation, prerequisites, armor and other conditions apply; no duration or refresh parameter. No new TOML parser is introduced; JSON is the existing skill authoring surface. No shipping Path changes are made.

All configured effects and Hunter mutations share one strongest-per-ID resolver, native read-only query bridge, attribute reconciliation and ordinary periodic callback machinery. Existing finite/permanent overlap behavior is preserved; real potions are neither removed nor replaced. Detached query descriptors remain compatibility views, not active effects. Missing or instantaneous IDs fail closed with a warning. Eligibility must not depend recursively on the same synthetic buff; recursive queries fail closed.

Compatibility is limited to effects whose mechanics work through ordinary native attributes, effect queries and periodic callbacks. A modded effect requiring its own active-list iteration, start/stop lifecycle, client tracking or custom timers needs a verified adapter; merely naming an ID is not a promise of full provider compatibility. Do not change native provider ownership or call arbitrary effect lifecycle hooks. Type A: config/schema, source contracts, compile/tests. Type C: actual modded effect with verified ordinary semantics, toggle/conditional revocation, Hunter, Monk, virtual Elytra, Lava/Astral sight, genuine temporary potion/cleanse, lag, relog, respawn/dimension and multiplayer isolation. No full build authorized.
