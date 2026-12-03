def always_required: ["codeql", "security"];
def full_suites:
  ["authorization", "authorization-flow", "browser-sessions", "driver", "identity", "image-scan",
   "observability", "operations", "operator", "restore", "station", "telemetry", "terraform"];

.scope_result == "success"
and (.mode == "full" or .mode == "documentation")
and ((.suites | keys) == ((always_required + full_suites) | sort))
and (
  .mode as $mode
  | all(.suites | to_entries[];
        .key as $name
        | if $mode == "full" or (always_required | index($name)) != null
          then .value == "success"
          else .value == "skipped"
          end)
)
