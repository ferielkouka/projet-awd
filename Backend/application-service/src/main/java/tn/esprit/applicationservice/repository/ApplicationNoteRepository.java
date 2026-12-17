package tn.esprit.applicationservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.applicationservice.entity.ApplicationNote;

import java.util.List;

public interface ApplicationNoteRepository extends JpaRepository<ApplicationNote, Long> {

    List<ApplicationNote> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);
}
