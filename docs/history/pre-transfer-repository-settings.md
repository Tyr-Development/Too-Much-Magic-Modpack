# Repository settings

Live owner-local readback 2026-12-05T20:57:28Z under Standards #103. [Evidence](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294). Existing integration protection remains unchanged; three additional permanent target rulesets now require PRs, strict app-bound quick contexts and prevent force/deletion, with no bypass. Token defaults remain read-only with no Actions PR approval. CurseForge presence is metadata only; current authentication has not been retested. No secret values.

<!-- tyr-settings:begin -->
```json
{
  "repository": "heatwaveqc/Too-Much-Magic-Modpack",
  "schema": 1,
  "settings": {
    "actions.secret.CURSEFORGE_API_KEY": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294",
      "kind": "secret-presence",
      "value": true,
      "verified_at": "2026-12-05T20:57:28Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex #103 production deployment"
    },
    "actions.setting.allowed_actions": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294",
      "kind": "nonsecret",
      "value": "all",
      "verified_at": "2026-12-05T20:57:28Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex #103 production deployment"
    },
    "actions.setting.can_approve_pull_request_reviews": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294",
      "kind": "nonsecret",
      "value": false,
      "verified_at": "2026-12-05T20:57:28Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex #103 production deployment"
    },
    "actions.setting.default_workflow_permissions": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294",
      "kind": "nonsecret",
      "value": "read",
      "verified_at": "2026-12-05T20:57:28Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex #103 production deployment"
    },
    "actions.setting.enabled": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294",
      "kind": "nonsecret",
      "value": true,
      "verified_at": "2026-12-05T20:57:28Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex #103 production deployment"
    },
    "actions.variable.TYR_NATIVE_INTEGRATION_ENABLED": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294",
      "kind": "nonsecret",
      "value": "true",
      "verified_at": "2026-12-05T20:57:28Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex #103 production deployment"
    },
    "repository.allow_auto_merge": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294",
      "kind": "nonsecret",
      "value": false,
      "verified_at": "2026-12-05T20:57:28Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex #103 production deployment"
    },
    "repository.allow_merge_commit": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294",
      "kind": "nonsecret",
      "value": true,
      "verified_at": "2026-12-05T20:57:28Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex #103 production deployment"
    },
    "repository.delete_branch_on_merge": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/1019#issuecomment-7445247294",
      "kind": "nonsecret",
      "value": true,
      "verified_at": "2026-12-05T20:57:28Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex #103 production deployment"
    }
  }
}
```
<!-- tyr-settings:end -->

## Permanent target baselines

### main

Ruleset 28832841, no bypass, strict required checks. Exact rules:

```json
[
  {
    "type": "deletion"
  },
  {
    "type": "non_fast_forward"
  },
  {
    "parameters": {
      "allowed_merge_methods": [
        "merge",
        "squash",
        "rebase"
      ],
      "dismiss_stale_reviews_on_push": false,
      "require_code_owner_review": false,
      "require_extra_approval_for_unattributed_changes": true,
      "require_last_push_approval": false,
      "required_approving_review_count": 0,
      "required_review_thread_resolution": false,
      "required_reviewers": []
    },
    "type": "pull_request"
  },
  {
    "parameters": {
      "do_not_enforce_on_create": false,
      "required_status_checks": [
        {
          "context": "integration-policy",
          "integration_id": 15368
        }
      ],
      "strict_required_status_checks_policy": true
    },
    "type": "required_status_checks"
  }
]
```

### test/full-integration

Ruleset 27407282, no bypass, strict required checks. Exact rules:

```json
[
  {
    "type": "deletion"
  },
  {
    "type": "non_fast_forward"
  },
  {
    "parameters": {
      "allowed_merge_methods": [
        "merge",
        "squash",
        "rebase"
      ],
      "dismiss_stale_reviews_on_push": false,
      "require_code_owner_review": false,
      "require_extra_approval_for_unattributed_changes": true,
      "require_last_push_approval": false,
      "required_approving_review_count": 0,
      "required_review_thread_resolution": false,
      "required_reviewers": []
    },
    "type": "pull_request"
  },
  {
    "parameters": {
      "do_not_enforce_on_create": false,
      "required_status_checks": [
        {
          "context": "metadata",
          "integration_id": 15368
        }
      ],
      "strict_required_status_checks_policy": true
    },
    "type": "required_status_checks"
  }
]
```

### dev/progression

Ruleset 28832843, no bypass, strict required checks. Exact rules:

```json
[
  {
    "type": "deletion"
  },
  {
    "type": "non_fast_forward"
  },
  {
    "parameters": {
      "allowed_merge_methods": [
        "merge",
        "squash",
        "rebase"
      ],
      "dismiss_stale_reviews_on_push": false,
      "require_code_owner_review": false,
      "require_extra_approval_for_unattributed_changes": true,
      "require_last_push_approval": false,
      "required_approving_review_count": 0,
      "required_review_thread_resolution": false,
      "required_reviewers": []
    },
    "type": "pull_request"
  },
  {
    "parameters": {
      "do_not_enforce_on_create": false,
      "required_status_checks": [
        {
          "context": "metadata",
          "integration_id": 15368
        },
        {
          "context": "compile-and-test",
          "integration_id": 15368
        }
      ],
      "strict_required_status_checks_policy": true
    },
    "type": "required_status_checks"
  }
]
```

### dev/art

Ruleset 28832842, no bypass, strict required checks. Exact rules:

```json
[
  {
    "type": "deletion"
  },
  {
    "type": "non_fast_forward"
  },
  {
    "parameters": {
      "allowed_merge_methods": [
        "merge",
        "squash",
        "rebase"
      ],
      "dismiss_stale_reviews_on_push": false,
      "require_code_owner_review": false,
      "require_extra_approval_for_unattributed_changes": true,
      "require_last_push_approval": false,
      "required_approving_review_count": 0,
      "required_review_thread_resolution": false,
      "required_reviewers": []
    },
    "type": "pull_request"
  },
  {
    "parameters": {
      "do_not_enforce_on_create": false,
      "required_status_checks": [
        {
          "context": "art-static",
          "integration_id": 15368
        }
      ],
      "strict_required_status_checks_policy": true
    },
    "type": "required_status_checks"
  }
]
```

