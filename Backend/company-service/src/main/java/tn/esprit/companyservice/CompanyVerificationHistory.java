package tn.esprit.companyservice;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity @Getter @NoArgsConstructor @AllArgsConstructor
public class CompanyVerificationHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long companyId;
    private String adminId;
    @Enumerated(EnumType.STRING)
    private VerificationStatus oldStatus;
    @Enumerated(EnumType.STRING)
    private VerificationStatus newStatus;
    private String comment;
    private LocalDateTime changedAt;
}
