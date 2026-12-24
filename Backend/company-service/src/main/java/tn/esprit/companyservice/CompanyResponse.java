package tn.esprit.companyservice;

import java.time.LocalDateTime;

public record CompanyResponse(Long id, String companyName, String description, String industry,
        String address, String website, String logoUrl, String email, String phone,
        VerificationStatus verificationStatus, LocalDateTime createdAt) {
    static CompanyResponse from(Company c) {
        return new CompanyResponse(c.getId(), c.getCompanyName(), c.getDescription(), c.getIndustry(),
                c.getAddress(), c.getWebsite(), c.getLogoUrl(), c.getEmail(), c.getPhone(),
                c.getVerificationStatus(), c.getCreatedAt());
    }
}
