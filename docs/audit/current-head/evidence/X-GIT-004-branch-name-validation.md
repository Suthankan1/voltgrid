# X-GIT-004 — Branch-name validation re-verification

**Task:** X-GIT-004 / [#564](https://github.com/Suthankan1/voltgrid/issues/564)  
**Observation UTC:** 2026-12-04T08:10:00Z  
**Parent tip (X-GIT-003 green):** `38ee7bb51b925606ffc398f437c39b02512e11fd`  
**Observed main:** `7f26cedb366e6e120d271f64e0e83811a495aaab`  
**Historical credit:** [PR #511](https://github.com/Suthankan1/voltgrid/pull/511) at `79d9de21c176d9bfe75ad588ddcf75584a9937dc` (ALREADY_VERIFIED)

## Acceptance criteria mapping

| Criterion | Source | Result |
| --- | --- | --- |
| Automated tests reject `{branch}`, whitespace and invalid refs | `tests/infrastructure/test-branch-name.py` | **PASS** — 4/4 local |
| Guard rejects unresolved templates before `git check-ref-format` | `.github/scripts/validate-branch-name.py` | **PASS** — regex for `{}`, `$VAR`, `<…>` |
| Workflow validates PR head and push branch | `.github/workflows/branch-name.yml` | **PASS** — hosted on parent tip |
| No product-code drift vs main | `git diff origin/main --` those three paths | **empty** (0 bytes) |

## Trace of automation

1. **Script** `.github/scripts/validate-branch-name.py` — rejects whitespace; rejects template placeholders via `[{}]|<[^<>]+>|\$[A-Za-z_][A-Za-z_0-9]*`; then `git check-ref-format --branch`.
2. **Tests** `tests/infrastructure/test-branch-name.py` — four cases: existing conventions (valid), unexpanded templates (invalid), whitespace (invalid), git-invalid names (invalid).
3. **Workflow** `branch-name.yml` — on `pull_request` validates `$GITHUB_HEAD_REF`; on `push` / `workflow_dispatch` validates `$GITHUB_REF_NAME`; then runs the unit suite. Permissions `contents: read` only.

## Local commands (parent tip `38ee7bb5…`)

```text
python3 tests/infrastructure/test-branch-name.py -v
# Ran 4 tests in ~0.5s — OK (0 failed, 0 skipped)

python3 .github/scripts/validate-branch-name.py '{branch}'
# exit 1 — Replace template placeholders…

python3 .github/scripts/validate-branch-name.py 'cursor/b005-07-branch-name-fd24'
# exit 0
```

SHA-256 of unchanged automation files (identical to `origin/main`):

| Path | sha256 |
| --- | --- |
| `.github/scripts/validate-branch-name.py` | `78a26c245dd406bce7fecadbb649645a28cbe2cfbc59d325fe650add1e9fb3e4` |
| `tests/infrastructure/test-branch-name.py` | `9df59e3bb559137678bab9d8481312b67dc0aa720a8fda73bb130abdf9563117` |
| `.github/workflows/branch-name.yml` | `55a65397d7b3de670e2363ca0088c35958e8dff472246e708f3c76996ee3277d` |

## Hosted evidence

| Context | Run | Head | Result |
| --- | --- | --- | --- |
| PR Branch naming on #1175 tip | [47292787307](https://github.com/Suthankan1/voltgrid/actions/runs/47292787307) | `38ee7bb5…` | success |
| Push Branch naming | [47292778624](https://github.com/Suthankan1/voltgrid/actions/runs/47292778624) | `38ee7bb5…` | success |
| Historical #511 verification | [46964583785](https://github.com/Suthankan1/voltgrid/actions/runs/46964583785) | `79d9de21…` | success (credited) |

## Limits

- Ruleset `28591373` still does **not** require the `Validate branch name` context on `main` ([B-GOV](../../../development/completion/BLOCKERS.md) / [REQUIRED-CHECKS.md](../../../development/completion/REQUIRED-CHECKS.md)). Automation exists and runs; owner enforcement remains external.
- Literal remote branch `{branch}` remains until owner-authorized deletion (X-GIT-001 / AUD-NEW-008); the validator correctly rejects creating that name again.
- No production code changed for this task; Batch 005 delivery is evidence + tracker only.
