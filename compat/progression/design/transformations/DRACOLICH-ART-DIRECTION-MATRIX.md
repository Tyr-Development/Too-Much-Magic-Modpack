# Dracolich species, body, and age art direction

**Status: user-approved design target, 2026-11-29.** This records the approved visual direction for the 15 Dragon Survival species/body combinations. It is not a claim that the additional runtime models or textures have been implemented.

## Scope and structure

The target matrix is the three Dragon Survival species—Cave, Sea, Forest—across its five native bodies—Center, East, North, South, West. Preserve Dragon Survival's shared 272-bone rig, native body animations, growth, body scale, armor, and native skin settings. Prefer one compatible skeletal attachment per species that works with all five native body animations, rather than inventing separate skeletons. Body-specific differences should follow the native body and animation data.

The current implementation is an experimental Cave/Center visual pilot. The other fourteen combinations and growth-stage visuals still need implementation and client acceptance.

## Shared age progression

Use the Forest concept progression as the aging pattern across all three species:

- **Early growth:** cleaner, newer-looking material with only light species-specific surface detail.
- **Mature growth:** moderate wear; the species-specific patina, cracks, moss, or coral becomes clearer.
- **Late growth:** visibly older, more weathered material with stronger species-specific surface coverage.

Resolve these tiers from Dragon Survival's actual ordered growth stages so custom stage data remains supported. If Dragon Survival exposes only an intermediate progress value, map it consistently within the species' native growth range. Age changes appearance only; it must not change the rig, growth stage, size, stats, or abilities.

## Species directions

| Species | Base material and signature | Aging progression |
| --- | --- | --- |
| Cave | Charcoal/obsidian bone, restrained orange fissures, and a bright but contained inner-fire core. The selected direction is the middle concept: stronger readable cracks while most of the skeleton remains dark. | Fresh dark volcanic bone with sparse hairline fissures; mature bone with clearer ember cracks; late growth with more weathered ash/obsidian and denser fissures. |
| Sea | Pale salt-worn bone, sea-glass turquoise patina, coral encrustation at selected joints, and contained cyan light in the eyes/core. Add a few thin seagrass strands hanging from ribs, belly, and tail. The selected direction is the right-hand concept. | Fresh pale bone with minimal patina/coral; mature turquoise weathering and coral at joints; late growth with stronger salt/patina wear, richer coral, and the same sparse seagrass treatment. |
| Forest | Pale bone with sage moss/lichen and a contained emerald core. The selected direction is the right-hand concept. | Follow the approved Forest progression: cleaner pale bone at early ages, moderate moss/lichen at maturity, heavier moss and lichen coverage at late growth. |

## Texture and geometry constraints

Use diffuse and emissive atlas variants to carry as much of the species and age treatment as possible. Preserve open rib gaps and recognizable skeletal surfaces. Do not replace the native dragon mesh, animations, hitboxes, armor UVs, or movement. Sea seagrass is the approved small geometry exception; keep strands sparse and attached to native bones so they follow animation. Any use of additional geometry needs to preserve the corrected GeckoLib rotation convention and native rest posing documented in the Dracolich asset guide.

Generated concept images are art-direction references only. They are not exact UV atlases or distributable models.

## Implementation and acceptance

- Produce Cave, Sea, and Forest skins with early, mature, and late texture sets.
- Apply each species skin across Center/East/North/South/West using the five native body animations.
- Select age texture from the native growth stage/progress without persisting an extra TMM age state.
- Keep the server-authoritative Dracolich eligibility rule and per-player rendering behavior.
- Verify all 15 species/body combinations at early, mature, and late growth. Include armor, glow, wing/fold, swimming, flight, multiplayer tracking, resource reload, and cure/restoration checks.
- The existing Cave/Center pilot's growth stages are not yet client-accepted. Treat the overall matrix as incomplete until age selection and each native body have been checked in a disposable client.
