package tn.esprit.interviewservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.interviewservice.client.ApplicationClient;
import tn.esprit.interviewservice.client.ApplicationDto;
import tn.esprit.interviewservice.dto.InterviewRequest;
import tn.esprit.interviewservice.dto.InterviewResponse;
import tn.esprit.interviewservice.entity.Interview;
import tn.esprit.interviewservice.entity.InterviewStatus;
import tn.esprit.interviewservice.entity.InterviewType;
import tn.esprit.interviewservice.exception.BusinessException;
import tn.esprit.interviewservice.exception.ResourceNotFoundException;
import tn.esprit.interviewservice.messaging.InterviewProducer;
import tn.esprit.interviewservice.repository.InterviewRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final ApplicationClient applicationClient;
    private final InterviewProducer interviewProducer;

    // Planifier un entretien
    public InterviewResponse create(InterviewRequest request) {
        verifierLieu(request);
        verifierCandidature(request);   // appel synchrone OpenFeign vers application-service
        Interview interview = new Interview();
        remplir(interview, request);
        interview.setStatut(InterviewStatus.PLANIFIE);
        Interview saved = interviewRepository.save(interview);

        // Communication ASYNCHRONE : on annonce l'entretien planifié (interview.scheduled)
        interviewProducer.envoyerEntretienPlanifie(saved);   // evenement interview.scheduled (asynchrone)

        return toResponse(saved);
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
        // La candidature ne change pas : elle a ete verifiee (ACCEPTEE) a la creation
        if (!interview.getApplicationId().equals(request.getApplicationId())) {
            throw new BusinessException("Impossible de changer la candidature d'un entretien (creer un nouvel entretien)");
        }
        // studentId / companyId absents de la requete : on garde les valeurs existantes
        String studentId = interview.getStudentId();
        Long companyId = interview.getCompanyId();
        remplir(interview, request);
        if (request.getStudentId() == null || request.getStudentId().isBlank()) {
            interview.setStudentId(studentId);
        }
        if (request.getCompanyId() == null) {
            interview.setCompanyId(companyId);
        }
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

    /*
     * Règle : on ne planifie un entretien que pour une candidature ACCEPTED.
     * Appel SYNCHRONE (OpenFeign) : on a besoin de la réponse avant d'enregistrer.
     * - 404 côté application-service            -> ResourceNotFoundException (404)
     * - statut != ACCEPTED                       -> BusinessException (409)
     * - studentId fourni mais différent          -> BusinessException (409)
     * - service injoignable / autre erreur Feign -> remonte au GlobalExceptionHandler (503 / 502)
     */
    private void verifierCandidature(InterviewRequest request) {
        Long applicationId = request.getApplicationId();
        ApplicationDto candidature;
        try {
            candidature = applicationClient.findById(applicationId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException(
                    "Candidature " + applicationId + " introuvable (application-service)");
        }
        log.debug("Candidature {} reçue d'application-service : statut={}", applicationId,
                candidature == null ? null : candidature.statut());

        if (candidature == null) {
            throw new ResourceNotFoundException(
                    "Candidature " + applicationId + " introuvable (application-service)");
        }
        if (!candidature.estAcceptee()) {
            throw new BusinessException("La candidature " + applicationId + " n'est pas acceptée (statut : "
                    + candidature.statut() + ")");
        }
        // companyId : repris de la candidature s'il n'est pas fourni
        if (request.getCompanyId() == null) {
            request.setCompanyId(candidature.companyId());
        }
        // studentId : s'il n'est pas fourni on le reprend de la candidature, sinon il doit correspondre
        if (candidature.studentId() != null) {
            if (request.getStudentId() == null || request.getStudentId().isBlank()) {
                request.setStudentId(candidature.studentId());
            } else if (!request.getStudentId().equals(candidature.studentId())) {
                throw new BusinessException("L'étudiant " + request.getStudentId()
                        + " ne correspond pas à la candidature " + applicationId);
            }
        }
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