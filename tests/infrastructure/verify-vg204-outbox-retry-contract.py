"""Mac gate: VG-204 bounded outbox relay retry / backoff / terminal retry_count."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventRepository.java": [
        "AND e.retry_count < 5",
        "power(2, e.retry_count - 1)",
        "interval '500 millisecond'",
        "FOR UPDATE OF e SKIP LOCKED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventEntity.java": [
        "this.retryCount++",
        "recordFailure",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxRelayService.java": [
        "event.recordFailure",
        "publishTimeout",
    ],
    "services/station-service/src/main/resources/application.properties": [
        "voltgrid.kafka.outbox.publish-timeout=5s",
        "spring.kafka.producer.properties.enable.idempotence=true",
        "spring.kafka.producer.acks=all",
    ],
    "services/operations-service/src/main/resources/application.properties": [
        "voltgrid.kafka.consumer.retry-backoff-ms=500",
        "voltgrid.kafka.consumer.max-retries=2",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/config/KafkaConsumerErrorConfiguration.java": [
        "FixedBackOff",
        "maxRetries",
        "IllegalArgumentException.class",
        "FailIfSendResultIsError",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/messaging/outbox/OutboxBackoffAndQuarantineIntegrationTests.java": [
        "shouldQuarantinePoisonEventWhenMaxRetriesExceededAndAllowReplay",
        "shouldEnforceBackoffBeforeRetryingFailedEvent",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/messaging/outbox/OutboxScheduledBackoffIntegrationTests.java": [
        "scheduledRelayRecordsFailureAndHonorsBackoffWhileBrokerPaused",
    ],
}


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    errors: list[str] = []

    for rel, snippets in REQUIRED.items():
        path = root / rel
        if not path.is_file():
            errors.append(f"missing file: {rel}")
            continue
        text = path.read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet not in text:
                errors.append(f"{rel}: missing `{snippet}`")

    # Claim SQL must exclude quarantined heads (retry_count < 5) so poison rows
    # cannot be claimed forever.
    repo = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventRepository.java"
    ).read_text(encoding="utf-8")
    if "retry_count < 5" not in repo:
        errors.append("OutboxEventRepository claim SQL missing retry_count < 5 bound")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-204 bounded retry contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-204 bounded outbox retry/backoff contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
