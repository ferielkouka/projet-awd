package tn.esprit.applicationservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.applicationservice.entity.OutboxEvent;
import tn.esprit.applicationservice.entity.OutboxStatus;

import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findTop50ByStatusOrderByIdAsc(OutboxStatus status);

    long countByStatus(OutboxStatus status);
}
