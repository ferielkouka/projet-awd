package tn.esprit.companyservice;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoryRepository extends JpaRepository<CompanyVerificationHistory, Long> {
    List<CompanyVerificationHistory> findByCompanyIdOrderByChangedAtDesc(Long companyId);
}
