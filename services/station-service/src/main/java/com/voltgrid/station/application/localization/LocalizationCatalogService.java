package com.voltgrid.station.application.localization;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * DRV-10 localization catalog mirror for GraphQL.
 * Translation review stays UNVERIFIED_BY_NATIVE_REVIEW — architecture only.
 */
@Service
public class LocalizationCatalogService {

    public static final String TRANSLATION_REVIEW_STATUS = "UNVERIFIED_BY_NATIVE_REVIEW";
    public static final String DEFAULT_LOCALE = "en";
    public static final List<String> SUPPORTED_LOCALES = List.of("en", "si", "ta");

    private static final List<String> MESSAGE_KEYS = List.of(
            "common.language",
            "common.fallbackNotice",
            "common.loading",
            "safety.emergencyStop",
            "safety.callEmergency",
            "safety.stayClear",
            "complaint.fileComplaint",
            "complaint.referenceLabel",
            "complaint.statusOpen",
            "price.estimatedTotal",
            "price.currencyLkr",
            "price.quoteUnavailable",
            "charging.sessionActive",
            "charging.startDenied",
            "charging.stopRequested"
    );

    private static final Map<String, Map<String, String>> CATALOGS = Map.of(
            "en", Map.ofEntries(
                    Map.entry("common.language", "Language"),
                    Map.entry("common.fallbackNotice", "Showing English while translation is unavailable"),
                    Map.entry("common.loading", "Loading"),
                    Map.entry("safety.emergencyStop", "Emergency stop"),
                    Map.entry("safety.callEmergency", "Call emergency services"),
                    Map.entry("safety.stayClear", "Stay clear of the vehicle"),
                    Map.entry("complaint.fileComplaint", "File a complaint"),
                    Map.entry("complaint.referenceLabel", "Complaint reference"),
                    Map.entry("complaint.statusOpen", "Open"),
                    Map.entry("price.estimatedTotal", "Estimated total"),
                    Map.entry("price.currencyLkr", "LKR"),
                    Map.entry("price.quoteUnavailable", "Quote unavailable"),
                    Map.entry("charging.sessionActive", "Charging session active"),
                    Map.entry("charging.startDenied", "Start denied"),
                    Map.entry("charging.stopRequested", "Stop requested")
            ),
            "si", Map.ofEntries(
                    Map.entry("common.language", "Language (si)"),
                    Map.entry("common.fallbackNotice", "English fallback (si)"),
                    Map.entry("common.loading", "Loading (si)"),
                    Map.entry("safety.emergencyStop", "Emergency stop (si)"),
                    Map.entry("safety.callEmergency", "Call emergency (si)"),
                    Map.entry("safety.stayClear", "Stay clear (si)"),
                    Map.entry("complaint.fileComplaint", "File complaint (si)"),
                    Map.entry("complaint.referenceLabel", "Complaint reference (si)"),
                    Map.entry("complaint.statusOpen", "Open (si)"),
                    Map.entry("price.estimatedTotal", "Estimated total (si)"),
                    Map.entry("price.currencyLkr", "LKR"),
                    Map.entry("price.quoteUnavailable", "Quote unavailable (si)"),
                    Map.entry("charging.sessionActive", "Session active (si)"),
                    Map.entry("charging.startDenied", "Start denied (si)"),
                    Map.entry("charging.stopRequested", "Stop requested (si)")
            ),
            "ta", Map.ofEntries(
                    Map.entry("common.language", "Language (ta)"),
                    Map.entry("common.fallbackNotice", "English fallback (ta)"),
                    Map.entry("common.loading", "Loading (ta)"),
                    Map.entry("safety.emergencyStop", "Emergency stop (ta)"),
                    Map.entry("safety.callEmergency", "Call emergency (ta)"),
                    Map.entry("safety.stayClear", "Stay clear (ta)"),
                    Map.entry("complaint.fileComplaint", "File complaint (ta)"),
                    Map.entry("complaint.referenceLabel", "Complaint reference (ta)"),
                    Map.entry("complaint.statusOpen", "Open (ta)"),
                    Map.entry("price.estimatedTotal", "Estimated total (ta)"),
                    Map.entry("price.currencyLkr", "LKR"),
                    Map.entry("price.quoteUnavailable", "Quote unavailable (ta)"),
                    Map.entry("charging.sessionActive", "Session active (ta)"),
                    Map.entry("charging.startDenied", "Start denied (ta)"),
                    Map.entry("charging.stopRequested", "Stop requested (ta)")
            )
    );

    public String translationReviewStatus() {
        return TRANSLATION_REVIEW_STATUS;
    }

    public boolean nativeReviewClaimed() {
        return false;
    }

    public List<String> supportedLocales() {
        return SUPPORTED_LOCALES;
    }

    public String defaultLocale() {
        return DEFAULT_LOCALE;
    }

    public String resolveLocale(String preferredLocale) {
        if (preferredLocale == null || preferredLocale.isBlank()) {
            return DEFAULT_LOCALE;
        }
        String normalized = preferredLocale.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("si")) {
            return "si";
        }
        if (normalized.startsWith("ta")) {
            return "ta";
        }
        if (normalized.startsWith("en")) {
            return "en";
        }
        return DEFAULT_LOCALE;
    }

    public List<LocalizationMessage> catalog(String locale) {
        String resolved = resolveLocale(locale);
        Map<String, String> messages = CATALOGS.get(resolved);
        return MESSAGE_KEYS.stream()
                .map(key -> new LocalizationMessage(key, messages.get(key), resolved))
                .toList();
    }

    public record LocalizationMessage(String key, String text, String locale) {
    }
}
