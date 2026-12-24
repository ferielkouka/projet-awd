package tn.esprit.companyservice;

import java.time.LocalDateTime;

public record CompanyEvent(String eventType, Long companyId, VerificationStatus oldStatus,
        VerificationStatus newStatus, LocalDateTime occurredAt) {
}
