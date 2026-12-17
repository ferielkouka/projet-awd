package tn.esprit.applicationservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.applicationservice.entity.ApplicationStatusHistory;

import java.util.List;

public interface ApplicationStatusHistoryRepository extends JpaRepository<ApplicationStatusHistory, Long> {

    List<ApplicationStatusHistory> findByApplicationIdOrderByChangedAtAscIdAsc(Long applicationId);
}
