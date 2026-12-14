# Continuous integration — TMM pilot

This is the operational supplement to the current Tyr continuous integration
contract. It does not change subsystem ownership, local branch protection,
mandatory live-test inclusion, or per-run owner authorization for assembly,
server boot, Prism packaging, publication or ref retirement.

## Execution environments and branch reuse

- **Connector-based ChatGPT is a supported execution environment.** Use the
  GitHub connector for repository reads, exact-SHA inspection, reviewed
  file/tree/commit writes, PRs and CI evidence. Do not assume that the chat
  container can clone/fetch/push from GitHub or has a persistent checkout.
  A local DNS/network failure is a capability limit, not evidence that the
  repository, connector or GitHub Actions is down. Do not require Codex or
  ask the owner to repair GitHub settings merely for this limitation.
- **Native Git runs in GitHub Actions** when a connector-only agent needs
  the repository's remote Git machinery. Start with #975, the read-only
  Integration queue and Integration candidate quick checks; use the supported
  `/integration-refresh` signal when appropriate. The Native integration
  helper rehearsal is a read-only manual batch rehearsal (2–5 members);
  it is not a generic remote shell or feature-branch update service.
  The separately authorized publication workflow below uses native Git
  and creates only a new reviewed integration candidate ref. Direct local
  Git is an alternative when a normal authenticated checkout is actually
  available, not a prerequisite for connector-only work.
- **Ordinary feature reconciliation stays on the existing PR branch.**
  The accountable feature writer reviews the actual changed paths and exact
  current target/head. If GitHub supplies a clean prospective merge, a
  connector-only writer may reuse its verified tree (check actual parents,
  complete scoped delta and relevant blob/mode preservation), create a
  normal merge commit with the feature head as first parent and target as
  second parent, and update only that feature ref with an expected-head
  lease, without force. Recheck the live target/head and verify the resulting
  tree, ancestry and fresh CI. If semantic conflicts exist, explicitly
  reconcile affected paths against the common ancestor and both parents;
  use native Git where available, or a bounded reviewed connector tree
  operation only when preservation of all other paths, modes, binaries and
  ancestry is provable. Fail closed on ambiguous or incomplete evidence.
  Never reconstruct a whole large tree from a truncated API diff or manually
  resolve Packwiz hashes. Return unsupported reconciliation to the responsible
  writer or scoped infrastructure repair. Do not create a substitute PR just
  because the original is stale, conflicts, or needs a current handoff.
- **Candidate verification is branchless from the contributor's perspective.**
  The ordinary prospective merge / exact candidate quick-check workflow
  needs no additional remote feature or candidate ref. A fresh handoff or
  regression retest also does not justify one.
- **Published candidate branches are an exception**, for a justified
  independent integration boundary, ordinarily a reviewed compatible batch
  of 2–5 members. The publication tool also accepts one member; that
  capability is not a reason to create a second branch for routine single-PR
  work. Use it only with established owner authorization and a documented
  need beyond ordinary PR verification. Keep original PRs and source
  ancestry, require current checks on the actual combined candidate and
  record member disposition and safe cleanup. No force rewrites, ref
  retirement, merge, full build or release authority follows from using
  remote Git.

## Developer handoff

Before coding, review the existing branch lifecycle collision report and the
latest Integration queue artifact for the target/paths. Reuse the existing PR.
Prefer small independently reviewable, additive capabilities with stable
interfaces. Synchronize the feature branch with the current target via a
normal reviewed merge; resolve your own semantic conflicts and rerun source
checks. Do not force-push shared branches or silently restore old files.

At source-ready handoff, put one block in the PR body (replace the placeholders
with actual values):

```text
<!-- tyr-integration
{"schema":1,"head":"<40 lowercase hex current feature commit>","target":"dev/progression","writer":"Monk engine workstream","depends_on":[],"acceptance":"#721","scope":"approved specific reusable engine capability"}
-->
```

