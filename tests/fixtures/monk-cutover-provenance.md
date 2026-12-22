# Frozen Monk regression fixtures

Development-only, not Packwiz indexed or installed. Copied unchanged from TMM commit `05fc5785ac3763e26eb196ae81c2eafefac8db97`:

- `legacy-monk-before-classic-v1.json`: `compat/progression/src/test/resources/legacy-monk-before-classic-v1.json` — original pre-Classic migration fixture, retained for historical test coverage after donor retirement.
- `classic-monk-cutover-reference.json`: `compat/progression/src/main/resources/data/tyr_progression/tyr_progression/paths/monk.json` — synthetic archive test input only; never a substitute for actual selected release content. Actual release checks read its own Monk JSON.

The final Progression source review must cover live draft/runtime consistency, strict JAWR component markers, native registration, and no direct blood-to-MXP path. The TMM archive check is structural and content validation, not proof of behavior. Native gameplay QA remains mandatory.
