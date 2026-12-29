package tn.esprit.interviewservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.interviewservice.client.ApplicationClient;
import tn.esprit.interviewservice.dto.InterviewRequest;
import tn.esprit.interviewservice.dto.InterviewResponse;
import tn.esprit.interviewservice.entity.Interview;
import tn.esprit.interviewservice.entity.InterviewStatus;
import tn.esprit.interviewservice.entity.InterviewType;
import tn.esprit.interviewservice.exception.BusinessException;
import tn.esprit.interviewservice.messaging.InterviewProducer;
import tn.esprit.interviewservice.repository.InterviewRepository;
import tn.esprit.interviewservice.service.InterviewService;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Modification d'un entretien : studentId / companyId conserves, candidature non modifiable. */
class InterviewUpdateTests {

    private InterviewRepository repository;
    private InterviewService service;

    @BeforeEach
    void setUp() {
        repository = mock(InterviewRepository.class);
        service = new InterviewService(repository, mock(ApplicationClient.class), mock(InterviewProducer.class));
        Interview existant = new Interview();
        existant.setId(1L);
        existant.setApplicationId(10L);
        existant.setStudentId("etudiant-uuid");
        existant.setCompanyId(5L);
        existant.setStatut(InterviewStatus.PLANIFIE);
        existant.setType(InterviewType.EN_LIGNE);
        existant.setLienVisio("https://meet.google.com/a");
        when(repository.findById(1L)).thenReturn(Optional.of(existant));
        when(repository.save(any(Interview.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private InterviewRequest requete(Long applicationId) {
        InterviewRequest r = new InterviewRequest();
        r.setApplicationId(applicationId);
        r.setDateHeure(LocalDateTime.of(2027, 3, 11, 14, 0));
        r.setType(InterviewType.PRESENTIEL);
        r.setLieu("Tunis");
        return r;
    }

    @Test
    void modificationSansStudentIdNiCompanyIdGardeLesValeurs() {
        InterviewResponse rep = service.update(1L, requete(10L));
        assertThat(rep.getStudentId()).isEqualTo("etudiant-uuid");
        assertThat(rep.getCompanyId()).isEqualTo(5L);
        assertThat(rep.getLieu()).isEqualTo("Tunis");
    }

    @Test
    void changerLaCandidatureEstRefuse() {
        assertThatThrownBy(() -> service.update(1L, requete(99L))).isInstanceOf(BusinessException.class);
    }
}
