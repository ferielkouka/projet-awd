package tn.esprit.cvservice.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cvservice.entity.Cv;

import java.util.List;

public interface CvRepository extends JpaRepository<Cv, Long> {

    @EntityGraph(attributePaths = "skills")
    List<Cv> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "skills")
    List<Cv> findByStudentIdOrderByIdAsc(String studentId);

    boolean existsByStudentIdAndTitleIgnoreCase(String studentId, String title);

    boolean existsByStudentIdAndTitleIgnoreCaseAndIdNot(String studentId, String title, Long id);
}
