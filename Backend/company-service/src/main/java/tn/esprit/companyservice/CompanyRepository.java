package tn.esprit.companyservice;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByUserId(String userId);
    boolean existsByUserId(String userId);
    List<Company> findByVerificationStatus(VerificationStatus status);
}
