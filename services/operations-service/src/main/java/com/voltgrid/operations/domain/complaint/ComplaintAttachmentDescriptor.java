package com.voltgrid.operations.domain.complaint;

public record ComplaintAttachmentDescriptor(
        String fileName,
        String contentType,
        long sizeBytes
) {
}
