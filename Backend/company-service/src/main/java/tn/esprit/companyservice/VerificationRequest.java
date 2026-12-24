package tn.esprit.companyservice;

import jakarta.validation.constraints.*;

public record VerificationRequest(@NotNull VerificationStatus status, @Size(max = 255) String comment) {
}
