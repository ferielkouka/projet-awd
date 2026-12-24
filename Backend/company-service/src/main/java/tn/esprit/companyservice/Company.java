package tn.esprit.companyservice;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity @Table(name = "companies")
@Getter @Setter @NoArgsConstructor
public class Company {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, updatable = false)
    private String userId;              // "sub" du token Keycloak
    @Column(nullable = false)
    private String companyName;
    @Column(length = 2000)
    private String description;
    private String industry, address, website, logoUrl, email, phone;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;
    private LocalDateTime createdAt = LocalDateTime.now();
}
