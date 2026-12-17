package tn.esprit.applicationservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.applicationservice.entity.Application;
import tn.esprit.applicationservice.entity.ApplicationStatus;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByStudentIdOrderByApplicationDateDesc(String studentId);

    List<Application> findByOfferIdOrderByApplicationDateDesc(Long offerId);

    List<Application> findByStatusOrderByApplicationDateDesc(ApplicationStatus status);

    List<Application> findAllByOrderByApplicationDateDesc();

    boolean existsByStudentIdAndOfferId(String studentId, Long offerId);
}
