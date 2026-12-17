package tn.esprit.applicationservice.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.applicationservice.client.CVServiceClient;
import tn.esprit.applicationservice.client.OfferServiceClient;
import tn.esprit.applicationservice.dto.*;
import tn.esprit.applicationservice.entity.*;
import tn.esprit.applicationservice.exception.*;
import tn.esprit.applicationservice.messaging.ApplicationEvent;
import tn.esprit.applicationservice.messaging.MessagingConstants;
import tn.esprit.applicationservice.messaging.OutboxService;
import tn.esprit.applicationservice.repository.ApplicationNoteRepository;
import tn.esprit.applicationservice.repository.ApplicationRepository;
import tn.esprit.applicationservice.security.AccessGuard;
import tn.esprit.applicationservice.security.CurrentUser;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Règles métier des candidatures (doc application-service.md, section "Règles métier").
 */
@Service
@RequiredArgsConstructor
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);

    private final ApplicationRepository applicationRepository;
    private final ApplicationNoteRepository noteRepository;
    private final OfferServiceClient offerServiceClient;
    private final CVServiceClient cvServiceClient;
    private final OutboxService outboxService;
    private final AccessGuard accessGuard;
    private final Clock clock;

    // ------------------------------------------------------------------ dépôt

    @Transactional
    public ApplicationResponse submitApplication(ApplicationRequest request) {
        CurrentUser student = accessGuard.requireStudent();
        String studentId = student.id();

        // Règle 1 : l'offre doit exister (offer-service), sinon 404
        OfferDto offer = fetchOffer(request.offerId());

        // Règle 2 : l'offre doit être ouverte (ACTIVE et date limite non dépassée), sinon 409
        if (!offer.isOpen(LocalDate.now(clock))) {
            throw new OfferNotAvailableException(
                    "L'offre " + offer.id() + " n'est plus ouverte aux candidatures (statut " + offer.status() + ").");
        }

        // Règle 3 : le CV doit exister (cv-service) et appartenir à l'étudiant connecté
        CvDto cv = fetchCv(request.cvId());
        if (cv.studentId() == null || !studentId.equals(cv.studentId().trim())) {
            throw new ForbiddenOperationException("Le CV " + request.cvId() + " n'appartient pas à l'étudiant connecté.");
        }

        // Règle 4 : une seule candidature par étudiant et par offre, sinon 409
        if (applicationRepository.existsByStudentIdAndOfferId(studentId, request.offerId())) {
            throw new DuplicateApplicationException("Vous avez déjà postulé à cette offre.");
        }

        Application application = new Application();
        application.setStudentId(studentId);
        application.setOfferId(offer.id() != null ? offer.id() : request.offerId());
        application.setCompanyId(offer.companyId());
        application.setCvId(request.cvId());
        application.setCoverLetter(request.coverLetter() == null ? null : request.coverLetter().trim());
        application.setApplicationDate(LocalDateTime.now(clock));
        application.setStatus(ApplicationStatus.PENDING);
        application.changeStatus(ApplicationStatus.PENDING, studentId).setOldStatus(null); // entrée "dépôt"

        Application saved = applicationRepository.saveAndFlush(application);
        outboxService.record(ApplicationEvent.of(MessagingConstants.APPLICATION_SUBMITTED, saved, null));
        log.info("Candidature {} déposée par {} sur l'offre {}", saved.getId(), studentId, saved.getOfferId());
        return ApplicationResponse.from(saved);
    }

    // ------------------------------------------------------------------ lecture

    @Transactional(readOnly = true)
    public ApplicationResponse getApplication(Long id) {
        Application a = findOrThrow(id);
        accessGuard.checkCanRead(a);
        return ApplicationResponse.from(a);
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> getHistory(Long id) {
        Application a = findOrThrow(id);
        accessGuard.checkCanRead(a);
        return a.getStatusHistory().stream().map(StatusHistoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getMyApplications() {
        CurrentUser u = accessGuard.requireStudent();
        return toResponses(applicationRepository.findByStudentIdOrderByApplicationDateDesc(u.id()));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getStudentApplications(String studentId) {
        accessGuard.checkCanListStudent(studentId);
        return toResponses(applicationRepository.findByStudentIdOrderByApplicationDateDesc(studentId));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getOfferApplications(Long offerId) {
        // 404 si l'offre n'existe pas, 403 si elle n'appartient pas à l'entreprise du recruteur
        OfferDto offer = fetchOffer(offerId);
        accessGuard.checkCanManageOffer(offer.companyId());
        return toResponses(applicationRepository.findByOfferIdOrderByApplicationDateDesc(offerId));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> search(String studentId, Long offerId, ApplicationStatus status) {
        accessGuard.requireAdmin();
        return applicationRepository.findAllByOrderByApplicationDateDesc().stream()
                .filter(a -> studentId == null || studentId.equals(a.getStudentId()))
                .filter(a -> offerId == null || offerId.equals(a.getOfferId()))
                .filter(a -> status == null || status == a.getStatus())
                .map(ApplicationResponse::from)
                .toList();
    }

    // ------------------------------------------------------------------ statut

    @Transactional
    public ApplicationResponse updateStatus(Long id, ApplicationStatus newStatus) {
        Application a = findOrThrow(id);
        CurrentUser recruiter = accessGuard.checkCanManage(a);
        if (newStatus == ApplicationStatus.WITHDRAWN) {
            throw new InvalidTransitionException(
                    "Le retrait est réservé à l'étudiant : utilisez DELETE /api/applications/" + id + ".");
        }
        ApplicationStatus old = a.getStatus();
        validateTransition(old, newStatus);
        a.changeStatus(newStatus, recruiter.id());

        Application saved = applicationRepository.save(a);
        outboxService.record(ApplicationEvent.of(MessagingConstants.APPLICATION_STATUS_CHANGED, saved, old));
        if (newStatus == ApplicationStatus.ACCEPTED) {
            outboxService.record(ApplicationEvent.of(MessagingConstants.APPLICATION_ACCEPTED, saved, old));
        }
        return ApplicationResponse.from(saved);
    }

    @Transactional
    public void withdrawApplication(Long id, WithdrawalReason reason) {
        Application a = findOrThrow(id);
        CurrentUser u = accessGuard.checkCanWithdraw(a);
        ApplicationStatus old = a.getStatus();
        validateTransition(old, ApplicationStatus.WITHDRAWN);
        a.changeStatus(ApplicationStatus.WITHDRAWN, u.id());
        a.setWithdrawalReason(reason == null ? WithdrawalReason.OTHER : reason);

        Application saved = applicationRepository.save(a);
        outboxService.record(ApplicationEvent.of(MessagingConstants.APPLICATION_STATUS_CHANGED, saved, old));
        outboxService.record(ApplicationEvent.of(MessagingConstants.APPLICATION_WITHDRAWN, saved, old));
    }

    /** Appelé par le listener RabbitMQ interview.scheduled. */
    @Transactional
    public void registerInterview(Long applicationId, LocalDateTime dateTime) {
        Application a = findOrThrow(applicationId);
        a.setInterviewDate(dateTime);
        applicationRepository.save(a);
    }

    // ------------------------------------------------------------------ notes internes

    @Transactional
    public NoteResponse addNote(Long applicationId, NoteRequest request) {
        Application a = findOrThrow(applicationId);
        CurrentUser recruiter = accessGuard.checkCanManage(a);
        ApplicationNote note = new ApplicationNote();
        note.setApplication(a);
        note.setAuthorId(recruiter.id());
        note.setContent(request.content().trim());
        note.setCreatedAt(LocalDateTime.now(clock));
        return NoteResponse.from(noteRepository.save(note));
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> getNotes(Long applicationId) {
        Application a = findOrThrow(applicationId);
        accessGuard.checkCanManage(a); // jamais visibles par l'étudiant
        return noteRepository.findByApplicationIdOrderByCreatedAtDesc(applicationId).stream()
                .map(NoteResponse::from).toList();
    }

    // ------------------------------------------------------------------ outils

    private OfferDto fetchOffer(Long offerId) {
        try {
            return offerServiceClient.getOfferById(offerId);
        } catch (RemoteResourceNotFoundException e) {
            throw new RemoteResourceNotFoundException("Offre introuvable : " + offerId);
        }
    }

    private CvDto fetchCv(Long cvId) {
        try {
            return cvServiceClient.getCvById(cvId);
        } catch (RemoteResourceNotFoundException e) {
            throw new RemoteResourceNotFoundException("CV introuvable : " + cvId);
        }
    }

    private void validateTransition(ApplicationStatus from, ApplicationStatus to) {
        if (!from.canMoveTo(to)) {
            throw new InvalidTransitionException("Transition invalide : " + from + " -> " + to);
        }
    }

    private Application findOrThrow(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + id));
    }

    private static List<ApplicationResponse> toResponses(List<Application> list) {
        return list.stream().map(ApplicationResponse::from).toList();
    }
}
