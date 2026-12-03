#!/usr/bin/env bash
set -euo pipefail

report=$1
output=$2
counts=null
if [[ -s $report ]]; then
    counts=$(jq -ce '
        .stats | {passed: .expected, failed: .unexpected, flaky, skipped}
        | select(all(.[]; type == "number" and . >= 0))
    ' "$report")
fi

# Keep only numeric counters, never the report's errors, attachments or browser data.
jq -n --arg sha "$GITHUB_SHA" --arg run_id "$GITHUB_RUN_ID" \
    --argjson attempt "$GITHUB_RUN_ATTEMPT" --arg job "$DIAGNOSTIC_JOB" \
    --arg result "$JOB_RESULT" --arg browser_result "$BROWSER_RESULT" \
    --argjson counts "$counts" \
    '{sha: $sha, run_id: $run_id, attempt: $attempt, job: $job,
      result: $result, browser_result: $browser_result, counts: $counts}' > "$output"

{
    echo '### Browser verification'
    echo '~~~json'
    cat "$output"
    echo '~~~'
} >> "$GITHUB_STEP_SUMMARY"