Use the existing `status: ready-for-integration` label and mark the PR
non-draft only once the scoped source work and its checks are complete.
Keep actual design approval, test cases, source checks, remaining B/C QA
and implementation notes in the human-readable handoff and #431. Replace the
block whenever the head or target changes. Legacy missing blocks do not
disappear from inventory and are not automatically approved. No blanket
retagging, draft conversion, conflict resolution or merging.

## Automated inventory and candidate evidence

On main, **Integration queue** runs daily, on relevant events and on manual dispatch.
It calls the immutable Tyr workflow, with read-only token permissions. Its
summary and `integration-queue` JSON artifact contain live open PRs (including
legacy and stacked work), statuses, exact head checks, same-target changed
path collisions, and structured dependencies and prospective merge evidence
where available. Cross-target ownership and truncated data require manual
review. GitHub mergeability can be pending/stale; never treat false alone as
a confirmed conflict. Look at the actual current target and candidate parents.

**Integration candidate quick checks** runs after a successful main queue
inventory, selecting at most one exact snapshot. It verifies each new
Progression/pack baseline first, then handoff-ready same-repo PRs with
satisfied recorded prerequisites. Existing attempt artifacts avoid repeated
automatic retry of the same pair for their retention period. An integrator can
manually dispatch from main with target and PR number (0 = current baseline),
including legacy non-draft PRs requiring independent review. If GitHub has
not computed a current prospective merge, wait for recomputation rather than
guess. A new head or target invalidates earlier evidence.

The runner is isolated, same-repository only for PR code, read-only token,
no persisted Git credentials, no provider secrets or shared Gradle caches.
It checks the exact GitHub prospective merge parents/tree (or exact baseline),
metadata/quests and Gradle Progression tests or pack preflight/selected module
tests. It rechecks live base and PR head after the tests. Artifacts named
`candidate-<target>-<base>-<head>` contain attempted exact SHAs, individual
step outcomes, run ID and result, including failures. A receipt is **not**
approval. Inspect the trusted workflow, job and artifact; only current
successful evidence counts. All existing applicable required checks and
semantic review still apply; this runner is supplementary, not an assertion
that every provider-specific workflow passed. Report failures to the feature
writer or baseline maintainer; do not repeatedly retry stale or failed pairs.

