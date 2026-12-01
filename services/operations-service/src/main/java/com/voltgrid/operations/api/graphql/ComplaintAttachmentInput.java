package com.voltgrid.operations.api.graphql;

public record ComplaintAttachmentInput(
        String fileName,
        String contentType,
        Integer sizeBytes
) {
}
