package tn.esprit.cvservice.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cvservice.entity.Cv;

import java.util.List;

public interface CvRepository extends JpaRepository<Cv, Long> {

    @EntityGraph(attributePaths = "skills")
    List<Cv> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "skills")
    List<Cv> findByStudentIdOrderByIdAsc(Long studentId);

    boolean existsByStudentIdAndTitleIgnoreCase(Long studentId, String title);

    boolean existsByStudentIdAndTitleIgnoreCaseAndIdNot(Long studentId, String title, Long id);
}
