package com.voltgrid.operations.application.complaint;

import com.voltgrid.operations.domain.complaint.ComplaintAttachmentDescriptor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ComplaintAttachmentPolicyTests {

    private final ComplaintAttachmentPolicy policy = new ComplaintAttachmentPolicy();

    @Test
    void acceptsAllowedPdf() {
        assertThatCode(() -> policy.assertAllowed(
                new ComplaintAttachmentDescriptor("proof.pdf", "application/pdf", 1024)
        )).doesNotThrowAnyException();
    }

    @Test
    void rejectsExecutableAndOversizeAndBatchOverflow() {
        assertThatThrownBy(() -> policy.assertAllowed(
                new ComplaintAttachmentDescriptor("payload.exe", "application/pdf", 10)
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> policy.assertAllowed(
                new ComplaintAttachmentDescriptor("big.pdf", "application/pdf", ComplaintAttachmentPolicy.MAX_BYTES_PER_FILE + 1)
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> policy.assertBatchAllowed(List.of(
                new ComplaintAttachmentDescriptor("a.pdf", "application/pdf", 10),
                new ComplaintAttachmentDescriptor("b.pdf", "application/pdf", 10),
                new ComplaintAttachmentDescriptor("c.pdf", "application/pdf", 10),
                new ComplaintAttachmentDescriptor("d.pdf", "application/pdf", 10)
        ))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("too many");
    }
}
