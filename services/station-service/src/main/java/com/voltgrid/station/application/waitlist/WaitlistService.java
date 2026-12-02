package com.voltgrid.station.application.waitlist;

import com.voltgrid.station.domain.waitlist.GuaranteedStartTimeMode;
import com.voltgrid.station.domain.waitlist.WaitlistEntry;
import com.voltgrid.station.domain.waitlist.WaitlistStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * DRV-09 waitlist foundation — distinct from reservations.
 * {@link GuaranteedStartTimeMode#DISABLED}; ETA requires minimum sample size.
 */
@Service
public class WaitlistService {

    public static final GuaranteedStartTimeMode GUARANTEED_START_MODE = GuaranteedStartTimeMode.DISABLED;
    public static final int MIN_ETA_SAMPLES = 5;
    public static final Duration DEFAULT_TTL = Duration.ofMinutes(30);

    private final WaitlistStore store;
    private final Clock clock;
    private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

    public WaitlistService(WaitlistStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public GuaranteedStartTimeMode guaranteedStartMode() {
        return GUARANTEED_START_MODE;
    }

    public WaitlistEntry join(
            String organizationId,
            String driverSubjectId,
            String stationId,
            int evseId,
            int historicalSessionSamples,
            Integer medianSessionSeconds
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(driverSubjectId, "driverSubjectId");
        requireNonBlank(stationId, "stationId");
        if (evseId <= 0) {
            throw new IllegalArgumentException("evseId must be > 0");
        }

        organizationId = organizationId.trim();
        driverSubjectId = driverSubjectId.trim();
        stationId = stationId.trim();
        String lockKey = organizationId + "|" + stationId + "|" + evseId;
        Object lock = locks.computeIfAbsent(lockKey, k -> new Object());
        synchronized (lock) {
            if (store.findActive(organizationId, stationId, evseId, driverSubjectId).isPresent()) {
                throw new DuplicateWaitlistException("Driver already on waitlist for EVSE");
            }
            List<WaitlistEntry> active = store.listActive(organizationId, stationId, evseId);
            int position = active.size() + 1;
            Instant now = clock.instant();

            boolean uncertain = historicalSessionSamples < MIN_ETA_SAMPLES || medianSessionSeconds == null;
            Integer eta = null;
            if (!uncertain) {
                eta = position * medianSessionSeconds;
            }

            WaitlistEntry entry = new WaitlistEntry(
                    "wl_" + UUID.randomUUID().toString().replace("-", ""),
                    organizationId,
                    driverSubjectId,
                    stationId,
                    evseId,
                    position,
                    WaitlistStatus.WAITING,
                    now.plus(DEFAULT_TTL),
                    eta,
                    Math.max(0, historicalSessionSamples),
                    uncertain || true, // always disclose uncertainty label
                    now,
                    now
            );
            // Force etaUncertain true always for product honesty when guaranteed start disabled
            entry = new WaitlistEntry(
                    entry.id(), entry.organizationId(), entry.driverSubjectId(), entry.stationId(),
                    entry.evseId(), entry.position(), entry.status(), entry.expiresAt(),
                    eta, entry.etaSampleSize(), true, entry.createdAt(), entry.updatedAt()
            );
            return store.save(entry);
        }
    }

    public WaitlistEntry cancel(String entryId, String driverSubjectId) {
        WaitlistEntry current = require(entryId);
        if (!current.driverSubjectId().equals(driverSubjectId)) {
            throw new IllegalArgumentException("Waitlist entry not owned by driver");
        }
        if (current.status() != WaitlistStatus.WAITING && current.status() != WaitlistStatus.NOTIFIED) {
            return current;
        }
        return saveStatus(current, WaitlistStatus.CANCELED);
    }

    public WaitlistEntry expireIfNeeded(String entryId) {
        WaitlistEntry current = require(entryId);
        if ((current.status() == WaitlistStatus.WAITING || current.status() == WaitlistStatus.NOTIFIED)
                && !clock.instant().isBefore(current.expiresAt())) {
            return saveStatus(current, WaitlistStatus.EXPIRED);
        }
        return current;
    }

    public WaitlistEntry markNoShow(String entryId) {
        WaitlistEntry current = require(entryId);
        if (current.status() != WaitlistStatus.NOTIFIED) {
            throw new IllegalStateException("No-show only from NOTIFIED");
        }
        return saveStatus(current, WaitlistStatus.NO_SHOW);
    }

    public boolean mayClaimGuaranteedStartTime(WaitlistEntry entry) {
        return GUARANTEED_START_MODE != GuaranteedStartTimeMode.DISABLED && false;
    }

    private WaitlistEntry saveStatus(WaitlistEntry current, WaitlistStatus status) {
        Instant now = clock.instant();
        return store.save(new WaitlistEntry(
                current.id(), current.organizationId(), current.driverSubjectId(), current.stationId(),
                current.evseId(), current.position(), status, current.expiresAt(), current.etaSeconds(),
                current.etaSampleSize(), current.etaUncertain(), current.createdAt(), now
        ));
    }

    private WaitlistEntry require(String entryId) {
        requireNonBlank(entryId, "entryId");
        return store.findById(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Waitlist entry not found"));
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