A merge still requires locally delegated authority, exact current target/head,
scope approval, semantic review, dependencies/provenance and required
checks. For ordinary eligible owner-approved own-scope work, the accountable coding agent is the delegated integration writer (owner #103, 2026-12-05): document critical review, obtain current exact candidate binding, issue the bounded authenticated grant, execute the protected controller and verify readback. No separate routine sign-off. Coordinate one active target transaction; sensitive changes and cross-feature exceptions remain with the designated integrator. Owner Standards #103 authorizes the reviewed native executor on the four permanent targets, using target-specific ledgers, strict native protection and exact candidate receipts. Until an individual target's separately approved native queue transition is accepted, no GitHub merge queue is claimed for it; see the conditional transition contract below. No assembly, game boot, launcher
package or publication is performed by these workflows.

## Conditional native merge queue transition

Standards #135 / local #1019 govern the source-only preparation and subsequent
per-target cutover. The current personal-namespace protected route and
target-specific legacy config, checks, grants and revocation remain in force.
Do not replace non-main workflow blob projections with unmerged candidates.
Coordinate the main projection writer and each target writer in a quiet
transaction: verify the exact current protection and gate blobs, review the
target source and CI, agree the protected source integration and immediate
main projection reconciliation order, and keep affected legacy execution on
hold whenever a target's current blob differs from the verified projection.
No bypass, direct permanent-ref writes or claim of an active queue from source
changes. Recheck actual merged target blobs before changing main projections;
restore verified legacy consistency before ordinary work resumes. Do not
reuse personal-namespace grants after transfer.

Only after separately approved eligible organization transfer/activation,
verified effective protections/required contexts, no bypass, reviewed local
settings mirror and compatible group-capable source, and quiescence of the
affected legacy writer, may the designated integrator use the native queue
for an authorized acceptance transaction. Verify a real reviewed group and
actual main/target push CI, exact tree/ancestry and disposition before declaring
the target accepted. Preserve other targets' independent protections. Until
acceptance, use the designated integrator's protected expected-head PR route
where supported by the actual rules; hold on a real mismatch or unknown result.

On individually accepted targets, the accountable coding agent may admit its
own ordinary owner-approved non-draft scope under the trusted connector
contract already used in TMT (#42) and Standards #135. Synchronize to the
actual target, critically review exact head/scope/dependencies, record actual
CI state and structured handoff, and verify exact head/target immediately
before and after native admission. Pending ordinary PR CI is permitted only
where the accepted local queue supports it; successful required cumulative
merge-group checks remain mandatory. Native connector admission is not atomic
expected-head enforcement: on changed or uncertain head/entry, stop and
explicitly dequeue or verify closure/removal; draft conversion is not
cancellation. Verify native group and actual integration readback, including
tree/ancestry, required CI and relevant QA obligations. Main policy,
control-plane, cross-feature conflicts and other sensitive changes remain
with the designated integrator and heightened review. No legacy grant or
parallel write route on a native-queue target. No owner build, launcher,
publication, release or retirement authority follows from this adoption.

## Connector-readable status bridge

[Integration queue status #975](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/975)
is the automatically maintained, bounded administrative snapshot. Read it first
when integrating from a connector that cannot list scheduled Actions runs.
The reporter inspects the exact queue and candidate workflow histories on
main, latest and latest completed queue runs, the latest successful inventory
artifact (explicitly stale if superseded), current branch tips, and recent
candidate receipts. Receipt summaries corroborate the run/attempt, commit
tree/parents, actual required job-step outcomes and live target/head. Missing,
invalid, canceled or stale evidence is not current PASS.

It updates after workflow completion, on installation/update and on a separate
daily recovery schedule (07:35 UTC), plus manual dispatch from main.
The independent schedule covers missed or suppressed completion events.
The write-capable job checks out trusted workflow code only, reads artifacts
as bounded JSON without extraction or execution, and replaces only the
marker-guarded fixed issue body. The PR preview has read-only permissions.
No code, ref, label, build, merge or release mutations. A dashboard timestamp
older than the expected schedule is an observability warning; inspect the
reporter's own Actions runs. Never interpret dashboard text as merge authority.
Canonical work and acceptance evidence remain in #431 and linked issues.

## Packwiz lock reconciliation

Work on the isolated feature branch, not a shared integration ref. Use a
canonical-LF checkout. Bring the trusted helper from the reviewed main
revision into a temporary location outside the checkout (or use an exact
reviewed copy):

```sh
git show origin/main:scripts/reconcile_packwiz_locks.py > /tmp/tmm-relock.py
git merge --no-commit --no-ff origin/test/full-integration
# Resolve actual source/manifest/mod-pin conflicts and stage reviewed source.
python3 /tmp/tmm-relock.py --merge
python3 /tmp/tmm-relock.py --merge --apply
git add index.toml pack.toml
python3 scripts/validate.py
# Run applicable source/metadata/ownership checks, review diff, commit merge.
```

The tool performs a three-way merge of installed-file membership and
non-hash metadata using the actual merge parents/ancestor. It regenerates
hashes from exact reviewed staged bytes, refuses ambiguous merge bases,
unresolved source conflicts, untracked or linked indexed files, conflicting
semantic index/pack settings, and unsupported index formats. It never
adds all files from a directory or changes provider pins, manifests, or
source selections. Review intended additions/removals. In a non-conflicted
checkout, `--refresh` recomputes hashes from an explicitly reviewed current
index; it cannot infer intended additions/removals. Default is dry run;
`--apply` writes only the two lockfiles, does not stage them or commit. A
partially interrupted write is recoverable from Git; rerun after review.
The normal validator and Integration Preflight remain mandatory. Module and
source provenance manifests are semantic inputs, not blindly regenerated
from directory discovery.

## Throughput improvements (second pilot)

Ordinary PR workflows frequently already check out GitHub's prospective
merge, not the isolated feature head. The dashboard now collects exact
ordinary checkout proof from current run/attempt and job logs, verifies
candidate parents and tree, compares workflow blobs to the baseline, and
shows which workflows really ran the current combination. In the narrowly
reviewed Classic Monk mirror-only configuration scope, four known workflow
blobs and their exact successful jobs cover the supplemental check scope;
the selector may omit a redundant supplemental run only when this evidence
is complete and fresh. Other code, changed workflows, missing evidence,
pending/failing runs, or stale parents retain supplemental testing and
manual applicable-check review. This is not a branch-protection override,
owner approval, or a claim that any unobserved required context passed.
The baseline check remains independent.

The queue refreshes after relevant existing CI/lifecycle completions, main
PR metadata events, and an exact /integration-refresh comment by an owner,
member or collaborator on any PR. After a handoff/status-only edit, the
writer may leave that comment to request an immediate read-only refresh
without direct Actions dispatch access. The trusted no-checkout
integration-refresh-signal.yml is prepared for adoption on permanent
subsystem branches; those branches must actually carry the listener before
their metadata-only events can automatically signal the main queue. Adopt
it through reviewed infrastructure PRs without needlessly invalidating
current code candidates. Existing CI completion and twice-hourly schedule
are fallback for all targets, including missed chained workflow events.
The queue allows an active inventory to finish rather than continuously
canceling it during bursts. No write-capable PR code is executed.

### Native reconciliation and reviewed batch candidates

When a normal authenticated local Git checkout is available, fetch the exact remote heads and inspect
scope, dependency order, applicable source checks and existing PR ownership.
Use the trusted helper from main, not an unreviewed feature copy.
Example (replace SHA placeholders with actual full verified SHAs):

    python3 scripts/prepare_integration_candidate.py reconcile --target dev/progression --base BASE_SHA --branch feature/existing --member 942:HEAD_SHA
    python3 scripts/prepare_integration_candidate.py batch --target dev/progression --base BASE_SHA --branch integration/candidate/monk-repairs --member 942:HEAD_SHA_1 --member 963:HEAD_SHA_2

Default preview writes no refs or working files (Git may create unreachable
local objects). The report gives every original head, ordered parents,
each merge tree, final candidate SHA and changed paths. Native Git
merge-tree preserves file modes, binaries and renames; a conflict fails
closed and returns to a feature writer or the Packwiz lock helper.
The explicit --write-local option updates only an isolated, non-checked-out
local feature branch with an exact expected-head lease, or creates a new
integration/candidate branch only if absent. No remote push, shared ref
write, automatic merge, branch deletion or game build.

For a batch, select two to five independently reviewed compatible PRs, record
canonical issue/PR provenance and exact heads, and review the combined
delta, especially overlapping files and semantic dependencies. Preserve
every member as an ancestor; do not squash or force rewrite them. Recheck
live target and all member heads before pushing a reviewed integration
candidate and opening one explicit batch PR to the target. Require all
applicable ordinary and supplemental combined CI on its actual prospective
tree; if any member/head/base changes, rebuild or reject. Failure isolates
members by splitting the batch, not by waiving checks. Merge only through
the designated integration writer and normal protected PR operation with
expected head; verify the actual merged tree and member ancestry. Confirm
constituent PR disposition and preserve original QA obligations and donor
reachability in #431. No automatic close, promotion or ref retirement.
The helper prepares the batch, it does not certify or integrate it.

### Remote candidate publication

Only the owner/designated integrator acting with owner authorization submits an
exact command to dashboard issue #975:

    /integration-publish dev/progression BASE_SHA 972:HEAD_SHA

Include one to five distinct reviewed member PR/head pairs in dependency order.
The trusted main workflow accepts only an owner-authored command on that fixed
issue. It rechecks each live non-draft same-repo ready-labelled handoff and its
merged dependencies, uses native Git against full repository history without
checking out or executing feature code, and checks target/member leases before
and after a create-only push. It refuses changes to workflow files (separate
reviewed route required). The deterministic candidate branch name includes a
digest of the target/base/member list. It never updates existing remote refs,
deletes refs, merges, creates PRs, changes labels, or runs a build. The
publication receipt records candidate/tree/parents and freshness. If a
candidate becomes stale, do not open or merge it.

The designated integrator reviews the actual published diff and creates the
normal candidate PR through the connector or GitHub UI; GitHub-token pushes
are not assumed to trigger ordinary PR checks. Verify all current candidate
checks, live member/base leases, and actual merged ancestry. No automatic
merge or new release authority. Repeated identical requests are create-only
and fail safely; inspect the existing candidate instead.

Queue event bursts are coalesced at the inventory job, and supplemental
selection requires a real upstream inventory artifact. Periodic reconciliation
remains the fallback. Do not treat a skipped workflow as a successful
inventory or candidate receipt.

### Native Packwiz candidate reconciliation

Candidates targeting test/full-integration now reconcile both generated
locks in Git objects at each merge step, even if Git reports a clean text
merge. The shared Packwiz membership and pack-intent rules still apply.
Only ordinary content conflicts confined to index.toml and pack.toml may
be handled automatically. Other source/rename/delete/mode conflicts,
ambiguous ancestry, competing non-hash settings, invalid parent hashes
or missing/nonregular indexed files stop publication. The native adapter
verifies parent index chains and every indexed blob, combines reviewed
membership and metadata, recalculates hashes from actual merged Git bytes,
and verifies the final tree. No member checkout, source execution,
filter invocation, dependency download, or arbitrary file discovery.
Only the two lock blobs are replaced in an isolated temporary index.
The publication receipt includes per-member relock evidence (ancestor,
conflict paths, membership deltas, index digest, changed locks). Review
this evidence and the exact candidate diff; ordinary candidate CI and
preflight remain mandatory. Workflow-file publication restrictions and
all owner, dependency, lease and merge gates are unchanged. The
PR-only rehearsal uses a disposable native Git/Packwiz fixture and synthetic
metadata, applying the same verifier as production without any remote reads or
push. Fixture evidence is not eligibility for actual publication.

## Pilot operation

Adopt new handoffs incrementally on new/actively reviewed PRs; keep the
legacy queue visible. Review the automated report instead of repeatedly
enumerating PRs by connector. Review same-target hot-file overlaps and
coordinate named writers before coding. Incrementally modularize shared
Progression registration/schema/runtime extension points under the one
engine, with scoped regression tests; do not batch a speculative refactor
into this infrastructure PR. Track time-ready, actionable queue count,
stale handoffs, failed candidate checks and lock-related conflicts in #431.
Nightly Integration remains the recovery/lifecycle owner, not an additional
uncoordinated shared-branch writer.

### API recovery and observation budget

When independent read-only API checks fail with HTTP 403, hold affected merges; do not assume missing permissions or rate exhaustion without response evidence. Use the read-only Integration API health workflow to inspect core rate headers and affected endpoints, then retry only the failed quick jobs after recovery. Never replay a write or an unauthorized build. Dashboard refreshes follow completed successful/failed queue inventories, manual requests and twice-hourly reconciliation; skipped/cancelled queue runs and selection-only candidate completions no longer trigger a full dashboard scan. Candidate receipts remain visible at the next dashboard refresh; the queue and candidate verification gates are unchanged.

## Integration source lifecycle and required quick merge checks (2026-11-16)

- **One active target transaction:** feature agents work on PR branches and record exact source paths, dependencies, and acceptance tests; ordinary eligible own-scope work proceeds through the locally delegated coding agent's protected controller integration. Shared `test/full-integration` manifests, quest/config ownership and packwiz hashes must be reconciled by the integration writer against the latest HEAD; never blindly replay older directories.
- **Freeze all external donors to full immutable commit SHAs.** When source is merged into integration, convert its stream to baseline-owned and record original branch, PR and merge commit *before* GitHub auto-deletes the temporary feature branch. Merged does not mean a moving feature branch remains a valid dependency.
- **Never use `[skip ci]` on integration-impacting work.** Repository CI, Module CI, and Integration Preflight are always allowed and should be required at merge; they must remain separate from full NeoForge boot or Prism package generation. Resolve checkout dirtiness, line endings, stale source references and path collisions before merging.
- **No automatic source assembly either.** On push/PR run read-only source preflight and scoped compilation/unit tests. Run `Integration Assembly` only with explicit owner authorization (`assemble_only=true` or `full_smoke=true`). A new draft feature branch is only an advisory in routine preflight; every feature reported ready for live testing still requires an inclusion attempt in the next comprehensive QA.
- Use the [canonical eight QA levels](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/blob/test/full-integration/docs/qa/TEST-LEVELS-AND-TERMINOLOGY.md): **Repository CI, Module CI, Integration Preflight, Integration Assembly, Server Boot Smoke, Prism QA Package, Client Launch Smoke, Gameplay Acceptance**. Quick CI is only the first three. Never conflate a generated Prism ZIP with a launched or gameplay-tested client.
- Repository branch protection must require lightweight `Verify bootstrap / metadata` on integration PRs without requiring a full smoke. See [admin checklist](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/blob/test/full-integration/docs/qa/BRANCH-PROTECTION-SETUP.md). Text and CODEOWNERS alone do not create branch protection.

## Exact pack source ownership (migrated from integration AGENTS, 2026-11-16)

Feature writers may propose source selections but may not silently replace shared runtime, quests, configs, `manifest/integration-sources.json`, `manifest/mods.json`, `index.toml` or `pack.toml`. Re-fetch HEAD and review concurrent edits before every shared write. External donor streams carry full 40-hex `source_commit`; when incorporated, set `integrated_into_baseline: true`, use baseline branch `test/full-integration`, and retain `merged_from`, `merged_pr`, `merged_commit`. Verify references before source-branch cleanup. For a donor differing from a tracked baseline file require explicit `approved_overrides` path/pattern and explanation or fail before assembly writes. Never replay stale source directories.

Run read-only Integration Preflight (`python scripts/validate_integration_sources.py`) on a clean canonical-LF checkout; inspect references, duplicate owners, overwrite warnings and indexed hashes. No self-merge of advancing integration refs. `scripts/assemble_integration.py` requires explicit assembly authorization and strict preflight first. Unknown WIP is advisory in routine preflight; follow [mandatory inclusion policy](QA-POLICY.md) for ready work. Actual GitHub protection settings, not text alone, enforce required checks.

### Candidate receipt disposition (#998)

The dashboard distinguishes a skipped selection guard, selection completed without a candidate, missing upstream inventory, unsuccessful selection, attempted quick-check failure, successful quick job with a missing receipt, invalid/inaccessible receipt and verified current/stale receipts. Classification of an absent artifact uses exact run/attempt job metadata; unknown or incomplete evidence never implies PASS. The ready handoff entries show a fixed next action from validated reason codes. These are work-routing hints, not authority. An attempted success with unavailable receipt needs artifact/upload diagnosis, not broad log enumeration. Canonical main policy governs all targets; legacy pointer checks are not a separate acceptance requirement. A baseline receipt cannot satisfy required PR-specific checks. The next scheduled report covers missed candidate completion events without reintroducing event fan-out.

### Existing feature PR native repair (#1019)

The default-branch `.github/workflows/feature-reconciliation.yml` calls the reviewed immutable Tyr Standards revision `60caafbc7fdedb3538ae3d78a7e4edf813e8958e` (Standards #42/#43/#120). Only the repository owner identity `heatwaveqc` on an existing same-repository `feature/*`, `fix/*`, or the exact locally approved `experiment/provider-refresh-20261204` PR to `test/full-integration` is configured; this is a delegated mechanical repair route, not general branch-write authority. The accountable writer must coordinate with the designated pack integrator. On the PR comment:

    /feature-reconcile preview refresh HEAD_SHA BASE_SHA
    /feature-reconcile preview reconcile HEAD_SHA BASE_SHA

Use the live target ref SHA, not stale PR base.sha metadata. Refresh repairs stale hashes without changing indexed membership; reconcile requires valid parent locks and rejects non-lock conflicts. Review exact artifact tree, parents, paths, Packwiz receipt and diff before a separate exact-tree apply command:

    /feature-reconcile apply refresh HEAD_SHA BASE_SHA REVIEWED_TREE_SHA
    /feature-reconcile apply reconcile HEAD_SHA BASE_SHA REVIEWED_TREE_SHA

Preview has read-only permissions; apply has contents write but only permits an ancestry-verified, exact-old-head leased update of the existing feature ref. Verify ref readback, current base and fresh ordinary/combined quick CI (bot pushes may not trigger CI); do not retry uncertain writes. No PR status promotion, shared merge, ref creation/deletion, source execution, assembly, boot, packaging or release. Keep semantic conflicts with the accountable writer. First live pilot: #890 read-only refresh preview, separately reviewed apply coordinated with Economy, then normal reconciliation and CI. Existing integration/* refs and other experimental refs are not eligible. The owner-approved exact exception serves #1036 only, identically configured in preview/apply; remove it through normal review once the branch workstream is complete. No new target, credential, workflow permission or automatic application. Standards source CI 47605122750 and required validation 47605122804 passed; live native preview/apply and readback remain mandatory.

### Exact candidate quick CI recovery (#1019, Standards #45)

Reviewed selector delta from Standards `a9bc0c3964e2560493c2d8fdd066dc743d418057` is retained in the local selector with the existing TMM target and Monk coverage policy (not a wholesale policy migration). The default-branch candidate workflow accepts an exact owner PR comment:

    /integration-check HEAD_SHA BASE_SHA

Use full live head and target SHA; an open non-draft same-repo PR and actual ordered prospective parents are mandatory. Only the configured heatwaveqc owner comment from the trusted main workflow is allowed; selector independently checks actor/sender/event/default branch and exact leases. Explicit requests bypass automatic dedup only; all existing quick checkout, module/preflight, freshness, receipts, ordinary required-check and merge gates remain. No write, build authorization or new permissions. Automatic skips now log bounded attempt artifact/run IDs (not PASS), inventory blockers, moved snapshots and approved ordinary coverage. Review an unsuccessful attempt before deliberately retrying; no blind loop. Use #1029 for first valid live quick check; denied event/lease cases are tested offline. No full assembly, boot or packaging.

## Production executor (#103)

Default-branch `native-clean-main.yml`, `native-clean-integration.yml`, `native-clean-progression.yml` and `native-clean-art.yml` are thin immutable shared callers. Their matching suffixed config/policy files bind literal target, local ledger and separate concurrency. No per-file allowlist or static per-issue QA map; central production risk and QA rules cover ordinary new and existing paths. Sensitive control changes need heightened integrator/admin review. The shared installation contract defines authenticated `tyr-integration-control:v1`, refresh/execute/revoke commands; agents generate bindings from actual verified state, not owner-transcribed hashes. Source-ready/green alone is never authority. Existing #975 inventory/publisher/candidate and #431 acceptance remain; these callers do not assemble or boot anything. Occasional stale PRs are reconciled by the coder/integrator with current candidate CI and refreshed grants.
