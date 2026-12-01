package com.voltgrid.operations.application.complaint;

import com.voltgrid.operations.domain.complaint.ComplaintAttachmentDescriptor;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/**
 * Metadata-only attachment validation for ADM-03. No blob storage in this foundation.
 */
@Component
public class ComplaintAttachmentPolicy {

    public static final int MAX_ATTACHMENTS = 3;
    public static final long MAX_BYTES_PER_FILE = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "application/pdf",
            "text/plain"
    );

    public void assertAllowed(ComplaintAttachmentDescriptor descriptor) {
        if (descriptor == null) {
            throw new IllegalArgumentException("attachment is required");
        }
        String name = descriptor.fileName() == null ? "" : descriptor.fileName().trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("attachment fileName is required");
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".exe") || lower.endsWith(".sh") || lower.endsWith(".bat") || lower.contains("..")) {
            throw new IllegalArgumentException("attachment fileName is not allowed");
        }
        if (descriptor.sizeBytes() <= 0 || descriptor.sizeBytes() > MAX_BYTES_PER_FILE) {
            throw new IllegalArgumentException("attachment size out of bounds");
        }
        String type = descriptor.contentType() == null ? "" : descriptor.contentType().trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(type)) {
            throw new IllegalArgumentException("attachment contentType is not allowed");
        }
    }

    public void assertBatchAllowed(java.util.List<ComplaintAttachmentDescriptor> attachments) {
        if (attachments == null || attachments.isEmpty()) {
            return;
        }
        if (attachments.size() > MAX_ATTACHMENTS) {
            throw new IllegalArgumentException("too many attachments");
        }
        for (ComplaintAttachmentDescriptor attachment : attachments) {
            assertAllowed(attachment);
        }
    }
}
