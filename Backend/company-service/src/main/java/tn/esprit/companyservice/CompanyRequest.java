package tn.esprit.companyservice;

import jakarta.validation.constraints.*;

public record CompanyRequest(
        @NotBlank @Size(max = 255) String companyName,
        @Size(max = 2000) String description,
        String industry, String address, String website, String logoUrl,
        @Email String email, String phone) {
}
