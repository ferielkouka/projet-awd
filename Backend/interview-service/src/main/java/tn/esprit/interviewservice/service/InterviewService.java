package tn.esprit.interviewservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.interviewservice.dto.InterviewRequest;
import tn.esprit.interviewservice.dto.InterviewResponse;
import tn.esprit.interviewservice.entity.Interview;
import tn.esprit.interviewservice.entity.InterviewStatus;
import tn.esprit.interviewservice.entity.InterviewType;
import tn.esprit.interviewservice.exception.BusinessException;
import tn.esprit.interviewservice.exception.ResourceNotFoundException;
import tn.esprit.interviewservice.repository.InterviewRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InterviewService {

    private final InterviewRepository interviewRepository;

    // Planifier un entretien
    public InterviewResponse create(InterviewRequest request) {
        verifierLieu(request);
        Interview interview = new Interview();
        remplir(interview, request);
        interview.setStatut(InterviewStatus.PLANIFIE);
        return toResponse(interviewRepository.save(interview));
    }

    public List<InterviewResponse> getAll() {
        return interviewRepository.findAll().stream().map(this::toResponse).toList();
    }

    public InterviewResponse getById(Long id) {
        return toResponse(trouver(id));
    }

    public List<InterviewResponse> getByStudent(String studentId) {
        return interviewRepository.findByStudentId(studentId).stream().map(this::toResponse).toList();
    }

    public List<InterviewResponse> getByApplication(Long applicationId) {
        return interviewRepository.findByApplicationId(applicationId).stream().map(this::toResponse).toList();
    }

    // Modifier : seulement si l'entretien est encore PLANIFIE
    public InterviewResponse update(Long id, InterviewRequest request) {
        Interview interview = trouver(id);
        if (interview.getStatut() != InterviewStatus.PLANIFIE) {
            throw new BusinessException("Impossible de modifier un entretien " + interview.getStatut());
        }
        verifierLieu(request);
        remplir(interview, request);
        return toResponse(interviewRepository.save(interview));
    }

    // Changer le statut : PLANIFIE -> REALISE ou ANNULE uniquement
    public InterviewResponse changeStatus(Long id, InterviewStatus nouveauStatut) {
        Interview interview = trouver(id);
        if (interview.getStatut() != InterviewStatus.PLANIFIE) {
            throw new BusinessException("L'entretien est déjà " + interview.getStatut());
        }
        if (nouveauStatut == InterviewStatus.PLANIFIE) {
            throw new BusinessException("L'entretien est déjà PLANIFIE");
        }
        interview.setStatut(nouveauStatut);
        return toResponse(interviewRepository.save(interview));
    }

    public void delete(Long id) {
        interviewRepository.delete(trouver(id));
    }

    // ---------- méthodes privées ----------

    private Interview trouver(Long id) {
        return interviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entretien introuvable : id = " + id));
    }

    // Règle : PRESENTIEL => lieu obligatoire, EN_LIGNE => lien visio obligatoire
    private void verifierLieu(InterviewRequest r) {
        if (r.getType() == InterviewType.PRESENTIEL && (r.getLieu() == null || r.getLieu().isBlank())) {
            throw new BusinessException("Le lieu est obligatoire pour un entretien PRESENTIEL");
        }
        if (r.getType() == InterviewType.EN_LIGNE && (r.getLienVisio() == null || r.getLienVisio().isBlank())) {
            throw new BusinessException("Le lien visio est obligatoire pour un entretien EN_LIGNE");
        }
    }

    private void remplir(Interview i, InterviewRequest r) {
        i.setApplicationId(r.getApplicationId());
        i.setStudentId(r.getStudentId());
        i.setCompanyId(r.getCompanyId());
        i.setDateHeure(r.getDateHeure());
        i.setType(r.getType());
        i.setLieu(r.getLieu());
        i.setLienVisio(r.getLienVisio());
    }

    private InterviewResponse toResponse(Interview i) {
        return InterviewResponse.builder()
                .id(i.getId())
                .applicationId(i.getApplicationId())
                .studentId(i.getStudentId())
                .companyId(i.getCompanyId())
                .dateHeure(i.getDateHeure())
                .type(i.getType())
                .lieu(i.getLieu())
                .lienVisio(i.getLienVisio())
                .statut(i.getStatut())
                .dateCreation(i.getDateCreation())
                .build();
    }
}